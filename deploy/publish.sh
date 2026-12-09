#!/usr/bin/env bash
# 本地运行：构建前端与镜像并上传到服务器，使 2C2G 服务器无需在机内构建。
# 依赖：本地 docker、npm、scp/ssh；服务器已 git clone 且已配置 docker 组权限。
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT/deploy/.env.publish"

if [ ! -f "$ENV_FILE" ]; then
  echo "缺少 deploy/.env.publish，请从 deploy/.env.publish.example 复制并填写"
  exit 1
fi

set -a
# shellcheck disable=SC1090
. "$ENV_FILE"
set +a

: "${DEPLOY_HOST:?deploy/.env.publish 中未配置 DEPLOY_HOST}"
: "${DEPLOY_USER:?deploy/.env.publish 中未配置 DEPLOY_USER}"
DEPLOY_PATH="${DEPLOY_PATH:-/opt/competition-portal}"
SSH_PORT="${SSH_PORT:-22}"

SSH_OPTS=(-p "$SSH_PORT")
SCP_OPTS=(-P "$SSH_PORT")
if [ -n "${SSH_KEY:-}" ]; then
  SSH_OPTS+=(-i "$SSH_KEY")
  SCP_OPTS+=(-i "$SSH_KEY")
fi
REMOTE="$DEPLOY_USER@$DEPLOY_HOST"

check_ssh() {
  ssh "${SSH_OPTS[@]}" -o ConnectTimeout=10 "$REMOTE" "test -d '$DEPLOY_PATH' && echo ok" >/dev/null
}

publish_frontend() {
  echo "构建前端..."
  ( cd "$ROOT/client" && npm ci && npm run build )
  echo "上传前端..."
  local tmp="$ROOT/client/dist.tar.gz"
  tar -C "$ROOT/client/dist" -czf "$tmp" .
  scp "${SCP_OPTS[@]}" "$tmp" "$REMOTE:$DEPLOY_PATH/client/dist.tar.gz"
  ssh "${SSH_OPTS[@]}" "$REMOTE" \
    "mkdir -p '$DEPLOY_PATH/client/dist' && rm -rf '$DEPLOY_PATH/client/dist'/* && tar -xzf '$DEPLOY_PATH/client/dist.tar.gz' -C '$DEPLOY_PATH/client/dist' && rm -f '$DEPLOY_PATH/client/dist.tar.gz'"
  rm -f "$tmp"
  echo "前端已更新（nginx 直接读磁盘，无需重启）"
}

publish_images() {
  echo "构建 server 镜像..."
  docker build --platform linux/amd64 -t competition-portal-server:latest "$ROOT/server"
  echo "构建 agent 镜像..."
  docker build --platform linux/amd64 -t competition-portal-agent-service:latest "$ROOT/agent-service"
  echo "打包并上传镜像（体积较大，请耐心等待）..."
  mkdir -p "$ROOT/deploy/.images"
  local tmp="$ROOT/deploy/.images/images.tar.gz"
  docker save competition-portal-server:latest competition-portal-agent-service:latest | gzip > "$tmp"
  scp "${SCP_OPTS[@]}" "$tmp" "$REMOTE:$DEPLOY_PATH/deploy/images.tar.gz"
  ssh "${SSH_OPTS[@]}" "$REMOTE" \
    "gunzip -c '$DEPLOY_PATH/deploy/images.tar.gz' | docker load && rm -f '$DEPLOY_PATH/deploy/images.tar.gz'"
  rm -rf "$ROOT/deploy/.images"
  echo "镜像已上传，请在服务器执行 bash deploy/deploy.sh restart-app 重建 server/agent"
}

case "${1:-all}" in
  frontend) check_ssh; publish_frontend ;;
  images)   check_ssh; publish_images ;;
  all)      check_ssh; publish_frontend; publish_images ;;
  *)
    cat <<'EOF'
用法: bash deploy/publish.sh [frontend|images|all]

  frontend  本地构建前端并上传到服务器 client/dist
  images    本地构建 server/agent 镜像并 docker load 到服务器
  all       两者都做（默认）
EOF
    exit 1
    ;;
esac
