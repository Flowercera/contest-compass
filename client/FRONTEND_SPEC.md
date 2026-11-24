# 比赛查询系统 — 前端需求规格

## 1. 项目初始化

```bash
npm create vite@latest competition-portal-client -- --template vue
cd competition-portal-client
npm install vue-router@4 pinia axios element-plus @element-plus/icons-vue
```

Vite 代理配置（`vite.config.js`）：

```js
server: {
  proxy: {
    '/api': 'http://localhost:8080',
    '/uploads': 'http://localhost:8080'
  }
}
```

## 2. 技术栈

| 项 | 选型 |
|---|------|
| 框架 | Vue 3 (Composition API `<script setup>`) |
| 构建 | Vite |
| UI 库 | Element Plus |
| 路由 | Vue Router 4 |
| 状态管理 | Pinia |
| HTTP | Axios |
| 样式 | CSS Grid + Element Plus 响应式工具 |

## 3. 后端 API 文档

Base URL: `/api`

### 3.1 公开 API（无需 token）

**分页查询赛事列表**（仅返回已发布 + 已截止）

```
GET /api/public/competitions?page=1&pageSize=12&keyword=&level=&category=&sortByDeadline=asc|desc
```

响应：
```json
{ "code": 1, "msg": "success", "data": { "total": 50, "rows": [Competition, ...] } }
```

**赛事详情**

```
GET /api/public/competitions/{id}
```

**时间线数据**

```
GET /api/public/competitions/timeline
```
返回所有已发布+已截止赛事，按 deadline ASC 排序。

### 3.2 管理 API（需 JWT token）

**登录**
```
POST /api/admin/login
Body: { "username": "admin", "password": "admin123" }
Response: { "code": 1, "data": { "token": "xxx", "realName": "系统管理员" } }
```

**文件上传**
```
POST /api/admin/upload
Content-Type: multipart/form-data
Body: file=@xxx.pdf
Response: { "code": 1, "data": { "url": "/uploads/abc.pdf", "name": "原始文件名.pdf" } }
```

**赛事管理列表**（含草稿）
```
GET /api/admin/competitions?page=1&pageSize=12&keyword=&level=&category=&status=&sortByDeadline=
```
status: 0=草稿 1=已发布 2=已截止

**赛事详情**（编辑回显）
```
GET /api/admin/competitions/{id}
```

**新建赛事**（默认草稿）
```
POST /api/admin/competitions
Body: CompetitionSaveDTO
```

**编辑赛事**
```
PUT /api/admin/competitions/{id}
Body: CompetitionSaveDTO
```

**删除赛事**
```
DELETE /api/admin/competitions/{id}
```

**变更状态**
```
PUT /api/admin/competitions/{id}/status
Body: { "status": 1 }
```

### 3.3 Competition 实体字段

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 赛事ID |
| title | String | 赛事名称 |
| organizer | String | 主办单位 |
| level | Integer | 1=院级 2=校级 3=省级 4=国家级 |
| category | Integer | 1=学科竞赛 2=创新创业 3=文体活动 |
| status | Integer | 0=草稿 1=已发布 2=已截止 |
| requirements | String | 参赛要求 |
| description | String | 赛事介绍 |
| signupMethod | String | 报名方式 |
| deadline | String | 截止日期 (yyyy-MM-dd) |
| attachmentUrl | String | 附件链接 |
| attachmentName | String | 附件原始文件名 |
| publishTime | String | 发布时间 |

### 3.4 Axios 封装

```js
// api/request.js
import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({ baseURL: '/api', timeout: 10000 })

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  res => {
    if (res.data.code === 0) { ElMessage.error(res.data.msg); return Promise.reject(res.data.msg) }
    return res.data
  },
  err => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/admin/login'
    }
    ElMessage.error(err.response?.data?.msg || '请求失败')
    return Promise.reject(err)
  }
)

export default request
```

## 4. 路由设计

```js
// router/index.js
const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/public/HomePage.vue'),
    meta: { title: '赛事门户' }
  },
  {
    path: '/detail/:id',
    name: 'Detail',
    component: () => import('@/views/public/CompetitionDetail.vue'),
    meta: { title: '赛事详情' }
  },
  {
    path: '/timeline',
    name: 'Timeline',
    component: () => import('@/views/public/TimelinePage.vue'),
    meta: { title: '时间线' }
  },
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('@/views/admin/AdminLogin.vue'),
    meta: { title: '管理登录' }
  },
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      { path: '', redirect: '/admin/competitions' },
      {
        path: 'competitions',
        name: 'CompetitionList',
        component: () => import('@/views/admin/CompetitionList.vue'),
        meta: { title: '赛事管理' }
      },
      {
        path: 'competitions/new',
        name: 'CompetitionNew',
        component: () => import('@/views/admin/CompetitionForm.vue'),
        meta: { title: '新建赛事' }
      },
      {
        path: 'competitions/:id/edit',
        name: 'CompetitionEdit',
        component: () => import('@/views/admin/CompetitionForm.vue'),
        meta: { title: '编辑赛事' }
      }
    ]
  }
]
```

**路由守卫**：`router.beforeEach` 中检查 `meta.requiresAuth`，若为 true 且 localStorage 中无 token，重定向到 `/admin/login`。

## 5. 页面功能详述

### 5.1 首页 HomePage.vue（公开端）

**布局**：顶部导航（AppHeader）+ 筛选区 + 卡片网格 + 底部分页

**AppHeader 组件**：
- 左侧 Logo/标题"学科竞赛门户"
- 右侧导航链接：首页、时间线
- 移动端（<768px）变为汉堡菜单

**筛选区**（FilterBar + SearchBar）：
- SearchBar：`<el-input>` 带搜索图标，输入防抖 300ms 后触发查询
- FilterBar：两组 `<el-tag>` 可切换标签
  - 级别：全部 / 院级 / 校级 / 省级 / 国家级
  - 类别：全部 / 学科竞赛 / 创新创业 / 文体活动
- 排序切换：最新发布 / 截止时间升序 / 截止时间降序
- 筛选参数同步到 URL query string（`?level=2&category=1&sortByDeadline=asc`）

**卡片网格**（CompetitionCardList + CompetitionCard × N）：
- CSS Grid: `grid-template-columns: repeat(auto-fill, minmax(280px, 1fr))`
- CompetitionCard 内容：
  - 赛事名称（标题，单行省略）
  - 主办单位
  - 级别标签（元素 `<el-tag>`，不同颜色）和类别标签
  - 截止日期（7天内红色高亮，已截止灰色）
  - 简介摘要（2行省略）
  - hover 时轻微上浮阴影效果
- 点击卡片跳转 `/detail/:id`
- 空状态：`<el-empty description="暂无赛事信息">`

**分页**：`<el-pagination>` 底部居中

### 5.2 赛事详情 CompetitionDetail.vue

- 面包屑导航：首页 > 赛事详情
- 赛事标题（大标题）
- 信息栏：级别标签 + 类别标签 + 状态标签 + 截止日期
- 分段展示：赛事介绍 / 参赛要求 / 报名方式
- 附件下载（如有）：`<el-link>` 可点击下载
- 底部返回按钮

### 5.3 时间线 TimelinePage.vue

- 垂直时间线布局：CSS `::before` 伪元素画竖线 + 左侧圆点
- 月份分组：同一月赛事归组，显示月份标题分隔
- TimelineItem：左侧日期 | 右侧赛事卡片（可点击跳详情）
- 7天内截止的用红色/橙色高亮，已截止的用灰色
- 空状态：`<el-empty>`

### 5.4 管理登录 AdminLogin.vue

- 居中卡片式表单（`<el-card>` + `<el-form>`）
- 用户名输入框 + 密码输入框 + 登录按钮
- 登录成功：存储 token 到 localStorage + Pinia，跳转 `/admin/competitions`
- 登录失败：显示错误提示

### 5.5 后台布局 AdminLayout.vue

- 左侧深色侧边栏（`<el-menu>` vertical dark）：菜单项"赛事管理"
- 右侧内容区：
  - 顶部栏（AdminHeader）：当前管理员名 + 退出按钮
  - 中间 `<router-view>` 渲染子页面
- 移动端：侧边栏隐藏，汉堡图标弹出 `<el-drawer>`

### 5.6 赛事管理列表 CompetitionList.vue

- 顶部操作栏：新建按钮 + 状态筛选 + 级别筛选 + 搜索框
- 桌面端：`<el-table>` 展示
  - 列：赛事名称、级别、类别、状态、截止时间、操作
  - 状态列用 `<el-tag>` 颜色区分：草稿(灰色) / 已发布(绿色) / 已截止(橙色)
  - 操作列按钮：
    - 草稿：编辑、发布、删除
    - 已发布：编辑、截止、删除
    - 已截止：编辑、重新发布、删除
    - 删除点确认弹窗 `<el-popconfirm>`
- 移动端（<768px）：卡片列表替代表格，每张卡片显示关键信息 + 操作按钮
- 分页组件

### 5.7 赛事表单 CompetitionForm.vue

- 根据路由参数 `:id` 区分新建/编辑模式
- 编辑模式：`onMounted` 时调用 `GET /api/admin/competitions/{id}` 回显数据
- 表单字段（`<el-form>` + 校验规则）：
  - 赛事名称（`<el-input>`，必填）
  - 主办单位（`<el-input>`，必填）
  - 赛事级别（`<el-select>`，必选）：院级/校级/省级/国家级
  - 赛事类别（`<el-select>`，必选）：学科竞赛/创新创业/文体活动
  - 赛事介绍（`<el-input type="textarea">`，选填）
  - 参赛要求（`<el-input type="textarea">`，选填）
  - 报名方式（`<el-input>`，选填）
  - 截止时间（`<el-date-picker type="date">`，必填）
  - 附件上传（AttachmentUploader 组件）
- AttachmentUploader 组件：
  - `<el-upload>` 拖拽上传区域
  - 限制：`accept=".pdf,.jpg,.jpeg,.png,.doc,.docx"`，`limit-size` 10MB
  - 上传后显示文件名，可删除替换
- 底部操作：
  - **保存草稿**：提交 status=0，跳回列表
  - **保存并发布**：提交 status=1，跳回列表
  - **取消**：返回列表

## 6. Pinia Store

```js
// store/admin.js
import { defineStore } from 'pinia'

export const useAdminStore = defineStore('admin', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    realName: localStorage.getItem('realName') || ''
  }),
  actions: {
    setToken(token) {
      this.token = token
      localStorage.setItem('token', token)
    },
    setRealName(name) {
      this.realName = name
      localStorage.setItem('realName', name)
    },
    logout() {
      this.token = ''
      this.realName = ''
      localStorage.removeItem('token')
      localStorage.removeItem('realName')
    }
  },
  getters: {
    isLoggedIn: (state) => !!state.token
  }
})
```

## 7. 枚举映射工具

```js
// utils/contest.js
export const levelMap = { 1: '院级', 2: '校级', 3: '省级', 4: '国家级' }
export const levelColors = { 1: '', 2: 'success', 3: 'warning', 4: 'danger' }
export const categoryMap = { 1: '学科竞赛', 2: '创新创业', 3: '文体活动' }
export const statusMap = { 0: '草稿', 1: '已发布', 2: '已截止' }
export const statusColors = { 0: 'info', 1: 'success', 2: 'warning' }

export function isUrgent(deadline) {
  if (!deadline) return false
  const diff = new Date(deadline).getTime() - Date.now()
  return diff > 0 && diff < 7 * 24 * 60 * 60 * 1000
}

export function isExpired(deadline) {
  if (!deadline) return false
  return new Date(deadline).getTime() < Date.now()
}
```

## 8. 响应式断点

| 断点 | 宽度 | 卡片列数 | 管理表格 |
|------|------|---------|---------|
| xs | <576px | 1列 | 卡片列表 |
| sm | >=576px | 2列 | 卡片列表 |
| md | >=768px | 3列 | el-table |
| lg | >=992px | 4列 | el-table |

## 9. 目录结构

```
src/
├── main.js
├── App.vue
├── router/index.js
├── api/
│   ├── request.js              # Axios 封装
│   ├── competition.js          # 赛事 API
│   └── auth.js                 # 登录 API
├── store/admin.js              # Pinia
├── utils/contest.js            # 枚举映射
├── assets/styles/
│   ├── variables.css           # CSS 变量
│   └── global.css              # 全局样式 + 响应式
├── views/
│   ├── public/
│   │   ├── HomePage.vue
│   │   ├── CompetitionDetail.vue
│   │   └── TimelinePage.vue
│   └── admin/
│       ├── AdminLogin.vue
│       ├── AdminLayout.vue
│       ├── CompetitionList.vue
│       └── CompetitionForm.vue
└── components/
    ├── common/
    │   ├── AppHeader.vue
    │   └── AppFooter.vue
    ├── public/
    │   ├── CompetitionCard.vue
    │   ├── CompetitionCardList.vue
    │   ├── FilterBar.vue
    │   ├── SearchBar.vue
    │   └── TimelineItem.vue
    └── admin/
        ├── AdminSidebar.vue
        ├── AdminHeader.vue
        └── AttachmentUploader.vue
```

## 10. 给 Codex 的启动提示

> "Read FRONTEND_SPEC.md first. Then scaffold a Vue 3 + Vite project with Element Plus, implement all pages and components described in the spec. The backend API is already running at localhost:8080. Follow the spec exactly — do not add features beyond what is described here."
