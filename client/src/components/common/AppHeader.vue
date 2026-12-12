<template>
  <header class="app-header">
    <div class="header-inner">
      <router-link to="/" class="logo">
        <el-icon :size="24" color="#fff"><Trophy /></el-icon>
        <span class="logo-text">学科竞赛门户</span>
      </router-link>

      <nav class="nav-links hidden-xs">
        <router-link to="/" class="nav-link" exact-active-class="active">首页</router-link>
        <router-link to="/timeline" class="nav-link" active-class="active">时间线</router-link>
        <router-link to="/changelog" class="nav-link" active-class="active">更新日志</router-link>
        <router-link to="/assistant" class="nav-link nav-link--ai" active-class="active">
          <el-icon><MagicStick /></el-icon>
          AI 助手
        </router-link>
      </nav>

      <div class="header-right">
        <el-dropdown v-if="auth.isLoggedIn" trigger="click" @command="onCommand">
          <span class="user-info">
            <el-icon><User /></el-icon>
            <span class="user-name hidden-xs">{{ auth.displayName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="my">我的</el-dropdown-item>
              <el-dropdown-item command="assistant">AI 助手</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button v-else text class="login-btn" @click="openLogin">登录 / 注册</el-button>

        <el-icon class="menu-btn hidden-md-up" :size="24" @click="drawerVisible = true">
          <Menu />
        </el-icon>
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="导航" direction="rtl" size="240px">
      <div class="drawer-links">
        <router-link to="/" class="drawer-link" @click="drawerVisible = false">首页</router-link>
        <router-link to="/timeline" class="drawer-link" @click="drawerVisible = false">时间线</router-link>
        <router-link to="/changelog" class="drawer-link" @click="drawerVisible = false">更新日志</router-link>
        <router-link to="/assistant" class="drawer-link" @click="drawerVisible = false">
          AI 赛事助手
        </router-link>
        <template v-if="auth.isLoggedIn">
          <router-link to="/my" class="drawer-link" @click="drawerVisible = false">我的</router-link>
          <button class="drawer-link drawer-logout" @click="logout">退出登录</button>
        </template>
        <button v-else class="drawer-link drawer-logout" @click="openLogin">登录 / 注册</button>
      </div>
    </el-drawer>

    <StudentAuthDialog v-model="loginVisible" @success="onLoginSuccess" />
  </header>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Trophy, Menu, MagicStick, User, ArrowDown } from '@element-plus/icons-vue'
import { useStudentAuth } from '@/store/studentAuth'
import StudentAuthDialog from '@/components/common/StudentAuthDialog.vue'

const route = useRoute()
const router = useRouter()
const auth = useStudentAuth()

const drawerVisible = ref(false)
const loginVisible = ref(false)

watch(
  () => route.query.login,
  (value) => {
    if (value === 'student') {
      loginVisible.value = true
    }
  },
  { immediate: true }
)

function openLogin() {
  drawerVisible.value = false
  loginVisible.value = true
}

function onLoginSuccess() {
  const redirect = route.query.redirect
  clearLoginQuery()
  if (redirect) {
    router.push(String(redirect))
  }
}

function clearLoginQuery() {
  if (route.query.login || route.query.redirect) {
    const { login, redirect, ...rest } = route.query
    router.replace({ query: rest })
  }
}

function logout() {
  auth.logout()
  drawerVisible.value = false
  ElMessage.success('已退出登录')
}

function onCommand(command) {
  if (command === 'my') {
    router.push('/my')
    return
  }
  if (command === 'assistant') {
    router.push('/assistant')
    return
  }
  if (command === 'logout') {
    logout()
  }
}
</script>

<style scoped>
.app-header {
  height: var(--header-height);
  background: linear-gradient(135deg, #1e40af 0%, #2563eb 100%);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-inner {
  max-width: 1200px;
  height: 100%;
  margin: 0 auto;
  padding: 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #fff;
  flex-shrink: 0;
}

.logo-text {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 1px;
}

.nav-links {
  display: flex;
  gap: 8px;
  flex: 1;
  justify-content: center;
}

.nav-link {
  color: rgba(255, 255, 255, 0.85);
  font-size: 15px;
  padding: 6px 16px;
  border-radius: 6px;
  transition: all 0.2s;
}

.nav-link--ai {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.nav-link:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.12);
}

.nav-link.active {
  color: #fff;
  background: rgba(255, 255, 255, 0.2);
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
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

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.login-btn {
  color: #fff;
}

.login-btn:hover {
  color: #dbeafe;
}

.menu-btn {
  color: #fff;
  cursor: pointer;
}

.drawer-links {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.drawer-link {
  padding: 12px 16px;
  border-radius: 8px;
  color: var(--color-text-main);
  font-size: 15px;
  text-align: left;
  background: transparent;
  border: none;
  cursor: pointer;
  width: 100%;
}

.drawer-link:hover {
  background: var(--color-bg-page);
  color: var(--color-primary);
}

.drawer-logout {
  color: var(--color-urgent);
}
</style>
