<template>
  <div class="filter-bar">
    <div class="filter-row">
      <span class="filter-label">级别</span>
      <div class="filter-tags">
        <el-check-tag
          v-for="item in levelOptions"
          :key="item.label"
          :checked="level === item.value"
          :type="level === item.value ? 'primary' : 'info'"
          @change="onLevelChange(item.value)"
        >
          {{ item.label }}
        </el-check-tag>
      </div>
    </div>

    <div class="filter-row">
      <span class="filter-label">类别</span>
      <div class="filter-tags">
        <el-check-tag
          v-for="item in categoryOptions"
          :key="item.label"
          :checked="category === item.value"
          :type="category === item.value ? 'primary' : 'info'"
          @change="onCategoryChange(item.value)"
        >
          {{ item.label }}
        </el-check-tag>
      </div>
    </div>

    <div class="filter-row">
      <span class="filter-label">排序</span>
      <el-radio-group :model-value="sortBy" @change="onSortChange">
        <el-radio-button value="">最新发布</el-radio-button>
        <el-radio-button value="hot">最热</el-radio-button>
        <el-radio-button value="deadline_asc">截止时间升序</el-radio-button>
        <el-radio-button value="deadline_desc">截止时间降序</el-radio-button>
      </el-radio-group>
    </div>
  </div>
</template>

<script setup>
import { levelMap, categoryMap } from '@/utils/contest'

defineProps({
  level: {
    type: [Number, String],
    default: ''
  },
  category: {
    type: [Number, String],
    default: ''
  },
  sortBy: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['update:level', 'update:category', 'update:sortBy', 'change'])

const levelOptions = [
  { label: '全部', value: '' },
  ...Object.entries(levelMap).map(([value, label]) => ({ label, value: Number(value) }))
]

const categoryOptions = [
  { label: '全部', value: '' },
  ...Object.entries(categoryMap).map(([value, label]) => ({ label, value: Number(value) }))
]

function onLevelChange(value) {
  emit('update:level', value)
  emit('change')
}

function onCategoryChange(value) {
  emit('update:category', value)
  emit('change')
}

function onSortChange(value) {
  emit('update:sortBy', value)
  emit('change')
}
</script>

<style scoped>
.filter-bar {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.filter-label {
  flex-shrink: 0;
  width: 32px;
  color: var(--color-text-regular);
  font-weight: 600;
}

.filter-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

@media (max-width: 575px) {
  .filter-row :deep(.el-radio-button__inner) {
    padding: 8px 10px;
    font-size: 12px;
  }
}
</style>
