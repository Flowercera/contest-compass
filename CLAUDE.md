# 比赛查询系统（competition-portal）

高校学科竞赛查询门户，现转型为个人作品集项目：免登录浏览赛事 + 学生登录后的工具化功能（收藏/提醒）+ AI 助手，内容由站长单人维护。目标架构与范围见 `SCOPE.md`。

详细架构、接口、缓存策略、已知问题见 `DEVELOPMENT.md`；需求背景见 `PROJECT_SPEC.md`。

**进度**：按 `SCOPE.md` 执行重构，**M1–M6 已全部完成**。M6 于 2026-12-10 上线 **https://competition-portal.me**（野草云香港 2C2G + 本地构建上传 + Milvus Lite + Let's Encrypt），生产步骤见 `deploy/README.md`。已完成功能：免登录浏览、站长后台、学生邮箱注册登录（独立 JWT）、收藏与站内信截止提醒（每日 08:00，提前 3 天，`dedup_key` 幂等）、AI 顾问（学生 JWT 验签 + Milvus RAG）。参赛进度功能已按需求砍掉。管理端 `/admin` 与 `/api/admin/` 由 nginx 按 `.env.prod` 的 `ADMIN_ALLOW_IPS` 做来源 IP 白名单。

**增量上线（2026-12-12）**：在 M6 基础上发布一轮迭代，生产已执行 `migrate_user_management.sql`、`migrate_add_changelog.sql`。新增：用户管理（学生端"我的"页编辑资料与"我的现状"，管理端 `/admin/users` 列表与启用/禁用，禁用双端拦截）；管理端报错日志列表（`/admin/errors`）；更新日志（管理端 `/admin/changelogs` 新建草稿 / 发布 / 改回草稿 / 编辑 / 删除，公开 `/changelog` 读 `/api/public/changelogs` 仅展示已发布内容，按月归档，本月主题蓝、往月灰）；学生年级/身份规范化（年级统一为 `XX级`、新增 `education` 身份字段，注册与资料编辑改为下拉选择）；AI 顾问每次调用前经 `dynamic_prompt` 注入北京时间，并在工具侧按 `grade + education + 当前时间` 推算 `current_stage`（在读年级与学期），避免模型自行算术。

## 技术栈

- 后端 `server/`：Spring Boot 3.4.1 + Java 17 + MyBatis-Plus 3.5.9 + PostgreSQL 17 + Redis
- 前端 `client/`：Vue 3 + Vite 5 + Element Plus + Pinia + vue-router
- agent `agent-service/`：FastAPI + LangGraph + PostgreSQL + Milvus（RAG）
- 包名 `com.itheima`，后端端口 8080，前端开发端口 5173

## 常用命令

```bash
docker compose up -d                    # 启动 PostgreSQL + Redis
cd server && mvn spring-boot:run        # 启动后端
cd client && npm run dev                # 启动前端
cd client && npm run build              # 构建
cd agent-service && docker compose up -d etcd minio milvus attu   # 启动 Milvus（先按 milvus/user.yaml.example 创建 user.yaml）
cd agent-service && uv run python scripts/ingest_rag.py           # 按赛事表 knowledge_file 入库（Milvus + parent_chunks）
cd agent-service && uv run python -m app.main                     # 启动 agent-service（8001）
docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < server/src/main/resources/sql/seed.sql   # 可选测试数据

# 生产部署（香港 2C2G，本地构建上传，详见 deploy/README.md）
bash deploy/publish.sh all              # 本地：构建前端与镜像并上传（服务器不在机内构建）
bash deploy/deploy.sh init-http         # 首次：渲染 80 配置并启动 PG/Redis
bash deploy/deploy.sh up                # 用已上传的镜像启动全部服务
bash deploy/deploy.sh restart-app       # 应用镜像更新后重建 server/agent
bash deploy/deploy.sh ingest            # 重建 RAG（会短暂停止 agent-service）
bash deploy/deploy.sh https             # 申请证书并切换 HTTPS
bash deploy/deploy.sh update            # 配置变更：git pull + 重启服务
```

默认账号（`seed.sql` 写入的**初始值，上线后必须修改**）：`admin/admin123`（站长）；演示学生 `student@example.com`（`student123`，BCrypt）。

## 关键约定

- 统一响应 `{ code, msg, data }`：**code=1 成功，code=0 失败**。
- 赛事状态：**0 草稿 / 1 已发布 / 2 已截止**（M1 已落地，公开接口只返回 1/2）。
- 接口前缀 `/api/admin/**` 需要管理端 Bearer JWT（登录除外），`/api/student/**` 需要学生 Bearer JWT（注册/登录除外），`/api/public/**` 公开。两套 token claim 不同（`adminId` vs `userId + tokenType=student`），且使用**不同签名密钥**（管理端 `jwt.secret`、学生端 `jwt.student-secret`），不可互相冒用。agent-service 仅持有学生密钥、自行验签，不具备伪造管理端凭证的能力。
- 学生登录态存 localStorage `studentAuth`，请求走 `api/studentRequest.js`；管理端登录态存 `token`，两者严格隔离。
- 角色：**站长单人维护**，已取消编辑员/审核员双角色；`admin.role` 字段保留但不再参与鉴权与前端展示。
- **用户状态与"我的现状"**：`student.status` 1 启用 / 0 禁用；禁用后在 `/api/student/**`（`TokenFilter`）与 agent 对话（`auth` 依赖）双侧生效，被禁用用户登录也被拒。`student.self_description` 是学生自填的"我的现状"（≤500 字），agent 只读（`query_student_profile` 返回）、不写。管理端用户列表在 `/admin/users`。
- **年级与身份**：`student.grade` 统一为"XX级"（入学年份后两位，如 24级），`student.education` 为 本科生 / 研究生 / 专科生，二者共同决定在读阶段。agent 的 `query_student_profile` 返回程序算好的 `current_stage`（如"大三年级上学期（大三上）"），不要改回让模型自行推算。system prompt 由 `dynamic_prompt` 中间件在每次模型调用前注入北京时间（`Asia/Shanghai`），不要改回 `create_agent(system_prompt=...)` 的静态字符串。
- **登录边界**：赛事展示页面（`/`、`/detail/:id`、`/timeline`）完全免登录；工具化功能（收藏/进度/站内信）与 agent（`/assistant`）需要学生登录。不要加全局路由守卫或全局登录拦截。
- 修改状态机需同步：`state-machine.mmd`、`CompetitionServiceImpl`、前端 `src/utils/contest.js` 和 `CompetitionList.vue`。
- 赛事知识库：`competition.knowledge_file` 由站长在后台填写，只存 `agent-service/docs/knowledge` 下的 `.md` 文件名；agent 的 RAG 入库按该字段遍历已发布赛事，为空表示暂无详细资料。
- 外链（`official_url` / `signup_url`）只允许 `http/https`，前端 `target="_blank"` 必须带 `rel="noopener noreferrer"`。
- `application-local.yml` 含真实密钥，已被 gitignore，**不要提交也不要复制内容到其他文件**。
- 管理员与学生密码均使用 BCrypt（`spring-security-crypto`，未引入完整 Spring Security）；历史 MD5 管理员密码在首次登录成功后自动升级为 BCrypt。
- 已初始化的数据库需要手工执行对应迁移脚本（`migrate_m3_m4_student.sql`、`migrate_add_knowledge_file.sql`、`migrate_email_login.sql`、`migrate_user_management.sql`、`migrate_add_changelog.sql` 等），`init.sql` 只在空卷首次执行。`migrate_user_management.sql`（新增 `status`、`self_description`、`education`）须在发布新版 server/agent 前执行。
- 生产拓扑在 `deploy/docker-compose.prod.yml`：Nginx（唯一暴露 80/443）+ server + agent-service + PostgreSQL（`competition_portal` 与 `competition_agent` 两库）+ Redis。不要部署 etcd/minio/milvus standalone。
- 生产向量库为 **Milvus Lite**：agent 通过 `MILVUS_CONN_URI=/data/milvus_lite.db` 使用本地文件（不要用 `MILVUS_URI`，pymilvus 会占用该变量）。BM25 分词器用 `jieba`（Lite 不支持 `chinese`），稀疏索引须 `SPARSE_INVERTED_INDEX` + `drop_ratio_build=0`。
- 后端 Redis 连接与 CORS 走环境变量（`REDIS_HOST/REDIS_PORT/REDIS_PASSWORD`、`CORS_ORIGINS`）；agent 的 CORS 同样读 `CORS_ORIGINS`。
- 生产前端构建必须确保 `client/.env.production` 的 `VITE_AGENT_MOCK=false`，否则 AI 助手走 mock。
- 生产数据库首次由本地 `pg_dump` 恢复，不执行 `init.sql`；`deploy/initdb/01-create-agent-db.sql` 只负责创建 `competition_agent` 库。
- **生产构建在本地**：2C2G 服务器不执行 `docker build` / `npm run build`。前端与 `competition-portal-server:latest`、`competition-portal-agent-service:latest` 镜像由本地 `deploy/publish.sh` 构建并上传，`deploy/docker-compose.prod.yml` 只引用镜像、不再含 `build`。
