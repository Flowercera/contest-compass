<template>
  <div class="thread-sidebar">
    <el-button type="primary" class="new-thread-btn" @click="emit('create')">
      <el-icon><Plus /></el-icon>
      <span>新建会话</span>
    </el-button>

    <div class="thread-list">
      <div v-if="loading" class="thread-loading">
        <el-icon class="is-loading" :size="20"><Loading /></el-icon>
      </div>
      <p v-else-if="!threads.length" class="thread-empty">暂无会话</p>

      <div
        v-for="thread in threads"
        :key="thread.id"
        class="thread-item"
        :class="{ 'is-active': thread.id === activeThreadId }"
        @click="emit('select', thread.id)"
      >
        <el-icon class="thread-icon"><ChatLineSquare /></el-icon>
        <div class="thread-text">
          <strong class="text-ellipsis">{{ thread.title }}</strong>
          <small>{{ formatTime(thread.created_at) }}</small>
        </div>
        <div class="thread-actions" @click.stop>
          <el-button text size="small" title="重命名" @click="startRename(thread)">
            <el-icon><Edit /></el-icon>
          </el-button>
          <el-button text size="small" type="danger" title="删除" @click="confirmDelete(thread)">
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
      </div>
    </div>

    <el-dialog
      v-model="renameVisible"
      title="重命名会话"
      width="380px"
      align-center
      append-to-body
    >
      <el-input
        v-model="renameTitle"
        maxlength="80"
        placeholder="请输入会话名称"
        @keyup.enter="submitRename"
      />
      <template #footer>
        <el-button @click="renameVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!renameTitle.trim()" @click="submitRename">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { ChatLineSquare, Delete, Edit, Loading, Plus } from '@element-plus/icons-vue'

defineProps({
  threads: { type: Array, default: () => [] },
  activeThreadId: { type: String, default: null },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['create', 'select', 'rename', 'delete'])

const renameVisible = ref(false)
const renameTitle = ref('')
const renamingThread = ref(null)

function startRename(thread) {
  renamingThread.value = thread
  renameTitle.value = thread.title
  renameVisible.value = true
}

function submitRename() {
  const title = renameTitle.value.trim()
  if (!title || !renamingThread.value) return
  emit('rename', { threadId: renamingThread.value.id, title })
  renameVisible.value = false
}

async function confirmDelete(thread) {
  try {
    await ElMessageBox.confirm('删除后会同时清理该会话的历史记录。', '删除会话', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  emit('delete', thread.id)
}

function formatTime(value) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value ?? ''
  const pad = (num) => String(num).padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(
    date.getMinutes()
  )}`
}
</script>

<style scoped>
.thread-sidebar {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: 16px 12px;
  gap: 12px;
}

.new-thread-btn {
  width: 100%;
}

.thread-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.thread-loading {
  display: flex;
  justify-content: center;
  padding: 16px;
  color: var(--color-primary);
}

.thread-empty {
  margin: 0;
  padding: 16px 0;
  text-align: center;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.thread-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 10px;
  border-radius: 8px;
  cursor: pointer;
  color: var(--color-text-regular);
  transition: background 0.2s, color 0.2s;
}

.thread-item:hover {
  background: var(--color-bg-page);
}

.thread-item.is-active {
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-primary);
}

.thread-icon {
  flex-shrink: 0;
}

.thread-text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.thread-text strong {
  font-size: 13px;
  font-weight: 500;
}

.thread-text small {
  font-size: 11px;
  color: var(--color-text-secondary);
}

.thread-actions {
  display: none;
  gap: 2px;
}

.thread-item:hover .thread-actions,
.thread-item.is-active .thread-actions {
  display: flex;
}

@media (max-width: 767px) {
  .thread-actions {
    display: flex;
  }
}
</style>
