<template>
  <div class="admin-header">
    <div class="header-left">
      <el-icon class="menu-btn hidden-md-up" :size="22" @click="emit('toggle-sidebar')">
        <Expand />
      </el-icon>
      <span class="page-title">{{ route.meta.title || '赛事管理' }}</span>
    </div>
    <div class="header-right">
      <el-dropdown @command="onCommand">
        <span class="admin-info">
          <el-icon><User /></el-icon>
          <span class="admin-name">{{ adminStore.realName || '管理员' }}</span>
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="logout">
              <el-icon><SwitchButton /></el-icon>退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { Expand, User, ArrowDown, SwitchButton } from '@element-plus/icons-vue'
import { useAdminStore } from '@/store/admin'

const emit = defineEmits(['toggle-sidebar'])

const route = useRoute()
const router = useRouter()
const adminStore = useAdminStore()

async function onCommand(command) {
  if (command !== 'logout') return
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  adminStore.logout()
  router.push('/admin/login')
}
</script>

<style scoped>
.admin-header {
  height: var(--header-height);
  background: var(--color-bg-card);
  border-bottom: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.menu-btn {
  cursor: pointer;
  color: var(--color-text-regular);
}

.page-title {
  font-size: 16px;
  font-weight: 600;
}

.admin-info {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  color: var(--color-text-main);
  font-size: 14px;
  outline: none;
}

@media (max-width: 575px) {
  .admin-name {
    max-width: 80px;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
}
</style>
