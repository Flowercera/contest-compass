<template>
  <div class="admin-sidebar">
    <div class="sidebar-logo">
      <el-icon :size="22" color="#fff"><Trophy /></el-icon>
      <span v-if="!collapse" class="logo-text">竞赛管理后台</span>
    </div>
    <el-menu
      class="sidebar-menu"
      :default-active="activeMenu"
      :collapse="collapse"
      background-color="#001529"
      text-color="rgba(255, 255, 255, 0.75)"
      active-text-color="#ffffff"
      router
    >
      <el-menu-item index="/admin/competitions">
        <el-icon><List /></el-icon>
        <template #title>赛事管理</template>
      </el-menu-item>
      <el-menu-item index="/admin/errors">
        <el-badge :value="unreadCount" :max="99" :hidden="unreadCount === 0" :offset="[6, 0]">
          <el-icon><Warning /></el-icon>
        </el-badge>
        <template #title>报错日志</template>
      </el-menu-item>
      <el-menu-item index="/admin/users">
        <el-icon><User /></el-icon>
        <template #title>用户管理</template>
      </el-menu-item>
      <el-menu-item index="/admin/changelogs">
        <el-icon><Document /></el-icon>
        <template #title>更新日志</template>
      </el-menu-item>
    </el-menu>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Trophy, List, Warning, User, Document } from '@element-plus/icons-vue'

defineProps({
  collapse: {
    type: Boolean,
    default: false
  },
  unreadCount: {
    type: Number,
    default: 0
  }
})

const route = useRoute()
const activeMenu = computed(() => route.path)
</script>

<style scoped>
.admin-sidebar {
  height: 100%;
  background: #001529;
  display: flex;
  flex-direction: column;
}

.sidebar-logo {
  height: var(--header-height);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.logo-text {
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
}

.sidebar-menu {
  border-right: none;
  flex: 1;
}

.sidebar-menu:not(.el-menu--collapse) {
  width: 100%;
}
</style>
