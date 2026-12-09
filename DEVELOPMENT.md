# 比赛查询系统 — 开发与架构文档

> 重建说明：项目开发于 2026-07-31 ~ 2026-08-23。前端主要由 Codex 编写，后端和部分前端功能由 Claude Code 编写。Claude Code 的会话记录已被其默认的 30 天清理机制删除，本文档根据现有代码、git 历史、`PROJECT_SPEC.md` 和残留配置于 2026-11-18 重建。

## 1. 项目概览

面向高校学生的学科竞赛查询门户：学生浏览赛事；编辑员录入和维护赛事；审核员负责发布、打回、截止和维护。管理端与学生端在同一个 Vue SPA 内，通过路由和角色区分。

仓库地址：`https://github.com/Flowercera/competition-portal.git`

## 2. 技术栈

| 层 | 技术 | 版本 |
|---|---|---|
| 后端框架 | Spring Boot | 3.4.1 |
| JDK | Java | 17 |
| ORM | MyBatis-Plus | 3.5.9 |
| 鉴权 | JJWT (jjwt-api/impl/jackson) | 0.12.6 |
| 缓存 | Redis (spring-boot-starter-data-redis) | — |
| 数据库 | MySQL | 8.x（utf8mb4） |
| 前端框架 | Vue | 3.5 |
| UI | Element Plus | 2.9 |
| 状态管理 | Pinia | 2.3 |
| 路由 | vue-router | 4.5 |
| HTTP | axios | 1.7 |
| 构建 | Vite | 5.4 |

## 3. 目录结构

```
competition-portal/
├── PROJECT_SPEC.md            # 项目规格（功能、运营预估、成本）
├── DEMO_SCRIPT.md             # 演示视频文稿
├── DEMO_DATA.txt              # 演示数据说明
├── architecture.mmd           # 架构图（Mermaid）
├── state-machine.mmd          # 五态状态机（Mermaid）
├── server/                    # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/itheima/
│       │   ├── CompetitionPortalApplication.java
│       │   ├── config/        # MyBatis-Plus、Redis、WebMvc(CORS)、Async 配置
│       │   ├── controller/    # 认证、管理端赛事、公开端赛事、文件上传
│       │   ├── dto/           # LoginDTO、CompetitionSaveDTO、CompetitionStatusDTO
│       │   ├── exception/     # BusinessException、GlobalExceptionHandler
│       │   ├── filter/        # TokenFilter（JWT 校验）
│       │   ├── mapper/        # AdminMapper、CompetitionMapper
│       │   ├── pojo/          # Admin、Competition、Result、PageResult、RedisData
│       │   ├── service/       # 接口 + impl
│       │   └── utils/         # JwtUtils
│       └── resources/
│           ├── application.yml          # 主配置
│           ├── application-local.yml    # 本地密钥（已被 gitignore，切勿提交）
│           ├── mapper/CompetitionMapper.xml
│           └── sql/init.sql、seed.sql
└── client/                    # Vue 3 前端
    ├── vite.config.js         # @ 别名；/api、/uploads 代理到 8080
    └── src/
        ├── api/               # request 拦截器、auth、competition
        ├── assets/styles/     # global.css、variables.css
        ├── components/        # admin/*、public/*
        ├── router/index.js
        ├── store/admin.js     # Pinia：token、realName、role
        ├── utils/contest.js   # 枚举映射、时间判断
        └── views/             # public/*、admin/*
```

## 4. 本地启动

前置：JDK 17、Maven、MySQL 8、Redis、Node 18+。

```bash
# 1. 初始化数据库
mysql -uroot -p < server/src/main/resources/sql/init.sql
mysql -uroot -p competition_portal < server/src/main/resources/sql/seed.sql   # 可选测试数据

# 2. 启动 Redis（默认 localhost:6379）

# 3. 启动后端（端口 8080）
cd server && mvn spring-boot:run

# 4. 启动前端（Vite 默认 5173）
cd client && npm install && npm run dev
```

默认账号（seed 后）：

| 账号 | 密码 | 角色 |
|---|---|---|
| admin | admin123 | 1 = 审核员 |
| editor | admin123 | 0 = 编辑员 |

`application.yml` 中数据库默认 `root/1234`，按本机情况修改。生产环境务必通过环境变量覆盖：

- `JWT_SECRET`

> 注意：`application-local.yml` 里存有真实的阿里云 AccessKey 明文。该文件已被 `.gitignore` 排除，不会提交；但建议尽快在阿里云控制台轮换这对密钥。

## 5. 总体架构

```mermaid
flowchart TB
    subgraph Users["用户层"]
        Student["学生"]
        Editor["编辑员"]
        Reviewer["审核员"]
    end
    subgraph Frontend["前端 · Vue 3 + Element Plus"]
        Web["响应式 SPA"]
    end
    subgraph Backend["后端 · Spring Boot 3"]
        Auth["JWT 认证 + 角色校验"]
        Service["五态审核状态机"]
    end
    subgraph Cache["缓存层"]
        Redis["Redis 逻辑过期缓存"]
    end
    subgraph Data["数据层"]
        MySQL[("MySQL")]
    end
    Student --> Web
    Editor --> Web
    Reviewer --> Web
    Web -->|"HTTP /api"| Auth --> Service
    Service <-->|"读写缓存"| Redis
    Service -->|"CRUD"| MySQL
```

## 6. 数据模型

### admin

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | 自增 |
| username | VARCHAR(50) UNIQUE | 登录名 |
| password | VARCHAR(255) | **MD5** 存储 |
| real_name | VARCHAR(50) | 姓名 |
| phone | VARCHAR(20) | 库中存在，实体类未映射 |
| role | TINYINT | 0 = 编辑员，1 = 审核员 |
| create_time / update_time | DATETIME | 自动维护 |

### competition

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT PK | 自增 |
| title | VARCHAR(200) | 赛事名称 |
| organizer | VARCHAR(200) | 主办单位 |
| level | SMALLINT | 1 省级 / 2 国家级 / 3 国际级（不收录校内赛事） |
| category | TINYINT | 1 学科竞赛 / 2 创新创业 / 3 文体活动 |
| status | TINYINT | 0 草稿 / 1 已发布 / 2 已截止 / 3 维护中 / 4 待修改 |
| review_comment | VARCHAR(500) | 打回或转维护的原因 |
| requirements | TEXT | 参赛要求 |
| description | TEXT | 赛事介绍 |
| signup_method | VARCHAR(500) | 报名方式 |
| deadline | DATE | 报名截止日期 |
| admin_id | BIGINT | 创建人 |
| publish_time | DATETIME | 首次发布时写入 |
| create_time / update_time | DATETIME | 自动维护 |

索引：`status`、`level`、`category`、`deadline`、`admin_id`。

### 学生与工具化（M3/M4，PostgreSQL）

| 表 | 字段 | 说明 |
|---|---|---|
| `student` | `id / email(UNIQUE) / password(BCrypt) / nickname / major / grade / create_time / update_time` | 注册必填邮箱、密码、昵称、专业、年级；验证码仅请求校验，不入库 |
| `user_favorite` | `id / user_id / competition_id / create_time` | 唯一约束 `(user_id, competition_id)`，随学生/赛事级联删除 |
| `notification` | `id / user_id / competition_id / title / content / type / is_read / dedup_key / create_time` | `dedup_key` 唯一，值为 `u{userId}:c{competitionId}:d{date}:t{type}` |

迁移脚本：`server/src/main/resources/sql/migrate_m3_m4_student.sql`（建表）、`migrate_email_login.sql`（将 `username` 改为 `email` 并删除 `school`）；均幂等，已初始化过的库需手工执行。旧 `username` 结构的库须先执行 `migrate_email_login.sql`，再执行 `migrate_m3_m4_student.sql`。

## 7. 赛事状态机

```mermaid
stateDiagram-v2
    [*] --> draft: 编辑员新建
    draft --> published: 审核员发布
    draft --> revision: 审核员打回（附原因）
    published --> closed: 审核员截止
    published --> maintenance: 审核员转维护
    closed --> maintenance: 审核员转维护
    maintenance --> draft: 编辑员保存后自动
    revision --> draft: 编辑员保存后自动
    published --> closed: 定时任务（超过 deadline）
```

状态可见性与可操作性：

| 状态 | 学生可见 | 编辑员可编辑 | 审核员可操作 |
|---|---|---|---|
| 0 草稿 | 否 | 是 | 发布、打回、删除 |
| 1 已发布 | 是 | 否 | 截止、转维护、删除 |
| 2 已截止 | 是（灰色） | 否 | 转维护、删除 |
| 3 维护中 | 是（黄色提示） | 是（保存后回草稿） | 删除 |
| 4 待修改 | 否 | 是（显示打回原因，保存后回草稿） | 删除 |

后端只允许编辑 `0/3/4` 三种状态（`CompetitionController.EDITABLE_STATUS`）。`3/4` 保存后状态重置为 `0` 并清空 `reviewComment`。

## 8. 后端设计

### 8.1 认证与鉴权

- `POST /api/admin/login`：用户名 + MD5(密码) 比对，签发 HS256 JWT（默认 24 小时），claims 含 `adminId`、`username`、`role`；返回 `token`、`realName`、`role`。
- `TokenFilter`（`@Order(1)`）拦截所有 `/api/admin/**`（登录除外）：校验 `Authorization: Bearer <token>`，解析后把 `adminId`、`adminRole` 放进 request attribute；失败返回 401。
- 角色校验在 `CompetitionController.checkRole()`：新建/编辑要求 role=0（编辑员），状态变更/删除要求 role=1（审核员）。
- 前端 localStorage 里存的 role 只用于界面展示，真正的权限以后端为准。

学生鉴权（M3）：

- `POST /api/student/register`、`POST /api/student/login` 公开，密码 BCrypt（`spring-security-crypto`），注册即登录；登录使用邮箱 + 密码。
- `POST /api/student/email-code` 公开：演示版不真实发信，校验邮箱格式与未注册后返回固定 `mockCode`（配置项 `student.register.fixed-code`，默认 `123456`）；接入真实邮件时替换该实现。
- JWT claims：`userId`、`email`、`nickname`、`tokenType=student`；管理端 claims 增加 `tokenType=admin`。
- `TokenFilter` 同时拦截 `/api/admin/**` 与 `/api/student/**`：学生分支要求 `tokenType=student` 且 `userId` 存在，管理分支要求 `adminId` 存在，两套 token 无法互相冒用（学生 token 访问管理接口返回 401，反之亦然）。
- 前端学生登录态单独存 localStorage `studentAuth`（`{ token, user }`），请求走独立的 `api/studentRequest.js`，401 只清学生态并跳 `/?login=student`，不影响管理端登录。

### 8.2 接口清单

统一前缀 `/api`，统一响应体 `{ code, msg, data }`，**code=1 成功，code=0 失败**（与常见约定相反，前端拦截器据此判断）。

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | /api/admin/login | 登录 | 公开 |
| GET | /api/admin/competitions | 管理端分页列表，支持 keyword/level/category/status/sortByDeadline | 登录 |
| GET | /api/admin/competitions/{id} | 管理端详情 | 登录 |
| POST | /api/admin/competitions | 新建（初始草稿） | 编辑员 |
| PUT | /api/admin/competitions/{id} | 编辑（仅 0/3/4） | 编辑员 |
| PUT | /api/admin/competitions/{id}/status | 变更状态，可带 reviewComment | 审核员 |
| DELETE | /api/admin/competitions/{id} | 删除 | 审核员 |
| POST | /api/admin/upload | 上传附件 | 登录 |
| GET | /api/public/competitions | 公开分页，只含 1/2/3 | 公开 |
| GET | /api/public/competitions/{id} | 公开详情 | 公开 |
| GET | /api/public/competitions/timeline | 时间线（按 deadline 升序，状态 1/2/3） | 公开 |

分页默认 `page=1&pageSize=12`。`sortByDeadline` 只接受 `ASC`/`DESC`（服务端白名单校验后拼接进 SQL）。

学生接口（M3/M4）：`register`、`login`、`email-code` 公开，其余需学生 Bearer token。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/student/register | 注册（邮箱 + 验证码 + 昵称 + 密码 + 专业 + 年级），返回 token + user |
| POST | /api/student/login | 邮箱 + 密码登录，返回 token + user |
| POST | /api/student/email-code | 发送验证码（演示版返回 mockCode，不真实发信） |
| GET | /api/student/favorites | 收藏列表（join 赛事摘要） |
| GET | /api/student/favorites/{competitionId} | 是否已收藏 |
| POST | /api/student/favorites/{competitionId} | 收藏（幂等） |
| DELETE | /api/student/favorites/{competitionId} | 取消收藏 |
| GET | /api/student/notifications | 站内信分页，返回 `total/unreadCount/rows` |
| PUT | /api/student/notifications/{id}/read | 单条已读 |
| PUT | /api/student/notifications/read-all | 全部已读 |

截止提醒：`StudentToolServiceImpl.scanDeadlineReminders()` 每日 08:00 执行，扫描「已收藏、已发布、`deadline` 在 3 天内」的赛事，按 `dedup_key` 幂等写入 `notification`（`ON CONFLICT DO NOTHING`）。收藏写入前校验赛事公开可见（status 1/2）。

### 8.3 Redis 缓存（公开列表）

- Key：`competitionList:{page}:{pageSize}:{keyword}:{level}:{category}:{sort}`
- 逻辑过期 30 分钟（`RedisData.expireTime`），物理 TTL 24 小时。
- 逻辑未过期：直接返回。
- 已过期：尝试 `SETNX lock:{key}`（10 秒）抢锁，抢到则用 `cacheRebuildExecutor` 线程池异步重建，当前请求仍返回旧数据；没抢到也直接返回旧数据。防止缓存击穿。
- Redis 不可用：所有读/写缓存操作都 try-catch 降级为直接查库，不影响主流程。
- 写操作（增删改、状态变更、定时任务）后清空 `competitionList:*` 并预重建首页第一页。
- 定时任务：`@Scheduled(cron = "0 */5 * * * *")` 每 5 分钟把 `status=1` 且 `deadline < 今天` 的赛事置为 `2`（已截止）。

### 8.4 异常与响应

- 业务异常 `BusinessException` → `code=0` + 消息。
- 参数校验失败 → 取第一条字段错误消息。
- 其他异常 → 记日志，返回"服务器内部错误"，不泄露堆栈。
- CORS：`WebMvcConfig` 允许所有来源/方法/头（开发期配置）。

## 9. 前端设计

### 9.1 路由

| 路径 | 页面 | 说明 |
|---|---|---|
| `/` | HomePage | 学生端赛事列表，搜索/筛选/排序 |
| `/detail/:id` | CompetitionDetail | 赛事详情 |
| `/timeline` | TimelinePage | 按截止日期排列的时间线 |
| `/my` | MyPage | 我的：收藏 / 站内信（`meta.requiresStudent`） |
| `/admin/login` | AdminLogin | 管理登录 |
| `/admin/competitions` | CompetitionList | 赛事管理（含移动端卡片视图） |
| `/admin/competitions/new` | CompetitionForm | 新建 |
| `/admin/competitions/:id/edit` | CompetitionForm | 编辑（3/4 状态顶部提示原因） |

`requiresAuth` 路由在 `beforeEach` 里检查 localStorage 的 token；`requiresStudent` 路由检查 `studentAuth` 的 token，未登录回首页并带 `?login=student&redirect=` 自动弹出登录框。展示页（`/`、`/detail/:id`、`/timeline`）不设任何守卫。

### 9.2 请求封装

`api/request.js`：baseURL `/api`，超时 10 秒；请求自动带 Bearer token；响应 `code===0` 时弹错误并 reject；HTTP 401 清 token 跳登录页。

### 9.3 状态管理

Pinia `admin` store：token、realName、role 同步到 localStorage；getter `isLoggedIn`。开发者模式下 Vite 将 `/api` 代理到 `http://localhost:8080`，`/api/v1` 代理到 agent 服务 `http://127.0.0.1:8001`。

### 9.4 组件

- public：`CompetitionCard`、`CompetitionCardList`、`FilterBar`、`SearchBar`、`TimelineItem`
- admin：`AdminHeader`、`AdminSidebar`
- common：`AppHeader`、`AppFooter`

### 9.5 枚举与展示

`utils/contest.js` 统一维护 level/category/status 文案与颜色；`isUrgent`（7 天内截止）、`isExpired`。新增枚举值必须同步修改此处及后端注释、SQL 注释、状态机图。

## 10. 设计决策与已知问题

以下是重建时发现、后续开发值得注意的点：

1. ~~**密码使用 MD5 无盐存储**~~（已迁移：管理员与学生密码均使用 BCrypt；历史 MD5 管理员密码首次登录成功后自动升级）。
2. **公开详情接口只拦截草稿**（`status == 0` 返回"赛事不存在"），而列表只返回 1/2/3。也就是说状态 4（待修改）可以通过直达详情 URL 访问，与状态机"学生不可见"的约定不一致。建议改为 `status NOT IN (0, 4)` 或白名单。
3. **缓存失效使用 `KEYS competitionList:*`**，数据量大时应换成 `SCAN`；写后只预重建首页第一页，其余分页靠首次访问重建。
4. JWT 24 小时无刷新机制，过期后需重新登录；token 存在 localStorage，存在 XSS 风险（依赖前端不引入不可信脚本）。
5. 附件为单附件，`reviewComment` 依赖 MyBatis-Plus `FieldStrategy.ALWAYS` 才能被清空。
6. CORS 全放开，生产环境应收敛到前端域名。
7. 前端 `isExpired`/`isUrgent` 用浏览器本地时间，与后端按服务器时区计算的截止逻辑在极端情况下可能差一天。
8. 测试覆盖为空，`mvn test` 仅有空壳。

## 11. Git 历史

```
69a7e82  2026-08-22  添加 Redis 逻辑过期缓存 + OSS 附件存储 + 安全加固
9d9c017  2026-08-01  添加项目功能说明文档（含运营预估、资源需求、成本分析）
f5a03b0  2026-08-01  双角色审核流程 + 五态状态机改造
08b9255  2026-08-01  比赛查询系统（网页版）初始版本
```

reflog 里还有一个 2026-08-20 被 reset 掉的提交 `a34e435`（演示视频文稿和演示数据准备清单），`git show a34e435` 可查看。

## 12. 已丢失的开发记录

| 内容 | 状态 |
|---|---|
| 前端开发会话（Codex） | 保留在 `C:\Users\w2005\.codex\sessions\2026\07\31\`，主会话约 1MB |
| 后端开发会话（Claude Code） | **已丢失** —— Claude Code 默认 30 天清理，本地留存最早只到 2026-10-20 |
| 项目级 CLAUDE.md / AGENTS.md | 从未创建 |
| 需求的原始文档 | 保留：`PROJECT_SPEC.md`、`client/FRONTEND_SPEC.md`、`client/ROLE_UPGRADE.md`、`client/STATUS_UPGRADE.md` |

## 13. 后续开发约定

- 修改状态机的三处联动：`state-machine.mmd`、`CompetitionServiceImpl.updateStatusWithComment`、前端 `utils/contest.js` 与 `CompetitionList.vue` 的按钮条件。
- 新增接口遵循 `{ code: 1 成功 / 0 失败, msg, data }`。
- 新增配置项放 `application.yml`，敏感值走环境变量，绝不进 git。
- 新的开发会话请先读本文档和 `PROJECT_SPEC.md`。
