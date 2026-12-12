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

        <el-tab-pane label="个人资料" name="profile">
          <div v-loading="loading.profile" class="tab-body">
            <el-form
              ref="profileFormRef"
              :model="profileForm"
              :rules="profileRules"
              label-width="96px"
              class="profile-form"
            >
              <el-form-item label="邮箱">
                <el-input :model-value="profileForm.email" disabled />
              </el-form-item>
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="profileForm.nickname" maxlength="20" show-word-limit />
              </el-form-item>
              <el-form-item label="专业" prop="major">
                <el-input v-model="profileForm.major" maxlength="100" />
              </el-form-item>
              <el-form-item label="年级" prop="grade">
                <el-select v-model="profileForm.grade" placeholder="请选择年级" style="width: 100%">
                  <el-option v-for="g in gradeOptions" :key="g" :label="g" :value="g" />
                </el-select>
              </el-form-item>
              <el-form-item label="身份" prop="education">
                <el-select v-model="profileForm.education" placeholder="请选择身份" style="width: 100%">
                  <el-option v-for="e in EDUCATION_OPTIONS" :key="e" :label="e" :value="e" />
                </el-select>
              </el-form-item>
              <el-form-item label="我的现状" prop="selfDescription">
                <el-input
                  v-model="profileForm.selfDescription"
                  type="textarea"
                  :rows="5"
                  maxlength="500"
                  show-word-limit
                  placeholder="例如：计算机专业大三，正在准备信息安全类竞赛，想冲刺互联网公司……AI 推荐赛事时会参考这里的内容"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="savingProfile" @click="onSaveProfile">
                  保存
                </el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </main>

    <AppFooter />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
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
  markAllNotificationsRead,
  getProfile,
  updateProfile
} from '@/api/student'
import { levelMap, levelColors, categoryMap } from '@/utils/contest'
import { GRADE_OPTIONS, EDUCATION_OPTIONS } from '@/utils/student'

const router = useRouter()
const auth = useStudentAuth()

const activeTab = ref('favorites')

const favorites = ref([])
const notifications = ref([])
const notificationTotal = ref(0)
const unreadCount = ref(0)
const notificationPage = ref(1)

const loading = reactive({ favorites: false, notifications: false, profile: false })

const profileFormRef = ref(null)
const savingProfile = ref(false)
const profileForm = reactive({
  email: '',
  nickname: '',
  major: '',
  grade: '',
  education: '',
  selfDescription: ''
})
// 兼容旧数据：历史年级值（如“大二”）不在枚举中时，临时保留为可选项供用户重选
const gradeOptions = computed(() => {
  const value = profileForm.grade
  return value && !GRADE_OPTIONS.includes(value) ? [value, ...GRADE_OPTIONS] : GRADE_OPTIONS
})
const profileRules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  major: [{ required: true, message: '请输入专业', trigger: 'blur' }],
  grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
  education: [{ required: true, message: '请选择身份', trigger: 'change' }]
}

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

async function loadProfile() {
  loading.profile = true
  try {
    const res = await getProfile()
    const data = res.data || {}
    profileForm.email = data.email || ''
    profileForm.nickname = data.nickname || ''
    profileForm.major = data.major || ''
    profileForm.grade = data.grade || ''
    profileForm.education = data.education || ''
    profileForm.selfDescription = data.selfDescription || ''
  } catch {
    // 拦截器已提示
  } finally {
    loading.profile = false
  }
}

async function onSaveProfile() {
  if (!profileFormRef.value) return
  try {
    await profileFormRef.value.validate()
  } catch {
    return
  }
  savingProfile.value = true
  try {
    const res = await updateProfile({
      nickname: profileForm.nickname,
      major: profileForm.major,
      grade: profileForm.grade,
      education: profileForm.education,
      selfDescription: profileForm.selfDescription
    })
    const data = res.data || {}
    auth.updateUser({ nickname: data.nickname || profileForm.nickname })
    ElMessage.success('资料已保存')
  } catch {
    // 拦截器已提示
  } finally {
    savingProfile.value = false
  }
}

onMounted(() => {
  loadFavorites()
  loadNotifications()
  loadProfile()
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

.profile-form {
  max-width: 640px;
  padding-top: 8px;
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
