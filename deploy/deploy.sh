#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT/deploy/.env.prod"
COMPOSE=(docker compose -f "$ROOT/deploy/docker-compose.prod.yml" --env-file "$ENV_FILE")

load_env() {
  if [ ! -f "$ENV_FILE" ]; then
    echo "缺少 deploy/.env.prod，请从 deploy/.env.example 复制并填写"
    exit 1
  fi
  set -a
  # shellcheck disable=SC1090
  . "$ENV_FILE"
  set +a
  if [ -z "${DOMAIN:-}" ]; then
    echo "deploy/.env.prod 中未配置 DOMAIN"
    exit 1
  fi
  for key in POSTGRES_PASSWORD JWT_SECRET STUDENT_JWT_SECRET DEEPSEEK_API_KEY DASHSCOPE_API_KEY; do
    if [ -z "${!key:-}" ]; then
      echo "deploy/.env.prod 中未配置 ${key}"
      exit 1
    fi
  done
  if [ "$JWT_SECRET" = "$STUDENT_JWT_SECRET" ]; then
    echo "JWT_SECRET 与 STUDENT_JWT_SECRET 必须不同"
    exit 1
  fi
  case "$POSTGRES_PASSWORD" in
    */*)
      echo "POSTGRES_PASSWORD 不能包含 /（agent 构建数据库 URL 时会解析失败），请用 openssl rand -hex 24 生成"
      exit 1
      ;;
  esac
}

render_nginx() {
  local mode="$1"
  mkdir -p "$ROOT/deploy/certbot/www"
  local acl=""
  if [ -n "${ADMIN_ALLOW_IPS:-}" ]; then
    for ip in ${ADMIN_ALLOW_IPS//,/ }; do
      acl+="allow ${ip}; "
    done
    acl+="deny all;"
  fi
  sed -e "s/__DOMAIN__/${DOMAIN}/g" -e "s|__ADMIN_ALLOW__|${acl}|g" \
    "$ROOT/deploy/nginx/${mode}.conf" > "$ROOT/deploy/nginx/active.conf"
  echo "已渲染 nginx 配置: ${mode}"
}

wait_postgres() {
  echo "等待 PostgreSQL 就绪..."
  for _ in $(seq 1 30); do
    if "${COMPOSE[@]}" exec -T postgres pg_isready -U postgres -d competition_portal >/dev/null 2>&1; then
      echo "PostgreSQL 已就绪"
      return 0
    fi
    sleep 2
  done
  echo "PostgreSQL 启动超时"
  exit 1
}

require_images() {
  for img in competition-portal-server:latest competition-portal-agent-service:latest; do
    if ! docker image inspect "$img" >/dev/null 2>&1; then
      echo "缺少本地镜像 ${img}，请先在本地执行 bash deploy/publish.sh images"
      exit 1
    fi
  done
}

case "${1:-}" in
  init-http)
    load_env
    render_nginx http
    "${COMPOSE[@]}" up -d postgres redis
    wait_postgres
    echo "下一步：bash deploy/deploy.sh restore <portal.dump>"
    ;;
  restore)
    load_env
    if [ -z "${2:-}" ]; then
      echo "用法: deploy.sh restore <path/to/portal.dump>"
      exit 1
    fi
    "${COMPOSE[@]}" exec -T postgres pg_restore -U postgres -d competition_portal --no-owner --no-acl < "$2"
    echo "门户库恢复完成"
    ;;
  up)
    load_env
    require_images
    [ -f "$ROOT/deploy/nginx/active.conf" ] || render_nginx http
    "${COMPOSE[@]}" up -d
    "${COMPOSE[@]}" ps
    ;;
  restart-app)
    load_env
    require_images
    "${COMPOSE[@]}" up -d --force-recreate server agent-service
    # 重建后容器 IP 变化，nginx 缓存的 upstream 需刷新
    "${COMPOSE[@]}" exec -T nginx nginx -s reload 2>/dev/null || true
    "${COMPOSE[@]}" ps
    ;;
  ingest)
    load_env
    "${COMPOSE[@]}" stop agent-service || true
    "${COMPOSE[@]}" run --rm --no-deps agent-service uv run python scripts/ingest_rag.py
    "${COMPOSE[@]}" start agent-service
    ;;
  https)
    load_env
    mkdir -p "$ROOT/deploy/certbot/www"
    certbot certonly --webroot -w "$ROOT/deploy/certbot/www" -d "$DOMAIN" \
      --email "$LETSENCRYPT_EMAIL" --agree-tos --non-interactive
    render_nginx https
    "${COMPOSE[@]}" exec nginx nginx -s reload
    echo "HTTPS 已启用"
    ;;
  update)
    load_env
    git -C "$ROOT" pull --ff-only
    "${COMPOSE[@]}" up -d
    "${COMPOSE[@]}" ps
    ;;
  render)
    load_env
    if [ -f "/etc/letsencrypt/live/${DOMAIN}/fullchain.pem" ]; then
      render_nginx https
    else
      render_nginx http
    fi
    "${COMPOSE[@]}" exec -T nginx nginx -t
    "${COMPOSE[@]}" exec -T nginx nginx -s reload
    echo "nginx 配置已重载"
    ;;
  *)
    cat <<'EOF'
用法: bash deploy/deploy.sh <command>

  init-http   渲染 80 配置并启动 postgres/redis（首次上线第一步）
  restore     恢复门户库：deploy.sh restore portal.dump
  up          启动全部服务（镜像需已由本地 publish.sh 上传）
  restart-app 应用镜像更新后重建 server/agent（本地 publish.sh images 之后）
  ingest      重建 RAG 知识库（会短暂停止 agent-service）
  https       申请 Let's Encrypt 证书并切换到 HTTPS
  update      拉取配置变更并重启服务（应用更新走本地 publish.sh + restart-app）
  render      按 ADMIN_ALLOW_IPS 重新渲染 nginx 并重载
EOF
    ;;
esac
