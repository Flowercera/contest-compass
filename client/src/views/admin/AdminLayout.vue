<template>
  <div class="admin-layout">
    <aside class="sidebar-wrapper hidden-xs">
      <AdminSidebar />
    </aside>
    <el-drawer
      v-model="drawerVisible"
      direction="ltr"
      size="220px"
      :with-header="false"
      class="sidebar-drawer"
    >
      <AdminSidebar @click="drawerVisible = false" />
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
import { ref } from 'vue'
import AdminSidebar from '@/components/admin/AdminSidebar.vue'
import AdminHeader from '@/components/admin/AdminHeader.vue'

const drawerVisible = ref(false)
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
