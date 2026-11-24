<template>
  <div class="timeline-page">
    <AppHeader />
    <main class="page-container">
      <div class="page-header">
        <h1 class="page-title">赛事时间线</h1>
        <p class="page-subtitle">按报名截止时间排列，不错过每一场比赛</p>
      </div>
      <div v-loading="loading" class="timeline-wrapper">
        <template v-if="groups.length">
          <div v-for="group in groups" :key="group.month" class="month-group">
            <div class="month-header">
              <span class="month-label">{{ formatMonth(group.month) }}</span>
              <span class="month-count">{{ group.items.length }} 场</span>
            </div>
            <div class="month-items">
              <TimelineItem
                v-for="item in group.items"
                :key="item.id"
                :competition="item"
              />
            </div>
          </div>
        </template>
        <el-empty v-else-if="!loading" description="暂无赛事信息" />
      </div>
    </main>
    <AppFooter />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import AppHeader from '@/components/common/AppHeader.vue'
import AppFooter from '@/components/common/AppFooter.vue'
import TimelineItem from '@/components/public/TimelineItem.vue'
import { getTimeline } from '@/api/competition'

const list = ref([])
const loading = ref(false)

const groups = computed(() => {
  const map = new Map()
  for (const item of list.value) {
    const key = item.deadline ? item.deadline.slice(0, 7) : '待定'
    if (!map.has(key)) map.set(key, [])
    map.get(key).push(item)
  }
  return [...map.entries()].map(([month, items]) => ({ month, items }))
})

function formatMonth(month) {
  if (month === '待定') return month
  const [year, m] = month.split('-')
  return `${year}年${Number(m)}月`
}

async function fetchTimeline() {
  loading.value = true
  try {
    const res = await getTimeline()
    list.value = res.data || []
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

onMounted(fetchTimeline)
</script>

<style scoped>
.timeline-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.page-container {
  flex: 1;
  width: 100%;
  max-width: 860px;
}

.page-header {
  text-align: center;
  margin-bottom: 32px;
}

.page-title {
  margin: 0;
  font-size: 26px;
}

.page-subtitle {
  margin: 8px 0 0;
  color: var(--color-text-secondary);
}

.timeline-wrapper {
  min-height: 300px;
}

.month-group {
  margin-bottom: 28px;
}

.month-header {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 16px;
  padding-bottom: 8px;
  border-bottom: 2px solid var(--color-primary);
}

.month-label {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-main);
}

.month-count {
  font-size: 13px;
  color: var(--color-text-secondary);
}
</style>
