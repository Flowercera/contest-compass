# 五态审核流程 — 前端改造说明

## 背景

后端新增两个赛事状态，审核流程扩展为五态：

| 状态码 | 名称 | 学生端 | 说明 |
|--------|------|--------|------|
| 3 | 维护中 | 可见 | 审核员设已发布/已截止赛事为维护中 |
| 4 | 待修改 | 不可见 | 审核员打回草稿，附原因 |

## 状态流转规则

- 草稿(0)：编辑员新建 → 审核员可发布/打回
- 已发布(1)：审核员可截止/转维护，编辑员不可编辑
- 已截止(2)：审核员可转维护，编辑员不可编辑
- 维护中(3)：编辑员编辑后 → 自动变草稿(0)；学生端可见但标注维护中
- 待修改(4)：编辑员编辑后 → 自动变草稿(0)；学生不可见

## 后端 API 变更

- 竞赛实体新增 `reviewComment` 字段（打回原因）
- 公开查询 `status IN (1, 2, 3)`
- 编辑员只能修改状态为 0/3/4 的赛事
- `PUT /{id}/status` 支持新状态值 0-4
- 登录返回 `role` 字段

---

## 需改动的文件

### 1. `src/utils/contest.js`

```js
export const statusMap = { 0: '草稿', 1: '已发布', 2: '已截止', 3: '维护中', 4: '待修改' }
export const statusColors = { 0: 'info', 1: 'success', 2: 'warning', 3: '', 4: 'danger' }
```

### 2. `src/views/admin/CompetitionList.vue` — 大幅改动

**编辑员视图（`adminStore.isEditor`）：**
- 顶部"新建赛事"按钮：显示
- 状态筛选默认全部，但编辑员视角只显示草稿/维护中/待修改的赛事（后端 PUT 接口会拒绝修改 1/2 状态）
- 操作列按钮：仅显示"编辑"

**审核员视图（`adminStore.isReviewer`）：**
- 顶部"新建赛事"按钮：不显示
- 状态筛选：全部状态可见
- 操作列按钮按状态：
  - 草稿(0)：发布、打回、删除
  - 已发布(1)：截止、转维护、删除
  - 已截止(2)：转维护、删除
  - 维护中(3)：删除（等编辑员处理）
  - 待修改(4)：删除（等编辑员处理）
- "打回"按钮：点击弹出 `<el-dialog>` 或 `<el-popover>`，内含 `<el-input type="textarea">` 输入原因（可选），确认后调用 `updateCompetitionStatus(id, 4)`，body 需带上 `{ status: 4 }`。打回原因如果后端接口支持，需要额外传 `reviewComment` 字段。

**注意**：`updateCompetitionStatus` 接口目前只传 `{ status }`，需要扩展为 `{ status, reviewComment }`。如果后端暂时没支持 reviewComment 传参，可以先只传 status，原因先跳过。

**移动端卡片视图**做同样的按钮拆分。

在 `<script setup>` 中引入 store：
```js
import { useAdminStore } from '@/store/admin'
const adminStore = useAdminStore()
```

### 3. `src/views/admin/CompetitionForm.vue`

- 编辑员只显示"保存草稿"按钮，去掉"保存并发布"
- `onSave` 方法简化为只调 create/update，不调 updateCompetitionStatus
- 编辑模式下，如果 `form.status === 4`（待修改），表单顶部显示红色提示条：
  ```html
  <el-alert v-if="isEdit && form.status === 4 && form.reviewComment"
    title="审核意见" :description="form.reviewComment" type="error" show-icon closable />
  ```
- `form` reactive 中新增 `reviewComment: ''`，`fetchDetail` 回显时读 `data.reviewComment`
- 维护中(3)和待修改(4)赛事保存后状态自动变回草稿（后端处理，前端无需额外操作）

### 4. `src/views/public/CompetitionDetail.vue`

- 如果 `competition.status === 3`，在内容区顶部显示：
  ```html
  <el-alert title="该赛事信息维护中，内容可能变更" type="warning" show-icon :closable="false" />
  ```

### 5. `src/views/public/HomePage.vue`

- CompetitionCard 组件中，维护中(3)赛事卡片上显示"维护中"标签（type="" 默认灰色）

### 6. `src/store/admin.js`

如果还没改，按 ROLE_UPGRADE.md 改好 role 存储和 getters。

---

## 测试验证

1. editor 登录 → 只看到草稿/维护中/待修改 → 编辑维护中赛事 → 保存后状态自动变草稿
2. admin 登录 → 草稿可发布/打回 → 已发布可截止/转维护
3. admin 点打回 → 输原因 → 赛事变待修改 → editor 看到红色提示条
4. 学生端看到维护中赛事带黄色提示
