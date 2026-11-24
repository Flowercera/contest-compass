<template>
  <div ref="scrollEl" class="message-scroll">
    <div v-if="loading" class="state-center">
      <el-icon class="is-loading" :size="26"><Loading /></el-icon>
    </div>
    <div v-else-if="!messages.length" class="chat-empty">
      <el-icon :size="54" color="#93c5fd"><ChatDotRound /></el-icon>
      <h1>你好，我是 AI 赛事顾问</h1>
      <p>
        告诉我你的年级、专业和感兴趣的竞赛方向，我会帮你梳理适合的赛事、报名流程与备赛计划。
      </p>
    </div>
    <div v-else class="message-list">
      <MessageBubble
        v-for="(message, index) in messages"
        :key="index"
        :message="message"
        @open-source="(source) => emit('open-source', source)"
      />
    </div>

    <InterruptCard
      v-if="pendingInterrupt"
      :interrupt="pendingInterrupt"
      :loading="sending"
      @decide="(payload) => emit('decide', payload)"
    />
  </div>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
import { ChatDotRound, Loading } from '@element-plus/icons-vue'
import MessageBubble from './MessageBubble.vue'
import InterruptCard from './InterruptCard.vue'

const props = defineProps({
  messages: { type: Array, default: () => [] },
  pendingInterrupt: { type: Object, default: null },
  sending: { type: Boolean, default: false },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['open-source', 'decide'])

const scrollEl = ref(null)

watch(
  () => [
    props.messages.length,
    props.messages
      .map(
        (message) =>
          `${message.content?.length ?? 0}:${message.additionalInfo?.length ?? 0}`
      )
      .join(','),
    props.pendingInterrupt,
    props.sending
  ],
  async () => {
    await nextTick()
    const el = scrollEl.value
    if (el) el.scrollTop = el.scrollHeight
  },
  { flush: 'post' }
)
</script>

<style scoped>
.message-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 24px 20px 12px;
  scroll-behavior: smooth;
}

.message-list {
  max-width: 900px;
  margin: 0 auto;
}

.state-center {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-primary);
}

.chat-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 40px 20px;
}

.chat-empty h1 {
  margin: 16px 0 8px;
  font-size: 20px;
  color: var(--color-text-main);
}

.chat-empty p {
  margin: 0;
  max-width: 480px;
  color: var(--color-text-secondary);
  line-height: 1.8;
}

@media (max-width: 767px) {
  .message-scroll {
    padding: 16px 12px 8px;
  }
}
</style>
