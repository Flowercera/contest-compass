<template>
  <div class="changelog-page">
    <AppHeader />
    <main class="page-container">
      <div class="page-header">
        <h1 class="page-title">更新日志</h1>
        <p class="page-subtitle">记录本站的功能更新</p>
      </div>

      <div v-loading="loading" class="timeline-wrapper">
        <template v-if="groups.length">
          <div
            v-for="group in groups"
            :key="group.month"
            class="month-group"
            :class="{ 'is-current': group.month === currentMonth }"
          >
            <div class="month-header">
              <span class="month-label">{{ formatMonth(group.month) }}</span>
              <span class="month-count">{{ group.items.length }} 条</span>
            </div>
            <div class="month-items">
              <div
                v-for="release in group.items"
                :key="release.id"
                class="timeline-item"
                :class="{ 'is-current': isCurrentMonth(release.releaseDate) }"
              >
                <div class="dot"></div>
                <div class="date">
                  <span class="day">{{ dayOf(release.releaseDate) }}</span>
                  <span class="weekday">{{ weekdayOf(release.releaseDate) }}</span>
                </div>
                <div class="content">
                  <h2 class="release-title">{{ release.title }}</h2>
                  <ul class="release-items">
                    <li v-for="(line, index) in splitContent(release.content)" :key="index">
                      {{ line }}
                    </li>
                  </ul>
                </div>
              </div>
            </div>
          </div>
        </template>
        <el-empty v-else-if="!loading" description="暂无更新" />
      </div>
    </main>
    <AppFooter />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import AppHeader from '@/components/common/AppHeader.vue'
import AppFooter from '@/components/common/AppFooter.vue'
import { getPublicChangelogs } from '@/api/changelog'

const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const currentMonth = (() => {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
})()

const changelog = ref([])
const loading = ref(false)

function isCurrentMonth(date) {
  return !!date && date.slice(0, 7) === currentMonth
}

const groups = computed(() => {
  const map = new Map()
  for (const item of changelog.value) {
    const key = item.releaseDate ? item.releaseDate.slice(0, 7) : '待定'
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

function dayOf(date) {
  return date ? date.slice(8, 10) : '--'
}

function weekdayOf(date) {
  if (!date) return ''
  const [y, m, d] = date.split('-').map(Number)
  return WEEKDAYS[new Date(Date.UTC(y, m - 1, d)).getUTCDay()]
}

function splitContent(content) {
  return (content || '')
    .split('\n')
    .map((line) => line.trim())
    .filter(Boolean)
}

async function fetchChangelog() {
  loading.value = true
  try {
    const res = await getPublicChangelogs()
    changelog.value = res.data || []
  } catch {
    changelog.value = []
  } finally {
    loading.value = false
  }
}

onMounted(fetchChangelog)
</script>

<style scoped>
.changelog-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.page-container {
  flex: 1;
  width: 100%;
  max-width: 760px;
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
  min-height: 320px;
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
  border-bottom: 2px solid var(--color-border);
}

.month-group.is-current .month-header {
  border-bottom-color: var(--color-primary);
}

.month-label {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-secondary);
}

.month-group.is-current .month-label {
  color: var(--color-primary);
}

.month-count {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.timeline-item {
  position: relative;
  display: flex;
  gap: 16px;
  padding: 0 0 24px 28px;
}

.timeline-item::before {
  content: '';
  position: absolute;
  left: 7px;
  top: 20px;
  bottom: 0;
  width: 2px;
  background: var(--color-border);
}

.timeline-item:last-child::before {
  display: none;
}

.dot {
  position: absolute;
  left: 0;
  top: 6px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 3px solid var(--color-text-secondary);
  background: #fff;
  z-index: 1;
}

.timeline-item.is-current .dot {
  border-color: var(--color-primary);
}

.date {
  flex-shrink: 0;
  width: 64px;
  display: flex;
  flex-direction: column;
  align-items: center;
  color: var(--color-text-secondary);
}

.timeline-item.is-current .date {
  color: var(--color-primary);
}

.day {
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
}

.weekday {
  font-size: 12px;
}

.content {
  flex: 1;
  min-width: 0;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 14px 18px;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.content:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-card-hover);
}

.release-title {
  margin: 0 0 10px;
  font-size: 16px;
  color: var(--color-text-main);
}

.release-items {
  margin: 0;
  padding-left: 18px;
  color: var(--color-text-regular);
  line-height: 1.9;
}

@media (max-width: 575px) {
  .date {
    width: 48px;
  }

  .day {
    font-size: 18px;
  }
}
</style>
