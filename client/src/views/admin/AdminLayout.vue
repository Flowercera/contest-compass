<template>
  <div class="admin-layout">
    <aside class="sidebar-wrapper hidden-xs">
      <AdminSidebar :unread-count="unreadCount" />
    </aside>
    <el-drawer
      v-model="drawerVisible"
      direction="ltr"
      size="220px"
      :with-header="false"
      class="sidebar-drawer"
    >
      <AdminSidebar :unread-count="unreadCount" @click="drawerVisible = false" />
    </el-drawer>
    <div class="main-wrapper">
      <AdminHeader @toggle-sidebar="drawerVisible = true" />
      <main class="main-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, provide } from 'vue'
import AdminSidebar from '@/components/admin/AdminSidebar.vue'
import AdminHeader from '@/components/admin/AdminHeader.vue'
import { getErrorLogUnreadCount } from '@/api/adminErrorLog'

const UNREAD_POLL_INTERVAL = 60000

const drawerVisible = ref(false)
const unreadCount = ref(0)
let unreadTimer = null

async function refreshUnreadCount() {
  if (document.hidden) return
  try {
    const res = await getErrorLogUnreadCount({ silent: true })
    unreadCount.value = res.data || 0
  } catch {
    // 静默轮询失败不打扰管理员
  }
}

// 报错日志页在标记已读后调用，立即刷新角标，无需等待下一轮轮询
provide('refreshErrorLogUnread', refreshUnreadCount)

onMounted(() => {
  refreshUnreadCount()
  unreadTimer = setInterval(refreshUnreadCount, UNREAD_POLL_INTERVAL)
})

onBeforeUnmount(() => {
  clearInterval(unreadTimer)
})
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
  display: flex;
}

.sidebar-wrapper {
  width: 220px;
  flex-shrink: 0;
  position: sticky;
  top: 0;
  height: 100vh;
}

.main-wrapper {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.main-content {
  flex: 1;
  padding: 20px;
}

:deep(.sidebar-drawer .el-drawer__body) {
  padding: 0;
}

@media (max-width: 767px) {
  .main-content {
    padding: 12px;
  }
}
</style>
