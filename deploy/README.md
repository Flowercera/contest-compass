# 生产部署（香港 2C4G / Docker Compose / Milvus Lite）

## 组成

- `nginx`：前端静态资源、`/api` 反代 Spring、`/api/v1` 反代 agent（SSE 不缓冲）
- `server`：Spring Boot，仅内网 8080
- `agent-service`：FastAPI，仅内网 8001；向量库为容器内 `/data/milvus_lite.db`
- `postgres`：同时承载 `competition_portal`（门户）与 `competition_agent`（会话/父块）
- `redis`：缓存与浏览去重

仅 nginx 暴露 80/443，其余服务不映射宿主机端口。

## 服务器准备

```bash
sudo apt update && sudo apt install -y git curl certbot
# 安装 Docker 与 compose 插件（官方脚本）
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker "$USER"   # 重新登录生效
# 2G swap（2C4G 建议）
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
# 防火墙
sudo ufw allow 22,80,443/tcp && sudo ufw enable
```

安装 Node 20+（用于构建前端），例如使用 NodeSource 或 nvm。

## 首次上线

```bash
sudo mkdir -p /opt && cd /opt
git clone <仓库地址> competition-portal
cd competition-portal
cp deploy/.env.example deploy/.env.prod
chmod 600 deploy/.env.prod
# 编辑 .env.prod：域名、邮箱、数据库密码、两套 JWT 密钥、AI key
# JWT 密钥：openssl rand -base64 48

bash deploy/deploy.sh init-http          # 渲染 80 配置，启动 PG/Redis
# 本地导出并上传数据：
#   docker exec competition-portal-postgres pg_dump -U postgres -Fc -d competition_portal > portal.dump
#   scp portal.dump user@server:/opt/competition-portal/
bash deploy/deploy.sh restore portal.dump
bash deploy/deploy.sh up                 # 构建前端与镜像，启动全部服务
bash deploy/deploy.sh ingest             # 按 knowledge_file 重建 RAG
bash deploy/deploy.sh https              # 签发证书并切换 443
```

`deploy.sh https` 依赖宿主机已安装 `certbot`，且域名 A 记录已指向本机、80 端口可达。

## 日常更新

```bash
cd /opt/competition-portal
bash deploy/deploy.sh update
```

修改了知识库文档或赛事 `knowledge_file` 后：

```bash
bash deploy/deploy.sh ingest
```

## 证书续期

```bash
# 测试
sudo certbot renew --dry-run
# 续期后重载 nginx
sudo certbot renew --deploy-hook "docker compose -f /opt/competition-portal/deploy/docker-compose.prod.yml exec nginx nginx -s reload"
```

可将上述 `renew` 放入 `/etc/cron.d/certbot` 每日执行；certbot 自带的 systemd timer 已足够。

## 备份

- 数据库：`docker compose ... exec -T postgres pg_dump -U postgres -Fc competition_portal > backup.dump`
- 向量库：备份 `milvus_data` 卷中的 `milvus_lite.db`；文档在仓库内，必要时重新入库即可
- 密钥：`deploy/.env.prod` 单独安全保存

## 排障

```bash
docker compose -f deploy/docker-compose.prod.yml --env-file deploy/.env.prod ps
docker compose -f deploy/docker-compose.prod.yml --env-file deploy/.env.prod logs -f server
docker compose -f deploy/docker-compose.prod.yml --env-file deploy/.env.prod logs -f agent-service
```

- 证书签发失败：确认 DNS 解析、80 端口放行、ACME 路径可访问
- SSE 不流式：检查 `/api/v1/` 是否关闭 `proxy_buffering`
- 前端仍是 mock 数据：确认 `client/.env.production` 中 `VITE_AGENT_MOCK=false` 且重新构建
