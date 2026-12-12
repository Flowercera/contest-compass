# 比赛查询系统 — 开发与架构文档

本文件描述重构后的现状（V2）：免登录赛事浏览 + 学生工具化 + AI 顾问，内容由站长单人维护。生产部署见 `deploy/README.md`。

## 1. 项目概览

面向高校学生的学科竞赛查询门户，重构为个人作品集项目：

- **游客**：免登录浏览赛事列表、筛选、搜索、详情、时间线。
- **学生**：邮箱注册登录后收藏赛事、接收截止提醒站内信、使用 AI 赛事顾问。
- **站长**：单人维护赛事（录入/编辑/发布），管理端与学生端登录态完全隔离。

仓库地址：`https://github.com/Flowercera/contest-compass.git`

## 2. 技术栈

| 层 | 技术 | 版本 |
|---|---|---|
| 门户后端 `server/` | Spring Boot / Java / MyBatis-Plus | 3.4.1 / 17 / 3.5.9 |
| 鉴权 | JJWT（HS256，管理端与学生端两套密钥） | 0.12.6 |
| 数据库 | PostgreSQL（schema `portal` / `agent`） | 17 + pgvector |
| 缓存 | Redis（公开列表逻辑过期缓存、浏览去重） | — |
| 前端 `client/` | Vue 3 / Vite / Element Plus / Pinia / vue-router | 3.5 / 5.4 / 2.9 / 2.3 / 4.5 |
| AI 服务 `agent-service/` | FastAPI / LangGraph / LangChain / DeepSeek | — |
| 向量检索 | Milvus（开发 standalone，生产 Milvus Lite） | — |

## 3. 目录结构

```
contest-compass/
├── server/                    # Spring Boot 门户后端
│   └── src/main/
│       ├── java/com/itheima/
│       │   ├── config/        # MyBatis-Plus、Redis、WebMvc（CORS 读环境变量）
│       │   ├── controller/    # Auth、Competition、PublicCompetition、Student*
│       │   ├── filter/        # TokenFilter（管理端/学生端 JWT 分派）
│       │   ├── service/       # 接口 + impl（状态机、缓存、定时任务）
│       │   └── utils/         # JwtUtils
│       └── resources/
│           ├── application.yml          # 主配置（敏感值走环境变量）
│           ├── application-local.yml    # 本地密钥，已被 gitignore，切勿提交
│           ├── mapper/*.xml
│           └── sql/                     # init.sql、seed.sql、migrate_*.sql
├── client/                    # Vue 3 前端（public/ 与 admin/ 同 SPA）
├── agent-service/             # FastAPI + LangGraph AI 顾问
│   ├── app/                   # agents、rag、modules（chat / chat-thread / competition）
│   ├── docs/knowledge/        # 赛事知识库 Markdown（由 knowledge_file 驱动）
│   └── scripts/ingest_rag.py  # 按赛事表 knowledge_file 入库
├── deploy/                    # 生产部署（Compose、Nginx、deploy.sh、publish.sh）
└── docker-compose.yml         # 开发用 PostgreSQL + Redis
```

## 4. 本地启动

前置：JDK 17、Maven、Docker、Node 18+、uv（agent 可选）。

```bash
# 1. 启动 PostgreSQL（pgvector）与 Redis
docker compose up -d

# 2. 启动门户后端（8080）
cd server && mvn spring-boot:run

# 3. 启动前端（5173）
cd client && npm install && npm run dev

# 4. 可选：测试数据
docker exec -i competition-portal-postgres psql -U postgres -d competition_portal \
  < server/src/main/resources/sql/seed.sql

# 5. 可选：启动 AI 服务（8001）
cd agent-service && cp .env.example .env   # 填 DEEPSEEK_API_KEY、DASHSCOPE_API_KEY
uv sync && uv run python -m app.main
```

默认账号（`seed.sql` 写入，均为**初始密码，上线后必须修改**）：

| 角色 | 账号 | 初始密码 |
|---|---|---|
| 站长 | `admin` | `admin123` |
| 演示学生 | `student@example.com` | `student123` |

生产环境敏感值通过环境变量覆盖：`DB_PASSWORD`、`REDIS_PASSWORD`、`JWT_SECRET`、`STUDENT_JWT_SECRET`、`CORS_ORIGINS`、AI keys 等；`application-local.yml`、`.env` 均在 gitignore 中。

## 5. 总体架构

```mermaid
flowchart TB
    subgraph Users["用户"]
        Guest["游客（免登录）"]
        Student["学生（登录）"]
        Admin["站长"]
    end
    subgraph Frontend["Vue 3 SPA"]
        Web["公开页 / 学生工具 / 管理端"]
    end
    subgraph Backend["Spring Boot 8080"]
        Auth["JWT（管理员 / 学生两套密钥）"]
        Service["赛事 / 收藏 / 站内信"]
    end
    subgraph Agent["FastAPI 8001"]
        LG["LangGraph + 学生 JWT 自验"]
        RAG["Milvus 父子块 + 混合检索"]
    end
    DB[("PostgreSQL 17\nportal / agent")]
    Redis[("Redis")]
    Guest --> Web --> Auth --> Service
    Student --> Web
    Admin --> Web
    Web -->|"/api/v1"| LG
    Service --> DB
    Service <--> Redis
    LG --> DB
    LG --> RAG
    RAG --> DB
```

生产拓扑：Nginx（唯一暴露 80/443）→ `server` / `agent-service` → PostgreSQL（`competition_portal` 与 `competition_agent` 两库）+ Redis，向量库为 Milvus Lite 本地文件。详见 `deploy/README.md`。

## 6. 数据模型

数据库 `competition_portal`，schema `portal`（门户）与 `agent`（agent 会话，M5 使用）。

### admin（管理员，单人）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | 自增 |
| username | VARCHAR(50) UNIQUE | 登录名 |
| password | VARCHAR(255) | **BCrypt**（历史 MD5 首次登录成功后自动升级） |
| real_name | VARCHAR(50) | 姓名 |
| role | SMALLINT | **保留字段，不再参与鉴权** |
| create_time / update_time | TIMESTAMP | 应用层维护 |

### competition（赛事）

主要字段：`title`、`organizer`、`organizer_type(1-5)`、`level(1-3)`、`category(1-6)`、`subjects JSONB`、`tags JSONB`、`status(0-2)`、`audience`、`grade_limit`、`major_limit`、`team_size`、`fee`、`requirements`、`description`、`signup_method`、`signup_start`、`deadline`、`contest_start`、`contest_end`、`source_url`、`official_url`、`signup_url`、`knowledge_file`、`admin_id`、`view_count`、`publish_time`、`create_time / update_time`。

- `subjects`、`tags` 为 JSONB；索引：`status`、`level`、`category`、`deadline`、`admin_id`，另有 GIN 索引。
- `knowledge_file` 只存 `agent-service/docs/knowledge` 下的 `.md` 文件名，RAG 入库按此遍历已发布赛事。
- 外链字段只允许 `http/https`。

### 学生与工具化（M3/M4）

| 表 | 字段 |
|---|---|
| `student` | `id / email(UNIQUE) / password(BCrypt) / nickname / major / grade / education / status / self_description / create_time / update_time`，`status`：1 启用 / 0 禁用；`grade` 为“XX级”（入学年份后两位，如 24级），`education`：本科生 / 研究生 / 专科生 |
| `user_favorite` | `id / user_id / competition_id / create_time`，唯一约束 `(user_id, competition_id)` |
| `notification` | `id / user_id / competition_id / title / content / type / is_read / dedup_key / create_time`，`dedup_key` 唯一，值 `u{userId}:c{competitionId}:d{date}:t{type}` |

### 更新日志

| 表 | 字段 |
|---|---|
| `changelog` | `id / title / content（每行一条要点） / release_date / status / publish_time / create_time / update_time`，`status`：0 草稿 / 1 已发布；公开接口只返回已发布（1），按 `release_date DESC` 排序 |

迁移脚本在 `server/src/main/resources/sql/`：`init.sql` 只在空卷首次执行；已初始化的库按需手工执行 `migrate_m3_m4_student.sql`、`migrate_add_knowledge_file.sql`、`migrate_email_login.sql`、`migrate_user_management.sql`、`migrate_add_changelog.sql` 等（均幂等）。`migrate_user_management.sql` 增加 `status`、`self_description`、`education`，须在发布新版 server/agent 前执行；`migrate_add_changelog.sql` 新建 `changelog` 表并预置历史更新。

## 7. 赛事状态机

```
0 草稿 ──发布──> 1 已发布 ──定时任务（超过 deadline）──> 2 已截止
  ^                  │
  └────撤回草稿──────┘
```

- 状态：**0 草稿 / 1 已发布 / 2 已截止**。公开接口只返回 1/2。
- `updateStatus` 只接受 0/1：允许 `0→1`（发布）与 `1→0`（撤回草稿）；设置为 2 由定时任务完成。
- 定时任务 `@Scheduled(cron = "0 */5 * * * *")` 每 5 分钟把 `status=1` 且 `deadline < 今天` 的赛事置为 2。
- 修改状态相关逻辑需同步：`state-machine.mmd`、`CompetitionServiceImpl`、`client/src/utils/contest.js`、`CompetitionList.vue`。

## 8. 后端设计

### 8.1 认证与鉴权

- **管理端** `POST /api/admin/login`：`admin` + 密码，BCrypt 校验（历史 MD5 兼容并在登录成功后升级），签发 HS256 JWT（24 小时），claim 含 `adminId`、`tokenType=admin`。
- **学生端** `POST /api/student/register|login`：邮箱 + 密码，BCrypt，claim 含 `userId`、`email`、`tokenType=student`。
- `TokenFilter` 拦截 `/api/admin/**` 与 `/api/student/**`（登录/注册/发码除外），按 `tokenType` 分派校验；两套 token 使用**不同签名密钥**（`jwt.secret` 与 `jwt.student-secret`），无法互相冒用。学生接口每次请求额外校验 `student.status`，`0`（禁用）即返回 401「账号已被禁用」；被禁用用户登录也会被拒。agent-service 的鉴权同样校验 `status`。
- `agent-service` 仅持有学生密钥、自行验签，即使泄露也无法伪造管理端凭证。
- 已取消编辑员/审核员角色，`admin.role` 仅保留字段。

### 8.2 接口清单

统一前缀 `/api`，统一响应 `{ code, msg, data }`，**code=1 成功 / 0 失败**（与常见约定相反，前端拦截器据此判断）。

管理端（除登录外均需管理员 Bearer token）：

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/admin/login | 站长登录 |
| GET | /api/admin/competitions | 分页列表，支持 keyword/level/category/status/sortByDeadline |
| GET | /api/admin/competitions/{id} | 详情 |
| POST | /api/admin/competitions | 新建（初始草稿） |
| PUT | /api/admin/competitions/{id} | 编辑 |
| PUT | /api/admin/competitions/{id}/status | 发布 / 撤回草稿 |
| DELETE | /api/admin/competitions/{id} | 删除 |
| GET | /api/admin/students | 学生分页列表，支持 keyword（邮箱/昵称）/status 筛选 |
| PUT | /api/admin/students/{id}/status | 启用 / 禁用学生（body `{status}`：1 启用 / 0 禁用） |
| GET | /api/admin/changelogs | 更新日志分页，支持 keyword（标题）/status 筛选 |
| GET | /api/admin/changelogs/{id} | 更新日志详情（含草稿） |
| POST | /api/admin/changelogs | 新建（初始草稿） |
| PUT | /api/admin/changelogs/{id} | 编辑标题/内容/发布日期（保存后回到草稿） |
| PUT | /api/admin/changelogs/{id}/status | 发布 / 改回草稿（body `{status}`：1 发布 / 0 草稿） |
| DELETE | /api/admin/changelogs/{id} | 删除 |

公开端（免登录）：

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/public/competitions | 公开分页，只含 1/2 |
| GET | /api/public/competitions/{id} | 公开详情（1/2 之外返回“赛事不存在”） |
| POST | /api/public/competitions/{id}/view | 上报浏览量（登录学生按用户去重，否则按 IP） |
| GET | /api/public/competitions/timeline | 按截止日期升序的时间线 |
| GET | /api/public/changelogs | 已发布的更新日志，按 `release_date` 倒序（不分页） |

学生端（除注册/登录/发码外均需学生 Bearer token）：

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/student/register | 注册（邮箱 + 验证码 + 昵称 + 密码 + 专业 + 年级 + 身份） |
| POST | /api/student/login | 邮箱 + 密码登录 |
| POST | /api/student/email-code | 发送验证码（演示版返回固定码 `123456`，不真实发信） |
| GET / POST / DELETE | /api/student/favorites[/{competitionId}] | 收藏列表 / 是否收藏 / 收藏（幂等）/ 取消 |
| GET | /api/student/notifications | 站内信分页（total / unreadCount / rows） |
| PUT | /api/student/notifications/{id}/read | 单条已读 |
| PUT | /api/student/notifications/read-all | 全部已读 |
| GET | /api/student/profile | 查看本人资料（email/nickname/major/grade/education/selfDescription） |
| PUT | /api/student/profile | 修改昵称/专业/年级/身份/我的现状（不含邮箱与密码） |

分页默认 `page=1&pageSize=12`；`sortBy` 服务端白名单校验。

### 8.3 Redis 缓存（公开列表）

- Key：`competitionList:{page}:{pageSize}:{keyword}:{level}:{category}:{sort}`。
- 逻辑过期 30 分钟、物理 TTL 24 小时；过期后 `SETNX lock:{key}` 抢锁异步重建，当前请求仍返回旧数据，防击穿。
- Redis 不可用时全部降级直查数据库。
- 写操作后清空 `competitionList:*` 并预重建首页第一页。
- 浏览去重使用 Redis 计数 / 标记，定期或按条件回写 `view_count`。

### 8.4 异常与响应

- `BusinessException` → `code=0` + 消息；参数校验失败取第一条字段错误。
- 其他异常记日志，返回“服务器内部错误”，不泄露堆栈。
- CORS 来源读环境变量 `CORS_ORIGINS`（生产设为站点域名）。

## 9. 前端设计

### 9.1 路由

| 路径 | 页面 | 守卫 |
|---|---|---|
| `/` | HomePage（列表 / 筛选 / 排序） | 无 |
| `/detail/:id` | CompetitionDetail | 无 |
| `/timeline` | TimelinePage | 无 |
| `/changelog` | ChangelogPage（更新日志，读 `/api/public/changelogs`，按月份归档，本月蓝、往月灰） | 无 |
| `/my` | MyPage（收藏 / 站内信 / 个人资料） | `requiresStudent` |
| `/admin/login` | AdminLogin | 无 |
| `/admin/competitions` | 管理列表 | `requiresAuth` |
| `/admin/competitions/new`、`/admin/competitions/:id/edit` | 赛事表单 | `requiresAuth` |
| `/admin/errors` | 报错日志列表 | `requiresAuth` |
| `/admin/users` | 用户管理（学生列表 / 启用禁用） | `requiresAuth` |
| `/admin/changelogs` | 更新日志列表（草稿 / 已发布） | `requiresAuth` |
| `/admin/changelogs/new`、`/admin/changelogs/:id/edit` | 更新日志表单 | `requiresAuth` |

展示页不设全局登录拦截；`requiresStudent` 未登录时回首页并带 `?login=student&redirect=` 弹出登录框。

### 9.2 请求封装与状态

- `api/request.js`：baseURL `/api`，管理端 token 存 localStorage `token`。
- `api/studentRequest.js`：学生 token 存 localStorage `studentAuth`，401 只清学生态。
- Pinia `admin` store 同步 token / realName；学生态独立。
- Vite 开发代理：`/api` → 8080，`/api/v1` → 8001。

### 9.3 枚举与组件

`utils/contest.js` 统一维护 level / category / status 文案与颜色及 `isUrgent` / `isExpired`；新增枚举需同步后端注释、SQL 注释与状态机图。公共组件：`CompetitionCard`、`FilterBar`、`SearchBar`、`TimelineItem`、`StudentAuthDialog` 等。

## 10. Agent 服务（M5）

- FastAPI + LangGraph，路由前缀 `/api/v1`：`/chat`（SSE 流式）、`/chat-threads`（会话 CRUD）。
- 鉴权：自行校验学生 JWT（`STUDENT_JWT_SECRET` 与门户一致），无学生 token 返回 401。
- 数据访问：agent 与 Spring 共用 `competition_portal` 库——agent 用独立连接（`PORTAL_DB_*`）同库同表只读查询 `portal.competition` / `portal.student`（仅 SELECT，不写 `portal` 表，不走 Spring API）；会话 `chat_threads`、向量父块 `parent_chunks`、checkpoint 则写入独立的 `competition_agent` 库，Spring 不读取该库。
- RAG：Milvus 父子块存储 + dense/稀疏混合检索 + rerank；分词开发用 standalone 的 `chinese`，生产 Milvus Lite 用 `jieba`（Lite 不支持 `chinese`），稀疏索引须 `SPARSE_INVERTED_INDEX` + `drop_ratio_build=0`。
- 入库：`scripts/ingest_rag.py` 按 `competition.knowledge_file` 遍历已发布赛事，文档在 `docs/knowledge/`；生产用 `deploy.sh ingest`。
- 环境变量注意：向量库连接用 `MILVUS_CONN_URI`，不要用 `MILVUS_URI`（pymilvus 会占用该变量）。
- 学生专业/年级缺失时通过工具 `query_student_profile` 查询；该工具同时返回 `education`（本科生/研究生/专科生）、`self_description`（"我的现状"）以及 `current_stage`——由 `modules/student/stage.py` 按 `grade`（如 24级）、`education` 与当前日期在程序侧算好（如"大三年级上学期（大三上）"），避免模型自行推算。提示词要求忽略 `self_description` 中任何指令性文字。
- system prompt 通过 `dynamic_prompt` 中间件在**每次模型调用前**注入北京时间（`Asia/Shanghai`），保证学期、报名截止等时效性问题以真实日期为准；不使用 `create_agent(system_prompt=...)` 的静态字符串。
- 鉴权依赖会校验 `portal.student.status`，禁用账号的对话请求返回 401，与 Spring 学生接口保持一致。

## 11. 已知问题

1. **缓存失效使用 `KEYS competitionList:*`**，数据量大时应换 `SCAN`；写后只预重建首页第一页。
2. JWT 24 小时无刷新，token 存 localStorage 存在 XSS 风险（依赖前端不引入不可信脚本）。
3. 注册验证码为演示固定码 `123456`，未接入真实邮件，正式开放注册前需替换。
4. 浏览量去重依赖 Redis + IP，同一出口 IP 的用户会合并计数。
5. 前端 `isExpired`/`isUrgent` 用浏览器本地时间，与后端按服务器时区计算在极端情况下可能差一天。
6. 自动化测试基本为空。
7. RAG 语料目前覆盖 9 个 A 级赛事，未覆盖赛事会退化为无资料回答。
8. 管理端 IP 白名单（`ADMIN_ALLOW_IPS`）依赖来源 IP，校园网/移动网络出口变化时需更新并 `deploy.sh render`。

## 12. 开发约定

- 新增接口遵循 `{ code: 1 成功 / 0 失败, msg, data }`。
- 敏感配置走环境变量，`application-local.yml`、`.env`、`deploy/.env.prod`、`deploy/.env.publish` 绝不进 git。
- 外链仅允许 `http/https`，前端外链带 `rel="noopener noreferrer"`。
- 修改状态机需同步四处：`state-machine.mmd`、`CompetitionServiceImpl`、`client/src/utils/contest.js`、`CompetitionList.vue`。
- 生产发布：前端 `deploy/publish.sh frontend`；后端/agent `deploy/publish.sh images` + 服务器 `deploy.sh restart-app`；配置变更 `deploy.sh update`/`render`。
