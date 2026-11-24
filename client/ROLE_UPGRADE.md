# 双角色审核流程 — 前端改造说明

## 改动概览

后端新增了双角色：编辑员（role=0）负责录入编辑，审核员（role=1）负责审核发布。前端需要根据登录返回的 role 控制按钮显隐。

## 需改动的文件（4 个）

### 1. `src/store/admin.js`

新增 role 状态管理：

```js
// state 新增
role: localStorage.getItem('role') ? Number(localStorage.getItem('role')) : null,

// actions 新增
setRole(role) {
  this.role = role
  localStorage.setItem('role', role)
},

// logout 中新增清除
this.role = null
localStorage.removeItem('role')

// getters 新增
isEditor: (state) => state.role === 0,
isReviewer: (state) => state.role === 1,
```

### 2. `src/views/admin/AdminLogin.vue`

登录成功回调中，从响应 data 读取 role 并存入 store：

```js
// 登录成功后
adminStore.setToken(res.data.token)
adminStore.setRealName(res.data.realName)
adminStore.setRole(res.data.role)  // 新增这一行
```

### 3. `src/views/admin/CompetitionList.vue`

**顶部"新建赛事"按钮**加 `v-if`：
```html
<el-button v-if="adminStore.isEditor" type="primary" ...>新建赛事</el-button>
```

**操作列按钮按角色拆分**：
```html
<!-- 编辑员：仅编辑 -->
<template v-if="adminStore.isEditor">
  <el-button type="primary" link size="small" @click="onEdit(row)">编辑</el-button>
</template>

<!-- 审核员：发布/截止/重新发布 + 删除 -->
<template v-if="adminStore.isReviewer">
  <el-button v-if="row.status === 0" type="success" link size="small" @click="onChangeStatus(row, 1)">发布</el-button>
  <el-button v-else-if="row.status === 1" type="warning" link size="small" @click="onChangeStatus(row, 2)">截止</el-button>
  <el-button v-else type="success" link size="small" @click="onChangeStatus(row, 1)">重新发布</el-button>
  <el-popconfirm ... @confirm="onDelete(row)">
    <template #reference>
      <el-button type="danger" link size="small">删除</el-button>
    </template>
  </el-popconfirm>
</template>
```

移动端卡片视图（`v-else` 分支）中，`admin-card-actions` 区域做同样的角色拆分。

别忘了在 `<script setup>` 中引入 `useAdminStore`：
```js
import { useAdminStore } from '@/store/admin'
const adminStore = useAdminStore()
```

### 4. `src/views/admin/AdminLayout.vue`

退出时确保清除 role（检查 `logout()` 方法已经清除 role）。

## 测试账号

| 角色 | 用户名 | 密码 | role |
|------|--------|------|------|
| 编辑员 | editor | admin123 | 0 |
| 审核员 | admin | admin123 | 1 |

## 后端 API 变更

登录接口现在多返回一个 `role` 字段：
```json
{ "code": 1, "data": { "token": "...", "realName": "...", "role": 0 } }
```

权限不足时返回：
```json
{ "code": 0, "msg": "无权限，仅编辑员可执行此操作" }
```
