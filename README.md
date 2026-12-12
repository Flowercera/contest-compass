# Contest Compass · 高校学科竞赛查询与 AI 顾问平台

免登录的竞赛信息站 + 登录后的个人竞赛管理工具 + AI 赛事顾问。

> **V2 重构版。** 旧版（校内竞赛查询系统，编辑员/审核员双角色）见 [competition-portal](https://github.com/Flowercera/competition-portal)。本版按 [`SCOPE.md`](SCOPE.md) 重构为个人作品集项目：内容由站长单人维护，游客免登录浏览，学生登录后解锁工具化功能与 AI 助手。

## 功能

- **游客（免登录）**：赛事列表、分类筛选、关键词搜索、排序、详情、时间线、更新日志。展示页全程无登录提示。
- **学生（邮箱注册登录）**：收藏赛事、截止提醒站内信（每日 08:00 扫描，提前 3 天，`dedup_key` 幂等）、AI 赛事顾问；"我的"页可编辑昵称/专业/年级/身份与"我的现状"。演示阶段注册验证码固定为 `123456`。
- **站长（管理员）**：赛事录入/编辑/发布/截止、学生用户列表与启用/禁用、更新日志发布、报错日志查看，单人维护；管理端与学生端登录态完全隔离。

## 技术栈

| 层 | 技术 |
|---|---|
| 门户后端 `server/` | Spring Boot 3.4.1 · Java 17 · MyBatis-Plus 3.5.9 |
| 前端 `client/` | Vue 3 · Vite 5 · Element Plus · Pinia · vue-router |
| AI 服务 `agent-service/` | FastAPI · LangGraph · LangChain · DeepSeek |
| 数据 | PostgreSQL 17 + pgvector · Redis · Milvus（RAG） |

响应统一为 `{ code, msg, data }`（`code=1` 成功 / `0` 失败）。赛事状态：`0 草稿 / 1 已发布 / 2 已截止`，公开接口只返回 1/2。

## 架构

```
浏览器 (Vue SPA, 5173)
├── /api/**       → Spring Boot 8080（门户：赛事/账号/收藏/站内信）
└── /api/v1/**    → FastAPI 8001（AI 顾问，学生 JWT 鉴权）

PostgreSQL 单实例
├── competition_portal 库  ← Spring Boot 写入
└── competition_agent 库   ← FastAPI 写入 + LangGraph checkpoint
Redis：公开列表逻辑过期缓存
向量库：本地 Milvus standalone（生产用 Milvus Lite）
```

## 目录结构

```
contest-compass/
├── server/          # Spring Boot 门户后端
├── client/          # Vue 3 前端
├── agent-service/   # FastAPI + LangGraph AI 顾问
├── deploy/          # 生产部署（Docker Compose + Nginx + Milvus Lite）
├── docker-compose.yml
├── SCOPE.md         # 重构范围与里程碑
├── DEVELOPMENT.md   # 架构、接口、缓存与已知问题
└── AGENT_MIGRATION.md
```

## 快速开始

前置：JDK 17、Maven、Node 18+、Docker。

```bash
# 1. 启动 PostgreSQL（pgvector）与 Redis
docker compose up -d

# 2. 启动门户后端（8080）
cd server && mvn spring-boot:run

# 3. 启动前端（5173）
cd client && npm install && npm run dev
```

可选的测试数据：

```bash
docker exec -i competition-portal-postgres psql -U postgres -d competition_portal \
  < server/src/main/resources/sql/seed.sql
```

### AI 顾问（可选）

```bash
cd agent-service
cp .env.example .env          # 填入 DEEPSEEK_API_KEY 等配置
uv sync
uv run python -m app.main
```

默认账号（`seed.sql` 写入的**初始值，部署后必须修改**）：

| 角色 | 账号 | 初始密码 |
|---|---|---|
| 站长 | `admin` | `admin123` |
| 演示学生 | `student@example.com` | `student123` |

> `init.sql` 只在空数据卷首次启动时执行。已初始化的库按情况手工执行迁移：
> 旧库（学生表为 `username`/`school`）先执行 `server/src/main/resources/sql/migrate_email_login.sql`（改 `username` 为 `email`、删 `school`），
> 再执行 `migrate_m3_m4_student.sql`；仅有 M1/M2、尚无学生表的库直接执行 `migrate_m3_m4_student.sql`。
> 用户管理功能上线前另需执行 `migrate_user_management.sql`（新增 `status`、`self_description`、`education`），须在发布新版 server/agent 镜像之前完成。

## 生产部署

线上拓扑：Nginx（唯一暴露 80/443）+ server + agent-service + PostgreSQL（两库）+ Redis，向量库用 Milvus Lite 本地文件。镜像在本地构建后上传，2C2G 服务器不在机内构建。步骤与日常更新见 [`deploy/README.md`](deploy/README.md)。

```bash
bash deploy/publish.sh all    # 本地：构建前端与镜像并上传
bash deploy/deploy.sh up      # 服务器：用已上传的镜像启动全部服务
```

## 说明

- `application-local.yml`、`.env` 等本地密钥文件已被 gitignore，请勿提交。
- 赛事官网/报名外链仅允许 `http/https`，前端外链均带 `rel="noopener noreferrer"`。
- 管理员与学生密码均使用 BCrypt；历史 MD5 管理员密码在首次登录成功后自动升级。
