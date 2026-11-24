<template>
  <div class="interrupt-card">
    <div class="interrupt-header">
      <div>
        <span class="eyebrow">待确认</span>
        <h3>{{ interrupt.confirm_info }}</h3>
      </div>
      <el-icon :size="24" color="#2563eb"><CircleCheck /></el-icon>
    </div>

    <div v-if="planSummary.name || planSummary.summary" class="plan-summary">
      <strong v-if="planSummary.name">{{ planSummary.name }}</strong>
      <p v-if="planSummary.summary">{{ planSummary.summary }}</p>
    </div>

    <ul v-if="planItems.length" class="plan-items">
      <li v-for="(item, index) in planItems" :key="index">
        <strong>{{ itemText(item.name ?? item.title ?? item.product_name, `条目 ${index + 1}`) }}</strong>
        <span v-if="itemMeta(item)" class="plan-item-meta">{{ itemMeta(item) }}</span>
        <p v-if="itemText(item.description ?? item.reason ?? item.recommendation_reason)">
          {{ itemText(item.description ?? item.reason ?? item.recommendation_reason) }}
        </p>
      </li>
    </ul>

    <el-collapse v-else class="plan-raw">
      <el-collapse-item title="查看审批详情" name="raw">
        <pre>{{ planJson }}</pre>
      </el-collapse-item>
    </el-collapse>

    <div class="interrupt-actions">
      <el-button
        type="primary"
        :loading="loading"
        :disabled="!canApprove"
        @click="emit('decide', { action: 'approve' })"
      >
        确认提交
      </el-button>
      <el-button :disabled="loading || !canReject" @click="openReject">
        继续调整
      </el-button>
    </div>

    <el-dialog v-model="reasonVisible" title="填写调整原因" width="420px" align-center>
      <el-input
        v-model="reason"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        placeholder="请说明需要调整的内容，例如：报名时间冲突，想换一个赛事"
      />
      <template #footer>
        <el-button @click="reasonVisible = false">返回</el-button>
        <el-button type="primary" :disabled="!reason.trim()" @click="submitReject">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { CircleCheck } from '@element-plus/icons-vue'
import { levelMap, categoryMap } from '@/utils/contest'

const props = defineProps({
  interrupt: { type: Object, required: true },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['decide'])

const reasonVisible = ref(false)
const reason = ref('')

const canApprove = computed(() => (props.interrupt.action ?? []).includes('approve'))
const canReject = computed(() => (props.interrupt.action ?? []).includes('reject'))

const plan = computed(() =>
  props.interrupt.plan && typeof props.interrupt.plan === 'object' ? props.interrupt.plan : {}
)

const planSummary = computed(() => ({
  name: itemText(plan.value.name ?? plan.value.plan_name ?? plan.value.title),
  summary: itemText(plan.value.summary ?? plan.value.description ?? plan.value.recommendation_reason)
}))

const planItems = computed(() => {
  const raw = plan.value.items ?? plan.value.plan_items ?? plan.value.competitions ?? plan.value.products
  return Array.isArray(raw) ? raw.filter((item) => item && typeof item === 'object') : []
})

const planJson = computed(() => JSON.stringify(props.interrupt.plan, null, 2))

function itemText(value, fallback = '') {
  if (value === null || value === undefined || value === '') return fallback
  return typeof value === 'string' ? value : String(value)
}

function itemMeta(item) {
  const parts = []
  const deadline = itemText(item.deadline)
  const level = item.level === null || item.level === undefined ? '' : levelMap[item.level] ?? itemText(item.level)
  const category =
    item.category === null || item.category === undefined
      ? ''
      : categoryMap[item.category] ?? itemText(item.category)
  if (level) parts.push(`级别：${level}`)
  if (category) parts.push(`类别：${category}`)
  if (deadline) parts.push(`截止：${deadline}`)
  return parts.join(' · ')
}

function openReject() {
  reason.value = ''
  reasonVisible.value = true
}

function submitReject() {
  if (!reason.value.trim()) return
  reasonVisible.value = false
  emit('decide', { action: 'reject', reason: reason.value.trim() })
}
</script>

<style scoped>
.interrupt-card {
  border: 1px solid rgba(37, 99, 235, 0.3);
  border-radius: var(--radius-card);
  background: #f8fbff;
  padding: 16px;
  margin: 0 auto 20px;
  max-width: 760px;
  box-shadow: var(--shadow-card);
}

.interrupt-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.eyebrow {
  font-size: 12px;
  color: var(--color-primary);
  letter-spacing: 1px;
}

.interrupt-header h3 {
  margin: 4px 0 0;
  font-size: 16px;
  color: var(--color-text-main);
}

.plan-summary {
  padding: 10px 12px;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  margin-bottom: 12px;
}

.plan-summary p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--color-text-regular);
}

.plan-items {
  list-style: none;
  padding: 0;
  margin: 0 0 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.plan-items li {
  padding: 10px 12px;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: 6px;
}

.plan-items li strong {
  font-size: 14px;
}

.plan-item-meta {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.plan-items li p {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--color-text-regular);
}

.plan-raw {
  margin-bottom: 12px;
}

.plan-raw pre {
  margin: 0;
  font-size: 12px;
  overflow-x: auto;
  white-space: pre-wrap;
  word-break: break-all;
}

.interrupt-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
</style>
