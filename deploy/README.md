# 生产部署（香港 2C2G / Docker Compose / Milvus Lite）

采用**本地构建、服务器只运行**的方式：前端与 server/agent 镜像都在本地构建后上传，服务器不装 Node/Maven，也不在机内 `docker build`，从而让 2C2G 机器避开构建时的内存峰值。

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
# 2G swap（2C2G 建议，作为内存兜底；服务器不承担构建）
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
# 防火墙
sudo ufw allow 22,80,443/tcp && sudo ufw enable
```

服务器**无需安装 Node 与 Maven**，构建全部在本地完成。

## 首次上线

```bash
sudo mkdir -p /opt/competition-portal && sudo chown "$USER:$USER" /opt/competition-portal
git clone <仓库地址> /opt/competition-portal
cd /opt/competition-portal
cp deploy/.env.example deploy/.env.prod
chmod 600 deploy/.env.prod
# 编辑 .env.prod：域名、邮箱、数据库密码、两套 JWT 密钥、AI key
# 数据库密码：openssl rand -hex 24（不要用 base64，含 / 会让 agent 的 DB URL 解析失败）
# JWT 密钥：openssl rand -base64 48
# ADMIN_ALLOW_IPS：管理端来源 IP 白名单（逗号分隔），留空则管理端对公网开放

bash deploy/deploy.sh init-http          # 渲染 80 配置，启动 PG/Redis
# 本地导出并上传数据：
#   docker exec competition-portal-postgres pg_dump -U postgres -Fc -d competition_portal > portal.dump
#   scp portal.dump user@server:/opt/competition-portal/
bash deploy/deploy.sh restore portal.dump
# 若 dump 来自旧版（学生表为 username/school），恢复后先手工执行学生邮箱迁移：
#   docker exec -i competition-portal-postgres psql -U postgres -d competition_portal \
#     < server/src/main/resources/sql/migrate_email_login.sql
# 执行前先备份，并确认除演示账号外没有其他需要保留的学生账号。
# 用户管理功能（student.status / self_description / education）迁移，须在发布新版 server/agent 前执行：
#   docker exec -i competition-portal-postgres psql -U postgres -d competition_portal \
#     < server/src/main/resources/sql/migrate_user_management.sql
# 更新日志表（changelog）迁移，幂等，可在发布新版 server 前执行：
#   docker exec -i competition-portal-postgres psql -U postgres -d competition_portal \
#     < server/src/main/resources/sql/migrate_add_changelog.sql
```

> 注册当前为演示模式：验证码固定（配置项 `student.register.fixed-code`，默认 `123456`，可用环境变量 `STUDENT_REGISTER_FIXED_CODE` 覆盖），不真实发信，发码接口会返回该验证码；正式开放注册前需接入真实邮件。

切回**本地**构建并上传产物（详见下一节）：

```bash
cp deploy/.env.publish.example deploy/.env.publish   # 填服务器 IP/用户
bash deploy/publish.sh all                           # 构建前端与镜像并上传
```

再回服务器启动服务：

```bash
bash deploy/deploy.sh up                 # 用已上传的镜像启动全部服务
bash deploy/deploy.sh ingest             # 按 knowledge_file 重建 RAG
bash deploy/deploy.sh https              # 签发证书并切换 443
```

`deploy.sh https` 依赖宿主机已安装 `certbot`，且域名 A 记录已指向本机、80 端口可达。

## 本地发布（publish.sh）

在本地仓库执行，`deploy/.env.publish` 保存服务器地址（已在 `.gitignore`，不要提交）：

```bash
bash deploy/publish.sh frontend   # 构建前端并上传 client/dist（nginx 直接读磁盘，无需重启）
bash deploy/publish.sh images     # 构建 server/agent 镜像，save 后上传并 docker load
bash deploy/publish.sh all        # 两者都做
```

- 镜像按 `linux/amd64` 构建，与香港 x86_64 服务器一致，无跨架构问题。
- agent 镜像体积较大（数百 MB），上传耗时取决于本地上行带宽。
- 服务器需能免密或通过 `SSH_KEY` 登录；用户在 `docker` 组中（`docker load` 无需 sudo）。

## 日常更新

| 改动内容 | 本地操作 | 服务器操作 |
|---|---|---|
| 前端代码 | `publish.sh frontend` | 无需操作 |
| 后端 / agent 代码 | `publish.sh images` | `deploy.sh restart-app` |
| compose / nginx / 配置 | 提交并推送 | `deploy.sh update` |
| 知识库文档或 `knowledge_file` | 提交文档并推送 | `deploy.sh ingest` |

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
