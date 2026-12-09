<template>
  <div class="competition-card" @click="goDetail">
    <div class="card-header">
      <h3 class="title text-ellipsis" :title="competition.title">{{ competition.title }}</h3>
      <div class="tags">
        <el-tag :type="levelColors[competition.level]" size="small" effect="light">
          {{ levelMap[competition.level] }}
        </el-tag>
        <el-tag size="small" effect="plain" type="info">
          {{ categoryMap[competition.category] }}
        </el-tag>
        <el-tag v-if="competition.status === 2" size="small" effect="plain" type="info">
          已截止
        </el-tag>
      </div>
    </div>

    <p class="organizer text-ellipsis">
      <el-icon><OfficeBuilding /></el-icon>
      {{ competition.organizer }}
    </p>

    <div v-if="competition.subjects?.length" class="subjects">
      <span v-for="subject in competition.subjects.slice(0, 3)" :key="subject" class="subject">
        {{ subject }}
      </span>
    </div>

    <p class="summary text-ellipsis-2">{{ competition.description || '暂无赛事介绍' }}</p>

    <div class="card-footer">
      <span class="deadline" :class="deadlineClass">
        <el-icon><Clock /></el-icon>
        {{ deadlineText }}
      </span>
      <span class="views">
        <el-icon><View /></el-icon>
        {{ competition.viewCount ?? 0 }}
      </span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, OfficeBuilding, View } from '@element-plus/icons-vue'
import { levelMap, levelColors, categoryMap, isUrgent, isExpired } from '@/utils/contest'

const props = defineProps({
  competition: {
    type: Object,
    required: true
  }
})

const router = useRouter()

const deadlineText = computed(() => {
  const d = props.competition.deadline
  if (!d) return '截止日期未定'
  if (isExpired(d)) return `已截止 · ${d}`
  return `截止 ${d}`
})

const deadlineClass = computed(() => {
  const d = props.competition.deadline
  if (isExpired(d)) return 'expired'
  if (isUrgent(d)) return 'urgent'
  return ''
})

function goDetail() {
  router.push(`/detail/${props.competition.id}`)
}
</script>

<style scoped>
.competition-card {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 16px;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.competition-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-card-hover);
}

.card-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-main);
}

.tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.organizer {
  margin: 0;
  color: var(--color-text-regular);
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.subjects {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.subject {
  font-size: 12px;
  color: var(--color-primary);
  background: rgba(37, 99, 235, 0.08);
  border-radius: 4px;
  padding: 1px 8px;
}

.summary {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
  min-height: 42px;
  flex: 1;
}

.card-footer {
  border-top: 1px dashed var(--color-border);
  padding-top: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.views {
  font-size: 13px;
  color: var(--color-text-secondary);
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.deadline {
  font-size: 13px;
  color: var(--color-text-regular);
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.deadline.urgent {
  color: var(--color-urgent);
  font-weight: 600;
}

.deadline.expired {
  color: var(--color-expired);
}
</style>
