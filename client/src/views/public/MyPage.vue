<template>
  <div class="my-page">
    <AppHeader />

    <main class="page-container">
      <section class="page-head">
        <h1>我的</h1>
        <p v-if="auth.user" class="page-sub">你好，{{ auth.displayName }}</p>
      </section>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="我的收藏" name="favorites">
          <div v-loading="loading.favorites" class="tab-body">
            <el-empty
              v-if="!loading.favorites && favorites.length === 0"
              description="还没有收藏的赛事"
            >
              <el-button type="primary" @click="router.push('/')">去逛逛</el-button>
            </el-empty>

            <div v-else class="item-list">
              <div v-for="item in favorites" :key="item.favoriteId" class="item-card">
                <div class="item-main">
                  <div class="item-title-row">
                    <h3 class="item-title" @click="goDetail(item.competitionId)">
                      {{ item.title }}
                    </h3>
                    <el-tag :type="levelColors[item.level]" size="small" effect="light">
                      {{ levelMap[item.level] }}
                    </el-tag>
                    <el-tag size="small" type="info" effect="plain">
                      {{ categoryMap[item.category] }}
                    </el-tag>
                    <el-tag v-if="item.status === 2" size="small" type="info" effect="plain">
                      已截止
                    </el-tag>
                  </div>
                  <p class="item-meta">
                    <span>{{ item.organizer }}</span>
                    <span v-if="item.deadline">截止 {{ item.deadline }}</span>
                    <span>收藏于 {{ formatTime(item.favoriteTime) }}</span>
                  </p>
                </div>
                <div class="item-actions">
                  <el-button size="small" @click="goDetail(item.competitionId)">查看</el-button>
                  <el-button size="small" type="danger" plain @click="onRemoveFavorite(item)">
                    取消收藏
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane name="notifications">
          <template #label>
            <span class="tab-label">
              站内信
              <el-badge v-if="unreadCount > 0" :value="unreadCount" class="tab-badge" />
            </span>
          </template>

          <div v-loading="loading.notifications" class="tab-body">
            <div v-if="notifications.length > 0" class="notification-toolbar">
              <span class="muted">共 {{ notificationTotal }} 条，未读 {{ unreadCount }} 条</span>
              <el-button size="small" :disabled="unreadCount === 0" @click="onMarkAllRead">
                全部已读
              </el-button>
            </div>

            <el-empty
              v-if="!loading.notifications && notifications.length === 0"
              description="暂无站内信"
            />

            <div v-else class="item-list">
              <div
                v-for="item in notifications"
                :key="item.id"
                class="item-card notification-item"
                :class="{ unread: !item.isRead }"
                @click="onOpenNotification(item)"
              >
                <span v-if="!item.isRead" class="unread-dot" />
                <div class="item-main">
                  <div class="item-title-row">
                    <strong class="notification-title">{{ item.title }}</strong>
                    <span class="muted">{{ formatTime(item.createTime) }}</span>
                  </div>
                  <p class="item-meta">{{ item.content }}</p>
                </div>
              </div>
            </div>

            <div v-if="notifications.length < notificationTotal" class="load-more">
              <el-button :loading="loading.notifications" @click="loadNotifications(false)">
                加载更多
              </el-button>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </main>

    <AppFooter />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import AppHeader from '@/components/common/AppHeader.vue'
import AppFooter from '@/components/common/AppFooter.vue'
import { useStudentAuth } from '@/store/studentAuth'
import {
  getFavorites,
  removeFavorite,
  getNotifications,
  markNotificationRead,
  markAllNotificationsRead
} from '@/api/student'
import { levelMap, levelColors, categoryMap } from '@/utils/contest'

const router = useRouter()
const auth = useStudentAuth()

const activeTab = ref('favorites')

const favorites = ref([])
const notifications = ref([])
const notificationTotal = ref(0)
const unreadCount = ref(0)
const notificationPage = ref(1)

const loading = reactive({ favorites: false, notifications: false })

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

function goDetail(competitionId) {
  router.push(`/detail/${competitionId}`)
}

async function loadFavorites() {
  loading.favorites = true
  try {
    const res = await getFavorites()
    favorites.value = res.data || []
  } catch {
    // 拦截器已提示
  } finally {
    loading.favorites = false
  }
}

async function loadNotifications(reset = true) {
  loading.notifications = true
  try {
    const page = reset ? 1 : notificationPage.value + 1
    const res = await getNotifications({ page, pageSize: 10 })
    const rows = res.data.rows || []
    notifications.value = reset ? rows : [...notifications.value, ...rows]
    notificationTotal.value = res.data.total || 0
    unreadCount.value = res.data.unreadCount || 0
    notificationPage.value = page
  } catch {
    // 拦截器已提示
  } finally {
    loading.notifications = false
  }
}

async function onRemoveFavorite(item) {
  try {
    await ElMessageBox.confirm(`确定取消收藏「${item.title}」吗？`, '取消收藏', {
      type: 'warning',
      confirmButtonText: '取消收藏',
      cancelButtonText: '再想想'
    })
  } catch {
    return
  }
  try {
    await removeFavorite(item.competitionId)
    ElMessage.success('已取消收藏')
    await loadFavorites()
  } catch {
    // 拦截器已提示
  }
}

async function onOpenNotification(item) {
  if (!item.isRead) {
    try {
      await markNotificationRead(item.id)
      item.isRead = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch {
      // 拦截器已提示
    }
  }
  if (item.competitionId) {
    router.push(`/detail/${item.competitionId}`)
  }
}

async function onMarkAllRead() {
  try {
    await markAllNotificationsRead()
    notifications.value.forEach((item) => {
      item.isRead = true
    })
    unreadCount.value = 0
    ElMessage.success('已全部标记为已读')
  } catch {
    // 拦截器已提示
  }
}

onMounted(() => {
  loadFavorites()
  loadNotifications()
})
</script>

<style scoped>
.my-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.page-container {
  flex: 1;
  width: 100%;
}

.page-head {
  margin-bottom: 16px;
}

.page-head h1 {
  margin: 0;
  font-size: 22px;
}

.page-sub {
  margin: 4px 0 0;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.tab-body {
  min-height: 240px;
}

.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.tab-badge {
  transform: translateY(-2px);
}

.item-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.item-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 16px;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
}

.item-main {
  min-width: 0;
  flex: 1;
}

.item-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.item-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-main);
  cursor: pointer;
}

.item-title:hover {
  color: var(--color-primary);
}

.item-meta {
  margin: 8px 0 0;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.item-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.notification-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.notification-item {
  cursor: pointer;
  position: relative;
  align-items: center;
}

.notification-item.unread {
  border-color: rgba(37, 99, 235, 0.35);
  background: rgba(37, 99, 235, 0.04);
}

.unread-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary);
  flex-shrink: 0;
  margin-top: 7px;
}

.notification-title {
  font-size: 15px;
  color: var(--color-text-main);
}

.muted {
  color: var(--color-text-secondary);
  font-size: 13px;
}

.load-more {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}

@media (max-width: 767px) {
  .item-card {
    flex-direction: column;
  }

  .item-actions {
    width: 100%;
    justify-content: flex-end;
  }
}
</style>
