# 赛事门户重构 — 范围定义（SCOPE）

> 创建：2026-11-21
> 状态：已定稿，后续实现以本文为准
> 关联：`PROJECT_SPEC.md`（原始需求）、`DEVELOPMENT.md`（现有架构）、`AGENT_MIGRATION.md`（agent 迁移交接）

## 0. 变更摘要

原项目为「校内竞赛查询系统」：学生浏览、编辑员录入、审核员审核发布，因校方需求终止而停摆。现转为**个人作品集项目**部署上线，求职方向为**后端 + agent**。

核心变化：

- 内容由**站长一人**维护，取消编辑员/审核员双角色审核流
- 赛事范围从校内扩到公网，但只做**一次性采集**，不做定时爬虫与运营
- 浏览保持免登录；学生注册后解锁工具化功能与 AI 助手
- 数据层从 MySQL 迁移到 **PostgreSQL（单实例双 schema）**，向量检索用 **Milvus**

## 1. 定位

一句话：**免登录的竞赛信息站 + 登录后的个人竞赛管理工具 + AI 助手**。

- 性质：作品集 / 求职展示，不追求真实用户量和全量覆盖
- 用户：游客（浏览）、学生（注册后工具化）、站长（内容维护）
- 数据规模：几百到几千条精选赛事，一次性采集入库

## 2. 范围

### 做

- 免登录赛事浏览：列表、筛选、搜索、排序、详情、时间线
- 站长后台：赛事录入 / 编辑 / 发布 / 截止（单人）
- 学生账号：注册 / 登录 / JWT
- 工具化：收藏、截止提醒（站内信）
- AI 助手：接入现有 FastAPI agent 框架，先跑通会话
- 部署上线：Docker + 云服务器

### 不做（本期）

- 编辑员 / 审核员双角色审核流
- 定时爬虫、多源聚合、数据运维
- 学生提交赛事（UGC）
- agent 的复杂能力（个性化推荐、审批中断卡片等，先跑通基础会话）
- 运营、推广、真实获客

## 3. 角色与权限

| 角色 | 身份 | 权限 |
|---|---|---|
| 游客 | 未登录 | 浏览列表 / 详情 / 时间线（`/`、`/detail/:id`、`/timeline`） |
| 学生 | 注册用户 | 游客权限 + 收藏 + 站内信 + AI 助手 |
| 站长 | 管理员 | 赛事全部维护权限 + 学生权限 |

登录边界：

- 展示页**完全免登录**，不得出现登录提示或跳转
- 只有工具化页面和 `/assistant` 需要登录
- 路由守卫只覆盖需登录页面，**禁止全局登录拦截**
- 管理员登录态（`token`/`role`）与学生登录态（`studentAuth`）互相隔离

## 4. 数据模型

> 以下为定稿草案；`competition` 字段清单在「赛事表重建」讨论中最终确认。

### 4.1 competition（赛事，重建）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT IDENTITY | 主键 |
| title | VARCHAR(200) | 赛事名称 |
| organizer | VARCHAR(200) | 主办单位 |
| organizer_type | SMALLINT | 主办类型：1政府 2学会 3高校 4企业 5其他 |
| level | SMALLINT | 1省级 2国家级 3国际级（不收录校内赛事） |
| category | SMALLINT | 1学科竞赛 2创新创业 3设计创意 4文体活动 5职业技能 6其他 |
| subjects | JSONB | 学科领域数组（受控词表），如 `["计算机","数学"]`，GIN 索引 |
| status | SMALLINT | 0草稿 1已发布 2已截止 |
| audience | VARCHAR(200) | 面向对象，如「全国高校在校生」 |
| grade_limit | VARCHAR(200) | 年级限制 |
| major_limit | VARCHAR(200) | 专业限制 |
| team_size | VARCHAR(50) | 个人 / 团队人数 |
| fee | VARCHAR(100) | 报名费 |
| requirements | TEXT | 参赛要求 |
| description | TEXT | 赛事介绍 |
| signup_method | VARCHAR(500) | 报名方式 |
| signup_start | DATE | 报名开始日期 |
| deadline | DATE | 报名截止日期 |
| contest_start | DATE | 比赛开始 |
| contest_end | DATE | 比赛结束 |
| source_url | VARCHAR(500) | 数据来源页（采集溯源） |
| official_url | VARCHAR(500) | 赛事官网 / 主页（了解详情），仅允许 http/https |
| signup_url | VARCHAR(500) | 直接报名入口，仅允许 http/https；为空时回退 official_url |
| tags | JSONB | 自由标签（预置 + 自输），GIN 索引 |
| admin_id | BIGINT | 维护人（站长） |
| view_count | BIGINT | 浏览量，默认 0，驱动「最热」排序 |
| publish_time | TIMESTAMP | 首次发布时间 |
| create_time | TIMESTAMP | 创建时间 |
| update_time | TIMESTAMP | 更新时间（应用层维护） |

索引：`status`、`level`、`category`、`deadline`、`admin_id`、`view_count`；`subjects`、`tags` 建 GIN 索引。

排序口径：`create_time`（最新）/ `deadline`（截止）/ `view_count`（最热）。「最热」按浏览量计，不做 CTR 曝光埋点。

外链安全：`official_url` / `signup_url` 保存时校验协议，只允许 `http/https`；前端外链 `target="_blank"` 必须带 `rel="noopener noreferrer"`。

学科受控词表（`subjects` 取值）：数学、物理、化学、生物、计算机、电子电气、机械、土木建筑、环境能源、经管、金融、法学、公共管理、外语、文学、新闻传播、艺术设计、医学、体育、综合。

### 4.2 admin（管理员，保留）

`id / username / password(BCrypt) / real_name / role / create_time / update_time`

- 只保留站长一个账号；`role` 字段保留但不再区分编辑/审核

### 4.3 student（学生，新增）

`id / email(UNIQUE) / password(BCrypt) / nickname / major / grade / create_time / update_time`

### 4.4 user_favorite（收藏，新增）

`id / user_id / competition_id / create_time`，唯一索引 `(user_id, competition_id)`

### 4.5 notification（站内信，新增）

`id / user_id / competition_id / title / content / type / is_read / dedup_key / create_time`

- 截止提醒：定时任务扫描「已收藏且 X 天内截止」的赛事，按 `dedup_key`（`u{userId}:c{competitionId}:d{date}:t{type}`）唯一约束幂等写入

### 4.6 agent 侧（agent schema，沿用现有）

`chat_threads / messages / LangGraph checkpoint`，由 FastAPI 独占写入。向量表同样放在 `agent` schema。

## 5. 状态机（简化）

```
draft(0) --发布--> published(1)
published(1) --定时任务：deadline < 今天--> closed(2)
published(1) / closed(2) --改回草稿--> draft(0)
```

- 删除状态 3（维护中）、4（待修改）及 `review_comment`
- 无手动「截止」动作：`closed` 只由定时任务按截止日期写入
- 站长可编辑 `draft`；`published`/`closed` 需先改回 `draft`
- 改回草稿后公开接口（只返回 1/2）立即不再展示
- 同步修改：`state-machine.mmd`、`CompetitionServiceImpl`、前端 `utils/contest.js` 与 `CompetitionList.vue`

## 6. 接口清单

统一前缀 `/api`，响应 `{ code, msg, data }`，**code=1 成功 / 0 失败**。

| 方法 | 路径 | 权限 |
|---|---|---|
| GET | /api/public/competitions | 公开 |
| GET | /api/public/competitions/{id} | 公开 |
| GET | /api/public/competitions/timeline | 公开 |
| POST | /api/admin/login | 公开 |
| GET/POST/PUT/DELETE | /api/admin/competitions/** | 站长 |
| PUT | /api/admin/competitions/{id}/status | 站长 |
| POST | /api/admin/upload | 站长 |
| POST | /api/student/register | 公开 |
| POST | /api/student/login | 公开 |
| POST | /api/student/email-code | 公开 |
| GET/POST/DELETE | /api/student/favorites/** | 学生 |
| GET/PUT | /api/student/notifications/** | 学生 |
| * | /api/v1/**（FastAPI agent） | 学生（Bearer JWT） |

## 7. 数据库与部署架构

```
PostgreSQL 单实例
├── schema portal  ← Spring Boot 唯一写入（competition/student/admin/favorite/notification）
└── schema agent   ← FastAPI 写入（chat_threads/messages/checkpoint/parent_chunks）

Milvus（etcd + MinIO + standalone）← 赛事语料向量（dense + BM25，内置 rerank）
Redis：公开列表逻辑过期缓存
Spring Boot 8080 / FastAPI 8001 / Vue SPA / Nginx
```

约定：

- 两个 schema 各归各的写入方：Spring 独占写 `portal`，FastAPI 独占写 `agent`，互不写对方数据；agent 用独立连接（`PORTAL_DB_*`）直接只读查询 `portal.competition` / `portal.student`（仅 SELECT，不写 `portal` 表），不走 Spring API
- 向量层基于 Milvus（LangChain `Milvus` VectorStore）：父块存 PostgreSQL、子块存 Milvus，dense + BM25 混合检索后由内置 rerank 重排
- 部署用 `docker-compose` 一键起；资源目标 2核2G 可运行、4核8G 更舒适
- 迁移要点：JDBC 驱动与 URL、DDL 方言（IDENTITY / TIMESTAMP / COMMENT ON）、`update_time` 改应用层维护、`LIKE` 改 `ILIKE`

## 8. 技术故事（求职可讲点）

1. 多主体 JWT 鉴权与权限边界（游客 / 学生 / 站长）
2. 赛事状态机简化与前后端流转一致性
3. PostgreSQL 单实例双 schema 的边界设计
4. 定时任务 + 站内信幂等去重
5. Redis 逻辑过期缓存（防缓存击穿）
6. Milvus + LangChain 的 RAG 向量检索（父子块 + 混合检索 + rerank）
7. Agent 接入（LangGraph 会话 / tool use）
8. 轻量服务器下的部署与资源调优
9. 浏览量计数与异步落库（Redis INCR + 批量回写，可选升级）

## 9. 里程碑

| 阶段 | 内容 | 验收 | 状态 |
|---|---|---|---|
| **M1 查看功能** | PG 迁移 + 赛事表重建 + 一次性数据采集 + 公开接口 + 前端浏览页（热度排序可后补） | 游客可完整浏览列表/详情/时间线，搜索筛选正常，详情页官网/报名跳转可用 | ✅ |
| M2 站长后台 | 单人录入/编辑/发布/改回草稿，截止交定时任务，状态机简化 | 站长可维护赛事，状态流转正确 | ✅ |
| M3 学生账号 | 注册/登录/JWT，与管理员登录态隔离 | 学生可注册登录，展示页仍免登录 | ✅ |
| M4 工具化 | 收藏、站内信提醒 | 登录后可收藏、收到截止提醒 | ✅ |
| M5 Agent | 接入 FastAPI 框架，跑通会话 | 登录后可与 AI 助手对话 | ✅ |
| M6 上线 | Docker 部署、域名、Nginx | 公网可访问，全流程可用 | ✅ 2026-12-10 |

**优先级原则：查看赛事功能先跑通并完善，工具化与 agent 依次叠加。**
