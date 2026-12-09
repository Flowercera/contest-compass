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
}

render_nginx() {
  local mode="$1"
  mkdir -p "$ROOT/deploy/certbot/www"
  sed "s/__DOMAIN__/${DOMAIN}/g" "$ROOT/deploy/nginx/${mode}.conf" > "$ROOT/deploy/nginx/active.conf"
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

build_client() {
  ( cd "$ROOT/client" && npm ci && npm run build )
  echo "前端已构建到 client/dist"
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
    [ -f "$ROOT/deploy/nginx/active.conf" ] || render_nginx http
    build_client
    "${COMPOSE[@]}" up -d --build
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
    build_client
    "${COMPOSE[@]}" up -d --build
    "${COMPOSE[@]}" ps
    ;;
  *)
    cat <<'EOF'
用法: bash deploy/deploy.sh <command>

  init-http   渲染 80 配置并启动 postgres/redis（首次上线第一步）
  restore     恢复门户库：deploy.sh restore portal.dump
  up          构建前端与镜像，启动全部服务
  ingest      重建 RAG 知识库（会短暂停止 agent-service）
  https       申请 Let's Encrypt 证书并切换到 HTTPS
  update      拉代码、构建前端、更新服务
EOF
    ;;
esac
