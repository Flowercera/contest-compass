<template>
  <div class="changelog-list">
    <div class="toolbar">
      <div class="toolbar-filters">
        <el-select
          v-model="statusFilter"
          placeholder="状态"
          clearable
          class="filter-select"
          @change="onSearch"
        >
          <el-option label="已发布" :value="1" />
          <el-option label="草稿" :value="0" />
        </el-select>
        <el-input
          v-model="keyword"
          placeholder="搜索标题"
          clearable
          class="filter-input"
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-button :icon="Search" @click="onSearch">搜索</el-button>
      </div>
      <el-button type="primary" :icon="Plus" @click="router.push('/admin/changelogs/new')">
        新建更新日志
      </el-button>
    </div>

    <el-table v-loading="loading" :data="list" border stripe class="data-table">
      <el-table-column prop="id" label="ID" width="80" align="center" />
      <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <el-table-column label="发布日期" width="130" align="center">
        <template #default="{ row }">{{ row.releaseDate || '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">
            {{ row.status === 1 ? '已发布' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="250" align="center" fixed="right">
        <template #default="{ row }">
          <el-button
            type="primary"
            link
            size="small"
            @click="router.push(`/admin/changelogs/${row.id}/edit`)"
          >
            编辑
          </el-button>
          <el-button
            :type="row.status === 1 ? 'warning' : 'success'"
            link
            size="small"
            @click="onToggleStatus(row)"
          >
            {{ row.status === 1 ? '改回草稿' : '发布' }}
          </el-button>
          <el-popconfirm
            title="确定删除该更新日志吗？删除后不可恢复。"
            confirm-button-text="删除"
            cancel-button-text="取消"
            confirm-button-type="danger"
            width="240"
            @confirm="onDelete(row)"
          >
            <template #reference>
              <el-button type="danger" link size="small">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无更新日志" :image-size="80" />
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
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getAdminChangelogs, updateChangelogStatus, deleteChangelog } from '@/api/changelog'

const router = useRouter()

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
    const res = await getAdminChangelogs(buildParams())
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
  const action = next === 1 ? '发布' : '改回草稿'
  const tip =
    next === 1 ? '发布后将对用户可见，确定发布吗？' : '改回草稿后用户端将不再展示，确定吗？'
  try {
    await ElMessageBox.confirm(tip, action, {
      type: 'warning',
      confirmButtonText: action,
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await updateChangelogStatus(row.id, next)
    ElMessage.success(next === 1 ? '已发布' : '已改回草稿')
    fetchList()
  } catch {
    // 错误提示已由拦截器统一处理
  }
}

async function onDelete(row) {
  try {
    await deleteChangelog(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && page.value > 1) page.value -= 1
    fetchList()
  } catch {
    // 错误提示已由拦截器统一处理
  }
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
