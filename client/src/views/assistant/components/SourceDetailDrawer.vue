<template>
  <el-drawer
    v-model="visible"
    title="引用详情"
    size="560px"
    class="source-detail-drawer"
  >
    <div v-if="source" class="source-detail">
      <div class="source-header">
        <el-icon :size="28" color="#2563eb"><Document /></el-icon>
        <div>
          <h3>{{ documentName }}</h3>
          <dl>
            <div v-if="source.clause_no">
              <dt>资料编号</dt>
              <dd>{{ source.clause_no }}</dd>
            </div>
            <div v-if="sectionParts.length">
              <dt>章节</dt>
              <dd class="section-path">
                <span v-for="(part, index) in sectionParts" :key="index">{{ part }}</span>
              </dd>
            </div>
            <div v-if="source.score !== null && source.score !== undefined">
              <dt>匹配度</dt>
              <dd>{{ source.score }}</dd>
            </div>
          </dl>
        </div>
      </div>
      <div v-if="source.content" class="source-content">
        <MarkdownMessage :content="source.content" />
      </div>
      <p v-else class="source-empty">该资料暂无正文内容</p>
    </div>
    <el-empty v-else description="暂无引用内容" />
  </el-drawer>
</template>

<script setup>
import { computed } from 'vue'
import { Document } from '@element-plus/icons-vue'
import MarkdownMessage from './MarkdownMessage.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  source: { type: Object, default: null }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const documentName = computed(() =>
  props.source?.clause_name || props.source?.document_name || props.source?.source_id || '赛事资料'
)

const sectionParts = computed(() => {
  const value = props.source?.section_path
  if (!value) return []
  if (Array.isArray(value)) return value.map(String).filter(Boolean)
  return String(value)
    .split(/\s*[>/／|]\s*|\s{2,}/)
    .map((item) => item.trim())
    .filter(Boolean)
})
</script>

<style scoped>
.source-header {
  display: flex;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--color-border);
}

.source-header h3 {
  margin: 0 0 8px;
  font-size: 16px;
  color: var(--color-text-main);
}

.source-header dl {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.source-header dl > div {
  display: flex;
  gap: 8px;
  font-size: 13px;
}

.source-header dt {
  color: var(--color-text-secondary);
  flex-shrink: 0;
}

.source-header dd {
  margin: 0;
  color: var(--color-text-regular);
}

.section-path {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.section-path span::after {
  content: '/';
  margin-left: 4px;
  color: var(--color-text-secondary);
}

.section-path span:last-child::after {
  content: '';
}

.source-content {
  padding-top: 14px;
}

.source-empty {
  color: var(--color-text-secondary);
  font-size: 13px;
  text-align: center;
  padding: 24px 0;
}
</style>

<style>
.source-detail-drawer {
  max-width: 94vw;
}
</style>
