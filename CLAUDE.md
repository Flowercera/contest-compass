# 比赛查询系统（competition-portal）

高校学科竞赛查询门户，现转型为个人作品集项目：免登录浏览赛事 + 学生登录后的工具化功能（收藏/提醒）+ AI 助手，内容由站长单人维护。目标架构与范围见 `SCOPE.md`。

详细架构、接口、缓存策略、已知问题见 `DEVELOPMENT.md`；需求背景见 `PROJECT_SPEC.md`。

**进行中的任务**：按 `SCOPE.md` 执行重构。**M1（查看功能）、M2（站长后台）、M3（学生账号）、M4（工具化）已完成**。M3/M4：学生 BCrypt 注册登录、独立 JWT 与学生登录态；收藏、站内信截止提醒（每日 08:00，提前 3 天，`dedup_key` 幂等）；`/my` 页面按 Tab 汇总两块功能。参赛进度功能已按需求砍掉，未保留。下一阶段 **M5 Agent**，开始前先读 `AGENT_MIGRATION.md`。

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
```

默认账号：`admin/admin123`（站长）；演示学生 `student/student123`（`seed.sql` 写入，BCrypt）。

## 关键约定

- 统一响应 `{ code, msg, data }`：**code=1 成功，code=0 失败**。
- 赛事状态：**0 草稿 / 1 已发布 / 2 已截止**（M1 已落地，公开接口只返回 1/2）。
- 接口前缀 `/api/admin/**` 需要管理端 Bearer JWT（登录除外），`/api/student/**` 需要学生 Bearer JWT（注册/登录除外），`/api/public/**` 公开。两套 token claim 不同（`adminId` vs `userId + tokenType=student`），且使用**不同签名密钥**（管理端 `jwt.secret`、学生端 `jwt.student-secret`），不可互相冒用。agent-service 仅持有学生密钥、自行验签，不具备伪造管理端凭证的能力。
- 学生登录态存 localStorage `studentAuth`，请求走 `api/studentRequest.js`；管理端登录态存 `token`，两者严格隔离。
- 角色：**目标为站长单人维护**，取消编辑员/审核员双角色（现状仍是 0/1 双角色，改造前以代码为准）。
- **登录边界**：赛事展示页面（`/`、`/detail/:id`、`/timeline`）完全免登录；工具化功能（收藏/进度/站内信）与 agent（`/assistant`）需要学生登录。不要加全局路由守卫或全局登录拦截。
- 修改状态机需同步：`state-machine.mmd`、`CompetitionServiceImpl`、前端 `src/utils/contest.js` 和 `CompetitionList.vue`。
- 赛事知识库：`competition.knowledge_file` 由站长在后台填写，只存 `agent-service/docs/knowledge` 下的 `.md` 文件名；agent 的 RAG 入库按该字段遍历已发布赛事，为空表示暂无详细资料。
- 外链（`official_url` / `signup_url`）只允许 `http/https`，前端 `target="_blank"` 必须带 `rel="noopener noreferrer"`。
- `application-local.yml` 含真实密钥，已被 gitignore，**不要提交也不要复制内容到其他文件**。
- 管理员密码仍是 MD5，属已知技术债，不要在不被要求时顺带重构；`student` 表已用 BCrypt（`spring-security-crypto`，未引入完整 Spring Security）。
- 已初始化的数据库需要手工执行对应迁移脚本（`migrate_m3_m4_student.sql`、`migrate_add_knowledge_file.sql` 等），`init.sql` 只在空卷首次执行。
