<template>
  <div class="error-log-list">
    <div class="toolbar">
      <div class="toolbar-filters">
        <el-select v-model="service" placeholder="服务" clearable class="filter-select" @change="onSearch">
          <el-option label="server" value="server" />
          <el-option label="agent" value="agent" />
        </el-select>
        <el-input
          v-model="keyword"
          placeholder="搜索摘要/异常类/接口"
          clearable
          class="filter-input"
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          value-format="YYYY-MM-DD HH:mm:ss"
          class="filter-date"
          @change="onSearch"
        />
        <el-switch v-model="unreadOnly" active-text="只看未读" @change="onSearch" />
        <el-button :icon="Search" @click="onSearch">搜索</el-button>
      </div>
      <el-button @click="onMarkAllRead">全部标为已读</el-button>
    </div>

    <el-table v-if="!isMobile" v-loading="loading" :data="list" border stripe class="data-table">
      <el-table-column label="服务" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.service === 'agent' ? 'warning' : 'primary'" size="small">
            {{ row.service }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="exceptionType" label="异常类" min-width="150" show-overflow-tooltip />
      <el-table-column label="接口" min-width="190" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="mono">{{ row.requestMethod || '-' }} {{ row.requestPath || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="摘要" min-width="220" show-overflow-tooltip />
      <el-table-column prop="occurrenceCount" label="次数" width="70" align="center" />
      <el-table-column label="最后发生" width="170" align="center">
        <template #default="{ row }">{{ formatTime(row.lastSeen) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.isRead ? 'info' : 'danger'" size="small">
            {{ row.isRead ? '已读' : '未读' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="80" align="center" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="openDetail(row)">查看</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无报错，一切正常" :image-size="80" />
      </template>
    </el-table>

    <div v-else v-loading="loading" class="card-list">
      <template v-if="list.length">
        <div v-for="row in list" :key="row.id" class="admin-card">
          <div class="admin-card-header">
            <span class="admin-card-title text-ellipsis" :title="row.message">{{ row.message }}</span>
            <el-tag :type="row.isRead ? 'info' : 'danger'" size="small">
              {{ row.isRead ? '已读' : '未读' }}
            </el-tag>
          </div>
          <div class="admin-card-meta">
            <el-tag :type="row.service === 'agent' ? 'warning' : 'primary'" size="small">
              {{ row.service }}
            </el-tag>
            <span class="meta-text">{{ row.exceptionType }}</span>
            <span class="meta-text">×{{ row.occurrenceCount }}</span>
          </div>
          <div class="meta-text path-line">{{ row.requestMethod || '-' }} {{ row.requestPath || '-' }}</div>
          <div class="admin-card-actions">
            <span class="meta-text">{{ formatTime(row.lastSeen) }}</span>
            <el-button type="primary" link size="small" @click="openDetail(row)">查看</el-button>
          </div>
        </div>
      </template>
      <el-empty v-else-if="!loading" description="暂无报错，一切正常" :image-size="80" />
    </div>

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

    <el-drawer v-model="detailVisible" title="报错详情" :size="isMobile ? '100%' : '640px'">
      <div v-if="detail" class="detail-body">
        <el-descriptions :column="1" border label-width="90px">
          <el-descriptions-item label="服务">{{ detail.service }}</el-descriptions-item>
          <el-descriptions-item label="异常类">{{ detail.exceptionType }}</el-descriptions-item>
          <el-descriptions-item label="接口">
            {{ detail.requestMethod || '-' }} {{ detail.requestPath || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="状态码">{{ detail.statusCode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="发生次数">{{ detail.occurrenceCount }}</el-descriptions-item>
          <el-descriptions-item label="首次发生">{{ formatTime(detail.firstSeen) }}</el-descriptions-item>
          <el-descriptions-item label="最后发生">{{ formatTime(detail.lastSeen) }}</el-descriptions-item>
          <el-descriptions-item label="摘要">
            <div class="detail-text">{{ detail.message }}</div>
          </el-descriptions-item>
        </el-descriptions>
        <div class="stack-header">
          <span>堆栈</span>
          <el-button type="primary" link size="small" @click="copyStack">复制</el-button>
        </div>
        <pre class="stack-pre">{{ detail.stackTrace || '无' }}</pre>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, inject } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import {
  getErrorLogs,
  getErrorLogDetail,
  markErrorLogRead,
  markAllErrorLogsRead
} from '@/api/adminErrorLog'

const AUTO_REFRESH_INTERVAL = 30000

const refreshUnread = inject('refreshErrorLogUnread', () => {})

const service = ref('')
const keyword = ref('')
const timeRange = ref(null)
const unreadOnly = ref(false)
// 已应用的筛选快照：仅 onSearch 时更新，静默刷新/分页一律沿用，避免半成品关键词生效
const appliedFilters = ref({ service: '', keyword: '', timeRange: [], unreadOnly: false })
const page = ref(1)
const pageSize = 12
const total = ref(0)
const list = ref([])
const loading = ref(false)

const detailVisible = ref(false)
const detail = ref(null)

const isMobile = ref(false)
let mediaQuery = null
let refreshTimer = null

function buildParams() {
  const filters = appliedFilters.value
  const params = { page: page.value, pageSize }
  if (filters.service) params.service = filters.service
  if (filters.keyword) params.keyword = filters.keyword
  if (filters.unreadOnly) params.unreadOnly = true
  if (filters.timeRange?.length === 2) {
    params.startTime = filters.timeRange[0]
    params.endTime = filters.timeRange[1]
  }
  return params
}

async function fetchList(silent = false) {
  if (!silent) loading.value = true
  try {
    const res = await getErrorLogs(buildParams(), silent ? { silent: true } : {})
    list.value = res.data.rows || []
    total.value = res.data.total || 0
  } catch {
    // 错误提示已由拦截器统一处理（静默刷新除外）
  } finally {
    if (!silent) loading.value = false
  }
}

function onSearch() {
  appliedFilters.value = {
    service: service.value,
    keyword: keyword.value,
    timeRange: timeRange.value ? [...timeRange.value] : [],
    unreadOnly: unreadOnly.value
  }
  page.value = 1
  fetchList()
}

function onPageChange(p) {
  page.value = p
  fetchList()
}

function formatTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-'
}

async function openDetail(row) {
  try {
    const res = await getErrorLogDetail(row.id)
    detail.value = res.data
    detailVisible.value = true
    if (!row.isRead) {
      await markErrorLogRead(row.id)
      row.isRead = true
      refreshUnread()
      fetchList(true)
    }
  } catch {
    // 错误提示已由拦截器统一处理
  }
}

async function onMarkAllRead() {
  try {
    await markAllErrorLogsRead()
    ElMessage.success('已全部标为已读')
    refreshUnread()
    page.value = 1
    fetchList()
  } catch {
    // 错误提示已由拦截器统一处理
  }
}

async function copyStack() {
  if (!detail.value?.stackTrace) return
  try {
    await navigator.clipboard.writeText(detail.value.stackTrace)
    ElMessage.success('已复制')
  } catch {
    ElMessage.error('复制失败')
  }
}

function onMediaChange(event) {
  isMobile.value = event.matches
}

onMounted(() => {
  mediaQuery = window.matchMedia('(max-width: 767px)')
  isMobile.value = mediaQuery.matches
  mediaQuery.addEventListener('change', onMediaChange)
  onSearch()
  refreshTimer = setInterval(() => {
    if (!document.hidden) fetchList(true)
  }, AUTO_REFRESH_INTERVAL)
})

onBeforeUnmount(() => {
  mediaQuery?.removeEventListener('change', onMediaChange)
  clearInterval(refreshTimer)
})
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

.filter-date {
  width: 360px;
}

.data-table {
  width: 100%;
}

.mono {
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
}

.card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 200px;
}

.admin-card {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 14px;
}

.admin-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.admin-card-title {
  font-weight: 600;
  font-size: 14px;
  min-width: 0;
}

.admin-card-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  flex-wrap: wrap;
}

.meta-text {
  color: var(--color-text-regular);
  font-size: 13px;
}

.path-line {
  margin-top: 6px;
  word-break: break-all;
}

.admin-card-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
  border-top: 1px dashed var(--color-border);
  padding-top: 8px;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

.detail-text {
  white-space: pre-wrap;
  line-height: 1.6;
  word-break: break-all;
}

.stack-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 16px 0 8px;
  font-weight: 600;
}

.stack-pre {
  margin: 0;
  padding: 12px;
  background: #1e1e1e;
  color: #d4d4d4;
  border-radius: 6px;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 60vh;
  overflow: auto;
}

@media (max-width: 575px) {
  .filter-select,
  .filter-input,
  .filter-date {
    width: 100%;
  }
}
</style>
