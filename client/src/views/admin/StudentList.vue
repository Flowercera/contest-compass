<template>
  <div class="student-list">
    <div class="toolbar">
      <div class="toolbar-filters">
        <el-select
          v-model="statusFilter"
          placeholder="状态"
          clearable
          class="filter-select"
          @change="onSearch"
        >
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-input
          v-model="keyword"
          placeholder="搜索邮箱/昵称"
          clearable
          class="filter-input"
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-button :icon="Search" @click="onSearch">搜索</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="list" border stripe class="data-table">
      <el-table-column prop="id" label="ID" width="80" align="center" />
      <el-table-column prop="email" label="邮箱" min-width="200" show-overflow-tooltip />
      <el-table-column prop="nickname" label="昵称" width="120" show-overflow-tooltip />
      <el-table-column prop="major" label="专业" min-width="140" show-overflow-tooltip />
      <el-table-column prop="grade" label="年级" width="90" />
      <el-table-column prop="education" label="身份" width="90" />
      <el-table-column label="我的现状" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">{{ row.selfDescription || '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110" align="center">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status === 1"
            active-text="启用"
            inactive-text="禁用"
            inline-prompt
            @change="onToggleStatus(row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="170" align="center">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无用户" :image-size="80" />
      </template>
    </el-table>

    <div v-if="total > 0" class="pagination-wrapper">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="pageSize"
        :current-page="page"
        @current-change="onPageChange"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getStudents, updateStudentStatus } from '@/api/adminStudent'

const keyword = ref('')
const statusFilter = ref('')
const appliedFilters = ref({ keyword: '', status: '' })
const page = ref(1)
const pageSize = 10
const total = ref(0)
const list = ref([])
const loading = ref(false)

function buildParams() {
  const filters = appliedFilters.value
  const params = { page: page.value, pageSize }
  if (filters.keyword) params.keyword = filters.keyword
  if (filters.status === 0 || filters.status === 1) params.status = filters.status
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await getStudents(buildParams())
    list.value = res.data.rows || []
    total.value = res.data.total || 0
  } catch {
    // 错误提示已由拦截器统一处理
  } finally {
    loading.value = false
  }
}

function onSearch() {
  appliedFilters.value = { keyword: keyword.value, status: statusFilter.value }
  page.value = 1
  fetchList()
}

function onPageChange(p) {
  page.value = p
  fetchList()
}

async function onToggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  const action = next === 1 ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(`确定要${action}用户「${row.nickname}」吗？`, `${action}用户`, {
      type: 'warning',
      confirmButtonText: action,
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  const prev = row.status
  row.status = next
  try {
    await updateStudentStatus(row.id, next)
    ElMessage.success(`已${action}`)
  } catch {
    row.status = prev
  }
}

function formatTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-'
}

onMounted(onSearch)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.toolbar-filters {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
}

.filter-select {
  width: 110px;
}

.filter-input {
  width: 220px;
}

.data-table {
  width: 100%;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

@media (max-width: 575px) {
  .filter-select,
  .filter-input {
    width: 100%;
  }
}
</style>
