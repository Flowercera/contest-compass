# 管理端报错日志 设计

- 日期：2026-12-11
- 状态：已确认，待实现
- 范围：server 与 agent-service 的未捕获异常采集 + 管理端查看

## 1. 目标

1. server（Spring Boot）和 agent-service（FastAPI）的**未捕获异常**写入数据库，不再只停留在容器 stdout。
2. 管理端新增「报错日志」页面，支持筛选、查看详情与堆栈、标记已读。
3. 侧边栏显示未读角标，每分钟轮询，管理员进入后台即可发现新报错。
4. 同一异常按指纹聚合，避免重复报错刷屏；默认保留 30 天。

## 2. 非目标

- 不采集业务异常（`BusinessException`、参数校验失败等 4xx）。
- 不采集 WARN 级降级日志（Redis 降级、rerank 降级、LLM 重试等）。
- 不做前端 JS 错误上报。
- 不做邮件/IM/站内信推送。
- 不做日志全文检索或日志导出。
- 不引入 ELK、Sentry、Loki 等外部系统。

## 3. 方案选择

采用 **A. 数据库表**：在 `portal.error_log` 落库，两端异常处理器按指纹 upsert，管理端通过现有 admin API 查询。

否决项：

- **B. 采集容器日志**：需挂载 `docker.sock` 或共享卷，存在安全风险；日志是非结构化文本，解析脆弱，无法可靠聚合与筛选。
- **C. 外部错误追踪**（GlitchTip/Sentry/Loki）：2C2G 服务器内存不足，运维成本远超需求。

## 4. 数据模型

### 4.1 表 `portal.error_log`

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT 自增主键 | |
| fingerprint | VARCHAR(64) NOT NULL UNIQUE | 聚合指纹 |
| service | VARCHAR(20) NOT NULL | `server` / `agent` |
| exception_type | VARCHAR(200) NOT NULL | 异常类名 |
| message | VARCHAR(1000) NOT NULL | 异常摘要，截断至 1000 字符 |
| stack_trace | TEXT | 堆栈，截断至 8000 字符 |
| request_method | VARCHAR(10) | 如 GET/POST |
| request_path | VARCHAR(500) | 出错的接口路径 |
| status_code | SMALLINT | 500 等 |
| occurrence_count | INTEGER NOT NULL DEFAULT 1 | 发生次数 |
| is_read | BOOLEAN NOT NULL DEFAULT FALSE | 未读标记 |
| first_seen | TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP | 首次发生 |
| last_seen | TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP | 最后发生 |

索引：

- `fingerprint` 唯一约束（聚合键）。
- `last_seen DESC`，列表默认排序。
- `is_read = FALSE` 部分索引，供未读数查询。

### 4.2 指纹与聚合

指纹 = `sha256("${service}|${exceptionType}|${requestMethod} ${requestPath}|${message 首行}")` 的十六进制串；`message 首行`取首个换行前的文本、去除首尾空白后最多 200 字符。两端各自按同一规则计算；`service` 进入指纹，跨服务不会碰撞。

写入使用 upsert：

```sql
INSERT INTO portal.error_log (fingerprint, service, exception_type, message, stack_trace,
                              request_method, request_path, status_code)
VALUES (#{fingerprint}, #{service}, #{exceptionType}, #{message}, #{stackTrace},
        #{requestMethod}, #{requestPath}, #{statusCode})
ON CONFLICT (fingerprint) DO UPDATE
SET occurrence_count = portal.error_log.occurrence_count + 1,
    last_seen        = CURRENT_TIMESTAMP,
    is_read          = FALSE,
    stack_trace      = EXCLUDED.stack_trace;
```

**重复报错会重新置为未读**：同一个 bug 再次发生时角标重新亮起，符合“第一时间发现仍在发生的问题”的预期。

### 4.3 迁移

- 新增 `server/src/main/resources/sql/migrate_add_error_log.sql`，幂等，供已初始化库手工执行。
- `init.sql` 追加同一张表的建表语句，供空库初始化。

## 5. 采集端

### 5.1 server

- [GlobalExceptionHandler.java](server/src/main/java/com/itheima/exception/GlobalExceptionHandler.java) 的 `@ExceptionHandler(Exception.class)` 分支调用 `ErrorLogService.record(...)`，记录后仍返回「服务器内部错误」。
- `BusinessException` 与参数校验分支**不记录**。
- [StudentToolServiceImpl.java](server/src/main/java/com/itheima/service/impl/StudentToolServiceImpl.java) 的 `scanDeadlineReminders` 用 try/catch 包裹，异常时记录 `error_log` 后重新抛出，保留调度器原有行为。
- `record` 内部 try/catch：写库失败只打日志，绝不因记录失败再抛异常，避免异常处理器递归失败。
- 截断：`message` 1000 字符、`stack_trace` 8000 字符。

### 5.2 agent-service

- [service.py](agent-service/app/modules/chat/service.py) 的 `except TimeoutError` 与 `except Exception` 分支记录；`except ApplicationError` 属于业务校验，不记录。
- [main.py](agent-service/app/main.py) 的通用 `Exception` 处理器记录非流式接口的未捕获异常；`RequestValidationError` 不记录。
- 通过现有 `PortalSessionFactory` 写入 `portal.error_log`；写入用 `await` 包裹 try/except 并设 3 秒超时，失败只打日志，不影响错误事件返回。
- 指纹算法与 server 保持一致（同为 sha256 + 相同字段拼接）。

已知约定变更：agent 原先对门户库只读，本次新增对 `portal.error_log` 的写入，需要在代码中注释说明用途；生产 `PORTAL_DB_USER=postgres` 具备权限。

### 5.3 敏感信息

报错日志仅在管理端可见，生产由 nginx 对 `/api/admin/` 做 IP 白名单。数据库异常堆栈可能包含 SQL 与参数，属于已接受的取舍，不做额外脱敏。

## 6. 后端 API

全部位于 `/api/admin/error-logs`，由现有 `TokenFilter` 校验管理端 Bearer JWT，生产复用 `/admin` 的 IP 白名单。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/admin/error-logs` | 分页列表，按 `last_seen` 倒序；参数 `page`、`pageSize`、`service`、`keyword`（匹配 message/exception_type/request_path）、`unreadOnly`、`startTime`、`endTime`；**不返回 stack_trace** |
| GET | `/api/admin/error-logs/unread-count` | 返回未读行数 |
| GET | `/api/admin/error-logs/{id}` | 详情，含 stack_trace |
| PUT | `/api/admin/error-logs/{id}/read` | 单条标记已读 |
| PUT | `/api/admin/error-logs/read-all` | 全部标记已读 |

响应沿用统一 `Result<PageResult<...>>`；VO 字段：`id、service、exceptionType、message、stackTrace（仅详情）、requestMethod、requestPath、statusCode、occurrenceCount、isRead、firstSeen、lastSeen`。

新增组件：

- `pojo/ErrorLog`
- `mapper/ErrorLogMapper` + XML（upsert、分页查询、未读数、标记已读、按时间清理）
- `service/ErrorLogService` 及实现（`record`、`pageQuery`、`getDetail`、`unreadCount`、`markRead`、`markAllRead`、定时清理）
- `controller/ErrorLogController`

## 7. 保留策略

- 每日 03:30 执行清理：`DELETE FROM portal.error_log WHERE last_seen < CURRENT_TIMESTAMP - make_interval(days => ?)`。
- 保留天数由 `error-log.retention-days` 配置，默认 30。

## 8. 前端

- 路由：`/admin/errors` → `client/src/views/admin/ErrorLogList.vue`，meta 标题「报错日志」。
- 侧边栏 `AdminSidebar.vue` 新增菜单项，带未读角标。
- 未读数轮询放在 [AdminLayout.vue](client/src/views/admin/AdminLayout.vue)（单实例），每 60 秒请求一次，通过 prop 传给两处 Sidebar；`document.hidden` 时跳过轮询。
- `ErrorLogList.vue`：
  - 筛选：服务下拉（全部/server/agent）、关键词、时间范围、只看未读开关。
  - 表格列：服务、异常类、接口、摘要（省略号）、次数、最后发生、未读状态、查看。移动端沿用现有卡片布局模式。
  - 分页；页面挂载后每 30 秒静默刷新，保留筛选条件，不关闭已打开的详情抽屉。
  - 详情使用 `el-drawer`，完整堆栈用 `<pre>` 展示并可复制；打开即调用单条已读接口。
  - 工具栏提供「全部标为已读」。
- 新增 `client/src/api/adminErrorLog.js`，基于现有 [request.js](client/src/api/request.js)（自动附带 token，401 跳登录）。

## 9. 验证

1. 直接向 `portal.error_log` 插入测试数据，验证列表、筛选、分页、角标、详情、已读与全部已读。
2. 停止 agent 容器或断开 Milvus，发起一次对话，验证 agent 异常真实入库、角标点亮、重复触发时次数累加且重新未读。
3. server 侧在本地临时抛异常验证采集，确认后移除临时代码。
4. `cd client && npm run build` 通过；`cd server && mvn compile` 通过。

## 10. 上线

1. 生产数据库手工执行 `migrate_add_error_log.sql`。
2. 本地 `bash deploy/publish.sh all` 重建前端、server 镜像与 agent 镜像并上传。
3. `bash deploy/deploy.sh restart-app` 使新镜像生效。
4. 无新增必填环境变量；`error-log.retention-days` 有默认值 30，可按需调整。

## 11. 风险与后续

- 门户库不可用时无法记录报错，此时容器 stdout 仍保留原始日志。
- agent 新增对门户库的写入，需在代码注释中说明，避免被误认为只读约定被破坏。
- 报错日志表无 IP、用户等上下文字段；如后续需要定位具体用户，可再补 `user_id` 列。
- 后续可选：接入 IM 推送、前端错误上报、按指纹静默/忽略开关。
