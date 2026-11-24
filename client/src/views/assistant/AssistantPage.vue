<template>
  <div class="assistant-page">
    <header class="assistant-header">
      <div class="header-left">
        <el-button text class="back-btn" :icon="ArrowLeft" @click="router.push('/')">
          <span class="hidden-xs">返回门户</span>
        </el-button>
        <el-icon class="menu-btn hidden-md-up" :size="22" @click="threadDrawerVisible = true">
          <Expand />
        </el-icon>
        <router-link to="/assistant" class="brand">
          <span class="brand-mark"><el-icon :size="18"><Trophy /></el-icon></span>
          <span class="brand-text">
            <strong>学科竞赛门户</strong>
            <small>AI 赛事顾问</small>
          </span>
        </router-link>
      </div>
      <div class="header-right">
        <el-dropdown v-if="auth.isLoggedIn" @command="onCommand">
          <span class="user-info">
            <el-icon><User /></el-icon>
            <span>{{ auth.displayName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="portal">返回门户</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button v-else text class="login-btn" @click="loginVisible = true">登录</el-button>
      </div>
    </header>

    <main v-if="auth.isLoggedIn" class="assistant-workspace">
      <aside class="thread-panel hidden-xs">
        <ThreadSidebar
          :threads="threads"
          :active-thread-id="activeThreadId"
          :loading="loadingThreads"
          @create="createThread"
          @select="selectThread"
          @rename="renameThread"
          @delete="deleteThread"
        />
      </aside>

      <el-drawer
        v-model="threadDrawerVisible"
        direction="ltr"
        size="280px"
        :with-header="false"
        class="thread-drawer"
      >
        <ThreadSidebar
          :threads="threads"
          :active-thread-id="activeThreadId"
          :loading="loadingThreads"
          @create="createThread"
          @select="selectThread"
          @rename="renameThread"
          @delete="deleteThread"
        />
      </el-drawer>

      <section class="chat-panel">
        <el-alert
          v-if="error"
          class="chat-error"
          type="error"
          :title="error"
          show-icon
          @close="error = ''"
        />
        <MessageList
          :messages="messages"
          :pending-interrupt="pendingInterrupt"
          :sending="sending"
          :loading="loadingMessages"
          @open-source="openSource"
          @decide="decide"
        />
        <ChatComposer v-model="input" :sending="sending" @send="send" @stop="stop" />
      </section>
    </main>

    <section v-else class="login-gate">
      <el-icon :size="58" color="#93c5fd"><ChatDotRound /></el-icon>
      <h1>AI 赛事顾问</h1>
      <p>登录后可以咨询赛事推荐、报名流程与备赛规划。</p>
      <div class="gate-actions">
        <el-button type="primary" size="large" @click="loginVisible = true">登录后使用</el-button>
        <el-button size="large" @click="router.push('/')">返回门户</el-button>
      </div>
    </section>

    <StudentAuthDialog v-model="loginVisible" @success="onLoginSuccess" />
    <SourceDetailDrawer v-model="sourceDrawerVisible" :source="selectedSource" />
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowDown,
  ArrowLeft,
  ChatDotRound,
  Expand,
  Trophy,
  User
} from '@element-plus/icons-vue'
import { useStudentAuth } from '@/store/studentAuth'
import { useChat } from './composables/useChat'
import StudentAuthDialog from '@/components/common/StudentAuthDialog.vue'
import ThreadSidebar from './components/ThreadSidebar.vue'
import MessageList from './components/MessageList.vue'
import ChatComposer from './components/ChatComposer.vue'
import SourceDetailDrawer from './components/SourceDetailDrawer.vue'

const router = useRouter()
const auth = useStudentAuth()

const loginVisible = ref(false)
const threadDrawerVisible = ref(false)
const sourceDrawerVisible = ref(false)
const selectedSource = ref(null)

const {
  threads,
  activeThreadId,
  messages,
  input,
  loadingThreads,
  loadingMessages,
  sending,
  error,
  pendingInterrupt,
  init,
  openThread,
  createThread: createChatThread,
  renameThread,
  deleteThread,
  send,
  decide,
  stop,
  reset
} = useChat({ onUnauthorized: handleUnauthorized })

watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      init()
    } else {
      reset()
    }
  },
  { immediate: true }
)

onMounted(() => {
  if (!auth.isLoggedIn) loginVisible.value = true
})

onBeforeUnmount(() => {
  stop()
})

function onLoginSuccess() {
  init()
}

function onCommand(command) {
  if (command === 'portal') {
    router.push('/')
    return
  }
  if (command === 'logout') {
    auth.logout()
    loginVisible.value = true
  }
}

function handleUnauthorized() {
  auth.logout()
  loginVisible.value = true
}

async function selectThread(threadId) {
  threadDrawerVisible.value = false
  await openThread(threadId)
}

async function createThread() {
  threadDrawerVisible.value = false
  await createChatThread()
}

function openSource(source) {
  selectedSource.value = source
  sourceDrawerVisible.value = true
}
</script>

<style scoped>
.assistant-page {
  height: 100vh;
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background: var(--color-bg-page);
}

.assistant-header {
  height: var(--header-height);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background: linear-gradient(135deg, #1e40af 0%, #2563eb 100%);
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  z-index: 10;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.back-btn {
  color: #fff;
  padding: 0 8px;
}

.back-btn:hover {
  color: #dbeafe;
  background: rgba(255, 255, 255, 0.12);
}

.menu-btn {
  cursor: pointer;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.brand-text strong {
  font-size: 16px;
  letter-spacing: 1px;
}

.brand-text small {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.75);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #fff;
  cursor: pointer;
  font-size: 14px;
  outline: none;
}

.login-btn {
  color: #fff;
}

.login-btn:hover {
  color: #dbeafe;
}

.assistant-workspace {
  flex: 1;
  min-height: 0;
  display: flex;
}

.thread-panel {
  width: 260px;
  flex-shrink: 0;
  border-right: 1px solid var(--color-border);
  background: var(--color-bg-card);
}

.chat-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.chat-error {
  margin: 12px auto 0;
  width: calc(100% - 40px);
  max-width: 900px;
  flex-shrink: 0;
}

.login-gate {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 40px 20px;
}

.login-gate h1 {
  margin: 16px 0 8px;
  font-size: 24px;
  color: var(--color-text-main);
}

.login-gate p {
  margin: 0 0 24px;
  color: var(--color-text-secondary);
}

.gate-actions {
  display: flex;
  gap: 12px;
}

@media (max-width: 767px) {
  .assistant-header {
    padding: 0 14px;
  }

  .brand-text strong {
    font-size: 15px;
  }
}
</style>

<style>
.thread-drawer .el-drawer__body {
  padding: 0;
  height: 100%;
}
</style>
