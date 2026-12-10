<template>
  <div class="chat-composer">
    <div class="composer-box">
      <el-input
        v-model="text"
        class="composer-input"
        type="textarea"
        resize="none"
        :autosize="{ minRows: 1, maxRows: 4 }"
        :disabled="sending"
        placeholder="描述你的需求，例如：大二计算机专业，想参加国家级赛事，应该如何规划？"
        @keydown="onKeydown"
        @blur="onBlur"
      />
      <el-button
        v-if="sending"
        class="send-btn"
        type="danger"
        plain
        @click="emit('stop')"
      >
        <el-icon><VideoPause /></el-icon>
        <span>停止</span>
      </el-button>
      <el-button
        v-else
        class="send-btn"
        type="primary"
        :disabled="!text.trim()"
        @click="submit"
      >
        <el-icon><Promotion /></el-icon>
        <span>发送</span>
      </el-button>
    </div>
    <p class="composer-tip">Enter 发送，Shift + Enter 换行</p>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Promotion, VideoPause } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: { type: String, default: '' },
  sending: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'send', 'stop'])

const text = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

// 键盘收起后 Safari 不会自动复位被上推的页面，手动滚回顶部
function onBlur() {
  window.scrollTo(0, 0)
}

function onKeydown(event) {
  if (event.key !== 'Enter' || event.shiftKey || event.isComposing) return
  event.preventDefault()
  submit()
}

function submit() {
  if (props.sending || !text.value.trim()) return
  emit('send', text.value)
}
</script>

<style scoped>
.chat-composer {
  border-top: 1px solid var(--color-border);
  background: var(--color-bg-card);
  padding: 12px 20px 8px;
}

.composer-box {
  max-width: 900px;
  margin: 0 auto;
  display: flex;
  gap: 10px;
  align-items: flex-end;
}

.composer-input {
  flex: 1;
  min-width: 0;
}

.composer-box :deep(.el-textarea__inner) {
  padding: 10px 12px;
  line-height: 1.6;
  border-radius: 8px;
}

.send-btn {
  height: 40px;
  flex-shrink: 0;
}

.composer-tip {
  max-width: 900px;
  margin: 6px auto 0;
  font-size: 12px;
  color: var(--color-text-secondary);
  text-align: right;
}

@media (max-width: 767px) {
  .chat-composer {
    padding: 10px 12px 6px;
  }

  .composer-tip {
    display: none;
  }
}
</style>
