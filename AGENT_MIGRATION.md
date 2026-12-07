# Agent 聊天功能前端迁移 — 交接文档

> 交接时间：2026-11-18
> 交接背景：项目需要把 `D:\devel\hm-insurance\frontend` 中的 AI 顾问（agent）聊天功能迁移到本项目前端。上一轮会话已完成方案调研与决策，**前端实现尚未开始**。本文档自包含，新会话无需依赖之前的对话。

## 0. 一句话任务

把 hm-insurance 的 agent 聊天页（React）**用 Vue 3 + Element Plus 在本项目内重写**，先完成前端 UI 与交互，后端暂不接入。

## 1. 已定决策（不要再重新讨论）

1. **采用 Vue 重写，不做 iframe、不做独立 React 子应用。** 理由：React/Vue 不兼容，UI 无论如何要重写；iframe 有鉴权、路由、移动端高度等隐性成本；双 SPA 维护成本高。
2. 本次**只做前端迁移**。Spring Boot 转发层、Python agent 后端对接、真实学生登录都留到后续阶段。
3. 后端用 Python（FastAPI）实现，用户身份使用学生 JWT（`Authorization: Bearer`），由 agent-service 验签。
4. 接口契约沿用源项目的 `/api/v1/...` 设计，便于将来直接对接 Python 服务。
5. 联调阶段采用**假登录**：仿照 hm-insurance 的 `AuthModal.tsx`，预填测试账号、点击即登录、不发请求、session 存 localStorage。真实登录后续再讨论。
6. **登录是 agent 功能的专属门槛，赛事展示全程免登录。** 只有访问 `/assistant` 或点击"AI 助手"入口时才要求登录；`/`、`/detail/:id`、`/timeline` 以及 `/api/public/**` 一律保持公开，**禁止添加全局路由守卫或全局登录拦截器**。

## 2. 两边技术栈差异

| 项 | 源项目（hm-insurance） | 目标项目（competition-portal） |
|---|---|---|
| 框架 | React 18 | Vue 3.5（Composition API） |
| 语言 | TypeScript | JavaScript（`.vue` 内 JS） |
| UI 库 | Ant Design 5 + `@ant-design/icons` | Element Plus 2.9 + `@element-plus/icons-vue` |
| 构建 | Vite 6 | Vite 5 |
| 状态 | useState / props | Pinia |
| 请求 | 原生 fetch | axios（已有 `src/api/request.js`） |
| 样式 | 全局 `styles.css`（1700+ 行，含 antd 覆盖） | 全局 css + 组件 scoped style |

**结论：组件、hooks、antd 用法、相关样式全部不能复制，只能参考结构与交互。**

## 3. 源文件清单与职责

根目录：`D:\devel\hm-insurance\frontend\src\`

| 文件 | 行数 | 职责 | 迁移策略 |
|---|---|---|---|
| `AdvisorPage.tsx` | 1192 | 聊天页全部逻辑与 UI：会话列表、消息流、输入框、中断审批、产品/保单卡片、引用来源弹窗 | 拆成 Vue 组件重写 |
| `MarkdownMessage.tsx` | 304 | 自研简易 Markdown 渲染（无第三方库），支持引用角标点击 | 重写；建议改用 `markdown-it` + `DOMPurify` 保证安全 |
| `api.ts` | 247 | 接口封装 + SSE 流解析 | **SSE 解析可直接移植**，接口封装改写 |
| `additionalInfo.ts` | 146 | 解析后端 `additional_info` 事件为卡片数据 | 逻辑可移植（去 TS 类型） |
| `types.ts` | 111 | 全部接口类型定义 | 作为接口契约参考，Vue 项目不需要类型文件 |
| `categoryLabels.ts` | 24 | 保险类别中文映射 | 替换为赛事类别映射 |
| `styles.css` | 1704 | 全站样式，含大量 antd 覆盖与聊天面板样式 | 只借鉴布局思路，样式重写 |

后端：`D:\devel\hm-insurance\agent-service`（FastAPI + LangGraph + Milvus + Postgres，默认端口 8001）。**本次不修改、不启动也可以**。

## 4. 接口契约

所有接口前缀 `/api/v1`，身份用学生 JWT（`Authorization: Bearer`），响应 JSON；聊天为 SSE。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/chat-threads` | 会话列表 |
| POST | `/chat-threads` | 新建会话，body `{ title }` |
| GET | `/chat-threads/{id}/messages` | 历史消息 + 未决中断 `{ thread_id, messages, interrupt }` |
| PATCH | `/chat-threads/{id}` | 重命名，body `{ title }` |
| DELETE | `/chat-threads/{id}` | 删除 |
| POST | `/chat` | 流式对话，body `{ thread_id, message?, decision? }` |

### SSE 事件格式

`POST /api/v1/chat` 返回 `text/event-stream`，按空行分帧：

```
event: message
data: "文本增量"

event: interrupt
data: {"plan": ..., "confirm_info": "...", "action": ["approve","reject"]}

event: additional_info
data: {...}
```

- `message`：注意 data 可能是 JSON 字符串也可能包含 `\n`，需按 `data:` 行拼接后尝试 `JSON.parse`，失败则当纯文本。
- `interrupt`：表示 agent 等待人工审批，前端需展示审批卡片，用户选择后以 `decision` 字段再次调用 `/chat`。
- `additional_info`：结构化附加数据，源项目里是 `{type: 'clause_sources'|'products'|'policies'}` 三类卡片。

## 5. 前端落地建议（组件树）

```
client/src/
├── api/
│   └── agent.js                 # 新：接口封装 + SSE 解析（移植 api.ts 核心）
├── store/
│   └── studentAuth.js           # 新：假登录状态（userId、displayName、login/logout）
├── views/
│   └── assistant/
│       ├── AssistantPage.vue    # 页面容器：路由入口、整体布局
│       ├── components/
│       │   ├── StudentLoginModal.vue  # 假登录弹窗（预填测试账号，点击即登录）
│       │   ├── ThreadSidebar.vue      # 会话列表（新建/重命名/删除）
│       │   ├── MessageList.vue        # 消息流 + 自动滚动
│       │   ├── MessageBubble.vue      # 单条消息（Markdown 渲染）
│       │   ├── ChatComposer.vue       # 输入框 + 发送/停止
│       │   ├── InterruptCard.vue      # 审批中断卡片（通过/驳回+原因）
│       │   ├── AdditionalInfoPanel.vue# 附加信息卡片容器（按 type 分发）
│       │   └── SourceDetailDrawer.vue # 引用来源详情抽屉
│       └── composables/
│           └── useChat.js       # 会话状态、发送、流式追加（替代 useState 逻辑）
└── router/index.js              # 新路由 /assistant
```

### 5.1 假登录约定（仅用于联调）

**前提：登录只在 agent 功能上生效，赛事浏览页面不得出现任何登录提示或跳转。**

仿照 `D:\devel\hm-insurance\frontend\src\AuthModal.tsx` 与 `auth.ts`：

- 固定 session：`{ user: { id: 1, username: 'student', displayName: '测试学生' } }`
- 弹窗预填用户名/密码（readOnly），点击"登录"直接写入 Pinia + localStorage，**不发请求**
- localStorage key 用 `studentAuth`，与管理员的 `token`/`role` **完全隔离**，互不覆盖
- 入口行为：公开页面不拦截；点击"AI 助手"或访问 `/assistant` 时，未登录则弹登录框
- 退出登录清空 `studentAuth`
- agent 请求的 `Authorization` 统一从 `studentAuth.token` 读取，**只在 `api/agent.js` 一处取值**，方便后续替换

后续替换点只有三处：登录弹窗的逻辑、Pinia store 的 session 来源、`agent.js` 的请求头来源。

### 实施步骤

0. **假登录**：`store/studentAuth.js` + `StudentLoginModal.vue` + `/assistant` 路由守卫。
1. **移植 SSE**：把 `api.ts` 的 `streamChat` / `handleSseEvent` / 解析函数改为 `client/src/api/agent.js`，去掉 TS 类型，保留分帧缓冲逻辑。
2. **用 useChat 承载状态**：会话列表、当前会话、消息数组、发送中、pendingInterrupt、错误——对应源文件第 48–63 行的 state。
3. **页面骨架**：左侧会话栏 + 右侧聊天区，响应式（窄屏侧栏改为抽屉，参考现有 `AdminLayout` 的移动端做法）。
4. **消息流渲染**：流式增量追加（参考 `appendAssistantChunk`），发送中停止按钮（参考源的 sending 状态）。
5. **中断审批**：`InterruptCard` + 驳回原因输入，选择后 `{ decision }` 继续对话。
6. **附加信息卡片**：先做通用容器，具体卡片类型待定（见第 7 节）。
7. **联调方式（二选一）**：
   - 直接连 Python 服务：`vite.config.js` 的 proxy 增加
     ```js
     '/api/v1': { target: 'http://127.0.0.1:8001', changeOrigin: true },
     ```
     必须放在 `/api` 规则之前（Vite 按配置顺序匹配最长/先命中前缀）。
   - 无后端时：在 `agent.js` 里临时 mock 流式响应，保证 UI 可独立开发。

## 6. 可直接复用的逻辑

| 源位置 | 内容 |
|---|---|
| `api.ts:147-184` | `streamChat`：fetch + `ReadableStream` 读取、按 `\r?\n\r?\n` 分帧 |
| `api.ts:186-213` | `handleSseEvent`：解析 event/data 行 |
| `api.ts:215-247` | JSON 解析容错工具 |
| `additionalInfo.ts` | `normalizeAdditionalInfo`：按数组/对象推断卡片类型 |
| `AdvisorPage.tsx:305-321` | 流式追加、附加信息挂载、移除空消息 |
| `AuthModal.tsx` + `auth.ts` | 假登录的完整参考实现（固定 session + localStorage 读写），改写为 Vue 弹窗 + Pinia |

## 7. 保险专属部分（必须替换或重新设计）

源页面深度绑定保险领域，**不要照搬**：

- `ProductInfoPanel` / `ProductInfoCard`：保险产品推荐卡片 → 赛事推荐卡片（赛事名、级别、截止日期、报名方式）
- `PolicyInfoPanel` / `PolicyInfoCard`：保单卡片 → 赛事报名/参赛记录（暂可先不做）
- `ClauseSourceDetail` + 高亮算法（`buildHighlightedBlocks`、`textSimilarity` 等约 150 行）：保险条款引用 → 赛事资料/学生手册引用
- `PlanInterruptCard` 里的投保计划审批 → 通用审批卡片可复用结构，字段需调整
- `categoryLabels.ts`：重疾/医疗/意外/寿险 → 学科竞赛/创新创业/文体活动
- `refreshPlanItemStatuses` / `getInsurancePlan` / `markPlanItemInsured`：依赖保险业务接口，本次先删除

## 8. 本次不做（后续阶段）

- 真实学生注册/登录、`student` 表（当前先用假登录占位）
- Spring Boot `/api/agent/**` 转发层与 token 校验
- Python agent-service 的领域改造（保险 → 赛事知识库）
- 部署与 Nginx 配置

## 9. 验收清单

- [ ] 游客可完整浏览 `/`、`/detail/:id`、`/timeline`，全程无登录提示、无跳转
- [ ] 未登录访问 `/assistant` 弹出假登录框，登录后进入；退出登录后再次被拦截
- [ ] 假登录与管理端登录态互不影响
- [ ] `/assistant` 路由可访问，移动端布局正常
- [ ] 会话可新建、切换、重命名、删除
- [ ] 消息发送后能流式逐字显示，可中途停止
- [ ] 刷新后能加载历史消息（若后端可用）
- [ ] interrupt 事件能显示审批卡片，通过/驳回后对话继续
- [ ] Markdown 渲染正常，恶意 HTML 不执行
- [ ] 无后端时 mock 模式可完整演示
- [ ] `npm run build` 通过

## 10. 给新会话的开场提示

直接说：

> 读 `AGENT_MIGRATION.md`，按第 5 节开始 agent 前端迁移，先完成 SSE 客户端和页面骨架。

新会话应遵守项目 `CLAUDE.md` 中的约定（响应格式、状态机、密钥文件等）。
