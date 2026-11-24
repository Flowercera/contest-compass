<template>
  <div class="timeline-item">
    <div class="dot" :class="statusClass"></div>
    <div class="date" :class="statusClass">
      <span class="day">{{ day }}</span>
      <span class="weekday">{{ deadlineLabel }}</span>
    </div>
    <div class="content" @click="goDetail">
      <div class="content-header">
        <h4 class="title text-ellipsis" :title="competition.title">{{ competition.title }}</h4>
        <el-tag
          :type="levelColors[competition.level]"
          size="small"
          effect="light"
          class="level-tag"
        >
          {{ levelMap[competition.level] }}
        </el-tag>
      </div>
      <p class="organizer text-ellipsis">{{ competition.organizer }}</p>
      <p class="deadline" :class="statusClass">{{ deadlineText }}</p>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { levelMap, levelColors, isUrgent, isExpired } from '@/utils/contest'

const props = defineProps({
  competition: {
    type: Object,
    required: true
  }
})

const router = useRouter()

const day = computed(() => {
  const d = props.competition.deadline
  return d ? d.slice(8, 10) : '--'
})

const statusClass = computed(() => {
  const d = props.competition.deadline
  if (isExpired(d)) return 'is-expired'
  if (isUrgent(d)) return 'is-urgent'
  return 'is-normal'
})

const deadlineLabel = computed(() => {
  const d = props.competition.deadline
  if (isExpired(d)) return '已截止'
  if (isUrgent(d)) return '即将截止'
  return '截止日'
})

const deadlineText = computed(() => {
  const d = props.competition.deadline
  if (!d) return '截止日期未定'
  if (isExpired(d)) return `已于 ${d} 截止`
  return `报名截止：${d}`
})

function goDetail() {
  router.push(`/detail/${props.competition.id}`)
}
</script>

<style scoped>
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
  border: 3px solid;
  background: #fff;
  z-index: 1;
}

.dot.is-normal {
  border-color: var(--color-primary);
}

.dot.is-urgent {
  border-color: #ea580c;
}

.dot.is-expired {
  border-color: var(--color-expired);
}

.date {
  flex-shrink: 0;
  width: 64px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.day {
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
}

.weekday {
  font-size: 12px;
}

.date.is-normal {
  color: var(--color-primary);
}

.date.is-urgent {
  color: #ea580c;
}

.date.is-expired {
  color: var(--color-expired);
}

.content {
  flex: 1;
  min-width: 0;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 12px 16px;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.content:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-card-hover);
}

.content-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.title {
  margin: 0;
  font-size: 15px;
  flex: 1;
  min-width: 0;
}

.level-tag {
  flex-shrink: 0;
}

.organizer {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--color-text-regular);
}

.deadline {
  margin: 6px 0 0;
  font-size: 13px;
}

.deadline.is-normal {
  color: var(--color-text-regular);
}

.deadline.is-urgent {
  color: #ea580c;
  font-weight: 600;
}

.deadline.is-expired {
  color: var(--color-expired);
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
