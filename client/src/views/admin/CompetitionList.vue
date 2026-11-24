<template>
  <div class="competition-list">
    <div class="toolbar">
      <el-button type="primary" :icon="Plus" @click="router.push('/admin/competitions/new')">
        新建赛事
      </el-button>
      <div class="toolbar-filters">
        <el-select v-model="status" placeholder="状态" clearable class="filter-select" @change="onSearch">
          <el-option v-for="opt in statusOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
        <el-select v-model="level" placeholder="级别" clearable class="filter-select" @change="onSearch">
          <el-option v-for="(label, value) in levelMap" :key="value" :label="label" :value="Number(value)" />
        </el-select>
        <el-input
          v-model="keyword"
          placeholder="搜索赛事名称"
          clearable
          class="filter-input"
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-button :icon="Search" @click="onSearch">搜索</el-button>
      </div>
    </div>
    <el-table v-if="!isMobile" v-loading="loading" :data="list" border stripe class="data-table">
      <el-table-column label="赛事名称" min-width="200">
        <template #default="{ row }">
          <el-button type="primary" link @click="onViewDetail(row)">{{ row.title }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="级别" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="levelColors[row.level]" size="small" effect="light">
            {{ levelMap[row.level] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="类别" width="100" align="center">
        <template #default="{ row }">
          {{ categoryMap[row.category] }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusColors[row.status]" size="small">
            {{ statusMap[row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="deadline" label="截止时间" width="110" align="center" />
      <el-table-column label="操作" width="220" align="center" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 0"
            type="primary"
            link
            size="small"
            @click="onEdit(row)"
          >
            编辑
          </el-button>
          <el-button
            v-if="row.status === 0"
            type="success"
            link
            size="small"
            @click="onChangeStatus(row, 1)"
          >
            发布
          </el-button>
          <el-button
            v-if="row.status === 1 || row.status === 2"
            type="warning"
            link
            size="small"
            @click="onChangeStatus(row, 0)"
          >
            改回草稿
          </el-button>
          <el-popconfirm
            title="确定删除该赛事吗？删除后不可恢复。"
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
        <el-empty description="暂无赛事，点击左上角新建" :image-size="80" />
      </template>
    </el-table>
    <div v-else v-loading="loading" class="card-list">
      <template v-if="list.length">
        <div v-for="row in list" :key="row.id" class="admin-card">
          <div class="admin-card-header">
            <span class="admin-card-title text-ellipsis" :title="row.title">{{ row.title }}</span>
            <el-tag :type="statusColors[row.status]" size="small">
              {{ statusMap[row.status] }}
            </el-tag>
          </div>
          <div class="admin-card-meta">
            <el-tag :type="levelColors[row.level]" size="small" effect="light">
              {{ levelMap[row.level] }}
            </el-tag>
            <span class="meta-text">{{ categoryMap[row.category] }}</span>
            <span class="meta-text">截止 {{ row.deadline }}</span>
          </div>
          <div class="admin-card-actions">
            <el-button
              v-if="row.status === 0"
              type="primary"
              link
              size="small"
              @click="onEdit(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="row.status === 0"
              type="success"
              link
              size="small"
              @click="onChangeStatus(row, 1)"
            >
              发布
            </el-button>
            <el-button
              v-if="row.status === 1 || row.status === 2"
              type="warning"
              link
              size="small"
              @click="onChangeStatus(row, 0)"
            >
              改回草稿
            </el-button>
            <el-popconfirm
              title="确定删除该赛事吗？"
              confirm-button-text="删除"
              cancel-button-text="取消"
              confirm-button-type="danger"
              @confirm="onDelete(row)"
            >
              <template #reference>
                <el-button type="danger" link size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </div>
      </template>
      <el-empty v-else-if="!loading" description="暂无赛事，点击上方新建" :image-size="80" />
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
    <el-dialog v-model="detailVisible" title="赛事详情" width="640px" top="5vh">
      <template v-if="detailRow">
        <el-descriptions :column="2" border label-width="90px">
          <el-descriptions-item label="赛事名称" :span="2">{{ detailRow.title }}</el-descriptions-item>
          <el-descriptions-item label="主办单位" :span="2">{{ detailRow.organizer }}</el-descriptions-item>
          <el-descriptions-item label="主办类型">{{ organizerTypeMap[detailRow.organizerType] || '-' }}</el-descriptions-item>
          <el-descriptions-item label="赛事级别">
            <el-tag :type="levelColors[detailRow.level]" size="small">{{ levelMap[detailRow.level] }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="赛事类别">{{ categoryMap[detailRow.category] }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusColors[detailRow.status]" size="small">{{ statusMap[detailRow.status] }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="报名开始">{{ detailRow.signupStart || '-' }}</el-descriptions-item>
          <el-descriptions-item label="报名截止">{{ detailRow.deadline || '-' }}</el-descriptions-item>
          <el-descriptions-item label="比赛开始">{{ detailRow.contestStart || '-' }}</el-descriptions-item>
          <el-descriptions-item label="比赛结束">{{ detailRow.contestEnd || '-' }}</el-descriptions-item>
          <el-descriptions-item label="学科领域" :span="2">
            <template v-if="detailRow.subjects?.length">
              <el-tag v-for="s in detailRow.subjects" :key="s" size="small" class="detail-tag">{{ s }}</el-tag>
            </template>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="标签" :span="2">
            <template v-if="detailRow.tags?.length">
              <el-tag v-for="t in detailRow.tags" :key="t" size="small" type="info" class="detail-tag">{{ t }}</el-tag>
            </template>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="面向对象">{{ detailRow.audience || '-' }}</el-descriptions-item>
          <el-descriptions-item label="组队要求">{{ detailRow.teamSize || '-' }}</el-descriptions-item>
          <el-descriptions-item label="年级限制">{{ detailRow.gradeLimit || '-' }}</el-descriptions-item>
          <el-descriptions-item label="专业限制">{{ detailRow.majorLimit || '-' }}</el-descriptions-item>
          <el-descriptions-item label="报名费">{{ detailRow.fee || '-' }}</el-descriptions-item>
          <el-descriptions-item label="报名方式">{{ detailRow.signupMethod || '-' }}</el-descriptions-item>
          <el-descriptions-item label="赛事官网" :span="2">
            <a v-if="detailRow.officialUrl" :href="detailRow.officialUrl" target="_blank" rel="noopener noreferrer" class="detail-link">{{ detailRow.officialUrl }}</a>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="报名入口" :span="2">
            <a v-if="detailRow.signupUrl || detailRow.officialUrl" :href="detailRow.signupUrl || detailRow.officialUrl" target="_blank" rel="noopener noreferrer" class="detail-link">{{ detailRow.signupUrl || detailRow.officialUrl }}</a>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="数据来源" :span="2">
            <a v-if="detailRow.sourceUrl" :href="detailRow.sourceUrl" target="_blank" rel="noopener noreferrer" class="detail-link">{{ detailRow.sourceUrl }}</a>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="赛事介绍" :span="2">
            <div class="detail-text">{{ detailRow.description || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="参赛要求" :span="2">
            <div class="detail-text">{{ detailRow.requirements || '-' }}</div>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  getAdminCompetitions,
  deleteCompetition,
  updateCompetitionStatus
} from '@/api/competition'
import { levelMap, levelColors, categoryMap, statusMap, statusColors, organizerTypeMap } from '@/utils/contest'

const router = useRouter()

const keyword = ref('')
const status = ref('')
const level = ref('')
const page = ref(1)
const pageSize = 12
const total = ref(0)
const list = ref([])
const loading = ref(false)

const statusOptions = Object.entries(statusMap).map(([value, label]) => ({
  value: Number(value),
  label
}))

const detailVisible = ref(false)
const detailRow = ref(null)

const isMobile = ref(false)
let mediaQuery = null

function onMediaChange(e) {
  isMobile.value = e.matches
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, pageSize }
    if (keyword.value) params.keyword = keyword.value
    if (status.value !== '' && status.value !== null) params.status = status.value
    if (level.value !== '' && level.value !== null) params.level = level.value
    const res = await getAdminCompetitions(params)
    list.value = res.data.rows || []
    total.value = res.data.total || 0
  } catch {
    // 错误提示已由拦截器统一处理
  } finally {
    loading.value = false
  }
}

function onSearch() {
  page.value = 1
  fetchList()
}

function onPageChange(p) {
  page.value = p
  fetchList()
}

function onViewDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

function onEdit(row) {
  router.push(`/admin/competitions/${row.id}/edit`)
}

async function onChangeStatus(row, targetStatus) {
  try {
    await updateCompetitionStatus(row.id, targetStatus)
    ElMessage.success(targetStatus === 1 ? '已发布' : '已改回草稿，用户侧不再展示')
    fetchList()
  } catch {
    // 错误提示已由拦截器统一处理
  }
}

async function onDelete(row) {
  try {
    await deleteCompetition(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    fetchList()
  } catch {
    // 错误提示已由拦截器统一处理
  }
}

onMounted(() => {
  mediaQuery = window.matchMedia('(max-width: 767px)')
  isMobile.value = mediaQuery.matches
  mediaQuery.addEventListener('change', onMediaChange)
  fetchList()
})

onBeforeUnmount(() => {
  mediaQuery?.removeEventListener('change', onMediaChange)
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.toolbar-filters {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.filter-select {
  width: 110px;
}

.filter-input {
  width: 200px;
}

.data-table {
  width: 100%;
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
  font-size: 15px;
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

.admin-card-actions {
  display: flex;
  gap: 4px;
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
}

.detail-tag {
  margin-right: 6px;
  margin-bottom: 4px;
}

.detail-link {
  color: var(--el-color-primary);
  word-break: break-all;
}

@media (max-width: 575px) {
  .filter-input {
    width: 100%;
  }

  .filter-select {
    flex: 1;
    width: auto;
  }
}
</style>
