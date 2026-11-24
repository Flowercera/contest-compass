<template>
  <div class="message-row" :class="isUser ? 'is-user' : 'is-assistant'">
    <div v-if="!isUser" class="message-avatar">
      <el-icon :size="18"><ChatDotRound /></el-icon>
    </div>
    <div class="message-content">
      <template v-if="isUser">
        <div class="user-bubble">{{ message.content }}</div>
      </template>
      <template v-else>
        <div v-if="message.content" class="assistant-bubble">
          <MarkdownMessage
            :content="message.content"
            :source-refs="markdownRefs"
            @source-click="handleCitation"
          />
        </div>
        <div v-else class="thinking">
          <span>正在整理回复</span>
          <span class="dots"><i></i><i></i><i></i></span>
        </div>
        <AdditionalInfoPanel
          :info="message.additionalInfo || []"
          :source-refs="sourceRefs"
          @open-source="(source) => emit('open-source', source)"
        />
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { ChatDotRound } from '@element-plus/icons-vue'
import MarkdownMessage from './MarkdownMessage.vue'
import AdditionalInfoPanel from './AdditionalInfoPanel.vue'

const props = defineProps({
  message: { type: Object, required: true }
})

const emit = defineEmits(['open-source'])

const isUser = computed(() => props.message.role === 'user')

const sources = computed(() =>
  (props.message.additionalInfo ?? [])
    .filter((item) => item.type === 'clause_sources')
    .flatMap((item) => item.sources)
)

const sourceRefs = computed(() => buildSourceRefs(props.message.content ?? '', sources.value))

const markdownRefs = computed(() =>
  sourceRefs.value.map((item) => ({ sourceId: item.source.source_id, number: item.number }))
)

function buildSourceRefs(content, list) {
  return list
    .map((source) => {
      const index = findSourceIndex(content, source.source_id)
      return index >= 0 ? { source, index } : null
    })
    .filter(Boolean)
    .sort((left, right) => left.index - right.index)
    .map((item, index) => ({ ...item, number: index + 1 }))
}

function findSourceIndex(content, sourceId) {
  const pattern = new RegExp(`\\[?${escapeRegExp(sourceId)}\\]?`)
  return content.search(pattern)
}

function handleCitation(sourceId) {
  const item = sourceRefs.value.find((ref) => ref.source.source_id === sourceId)
  if (item) emit('open-source', item.source)
}

function escapeRegExp(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}
</script>

<style scoped>
.message-row {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}

.message-row.is-user {
  justify-content: flex-end;
}

.message-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.message-content {
  max-width: min(760px, 88%);
  min-width: 0;
}

.is-user .message-content {
  display: flex;
  justify-content: flex-end;
}

.user-bubble {
  background: var(--color-primary);
  color: #fff;
  padding: 10px 14px;
  border-radius: 12px 12px 2px 12px;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.7;
}

.assistant-bubble {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: 2px 12px 12px 12px;
  padding: 12px 16px;
  box-shadow: var(--shadow-card);
}

.thinking {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--color-text-secondary);
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: 2px 12px 12px 12px;
  padding: 10px 14px;
  font-size: 13px;
}

.dots {
  display: inline-flex;
  gap: 3px;
}

.dots i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--color-text-secondary);
  animation: blink 1.2s infinite;
}

.dots i:nth-child(2) {
  animation-delay: 0.2s;
}

.dots i:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes blink {
  0%,
  80%,
  100% {
    opacity: 0.2;
  }
  40% {
    opacity: 1;
  }
}
</style>
