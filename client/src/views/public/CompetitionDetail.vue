<template>
  <div class="detail-page">
    <AppHeader />
    <main class="page-container">
      <el-breadcrumb separator="/" class="breadcrumb">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>赛事详情</el-breadcrumb-item>
      </el-breadcrumb>

      <el-skeleton v-if="loading" :rows="8" animated />

      <template v-else-if="competition">
        <div class="detail-card">
          <h1 class="title">{{ competition.title }}</h1>

          <div class="info-bar">
            <el-tag :type="levelColors[competition.level]" effect="light">
              {{ levelMap[competition.level] }}
            </el-tag>
            <el-tag type="info" effect="plain">
              {{ categoryMap[competition.category] }}
            </el-tag>
            <el-tag
              v-if="organizerTypeMap[competition.organizerType]"
              type="info"
              effect="plain"
            >
              {{ organizerTypeMap[competition.organizerType] }}
            </el-tag>
            <el-tag :type="statusColors[competition.status]" effect="dark">
              {{ statusMap[competition.status] }}
            </el-tag>
            <span class="deadline" :class="deadlineClass">
              <el-icon><Clock /></el-icon>
              {{ deadlineText }}
            </span>
          </div>

          <div class="meta-grid">
            <div class="meta-item">
              <span class="meta-label">主办单位</span>
              <span class="meta-value">{{ competition.organizer }}</span>
            </div>
            <div v-if="competition.audience" class="meta-item">
              <span class="meta-label">面向对象</span>
              <span class="meta-value">{{ competition.audience }}</span>
            </div>
            <div v-if="competition.gradeLimit" class="meta-item">
              <span class="meta-label">年级限制</span>
              <span class="meta-value">{{ competition.gradeLimit }}</span>
            </div>
            <div v-if="competition.majorLimit" class="meta-item">
              <span class="meta-label">专业限制</span>
              <span class="meta-value">{{ competition.majorLimit }}</span>
            </div>
            <div v-if="competition.teamSize" class="meta-item">
              <span class="meta-label">组队要求</span>
              <span class="meta-value">{{ competition.teamSize }}</span>
            </div>
            <div v-if="competition.fee" class="meta-item">
              <span class="meta-label">报名费</span>
              <span class="meta-value">{{ competition.fee }}</span>
            </div>
            <div v-if="signupRange" class="meta-item">
              <span class="meta-label">报名时间</span>
              <span class="meta-value">{{ signupRange }}</span>
            </div>
            <div v-if="contestRange" class="meta-item">
              <span class="meta-label">比赛时间</span>
              <span class="meta-value">{{ contestRange }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">浏览量</span>
              <span class="meta-value">{{ competition.viewCount ?? 0 }}</span>
            </div>
          </div>

          <section
            v-if="competition.subjects?.length || competition.tags?.length"
            class="section"
          >
            <h2 class="section-title">学科与标签</h2>
            <div class="tag-row">
              <el-tag
                v-for="subject in competition.subjects || []"
                :key="`subject-${subject}`"
                effect="light"
              >
                {{ subject }}
              </el-tag>
              <el-tag
                v-for="tag in competition.tags || []"
                :key="`tag-${tag}`"
                type="info"
                effect="plain"
              >
                {{ tag }}
              </el-tag>
            </div>
          </section>

          <section class="section">
            <h2 class="section-title">赛事介绍</h2>
            <p class="section-content">{{ competition.description || '暂无赛事介绍' }}</p>
          </section>

          <section class="section">
            <h2 class="section-title">参赛要求</h2>
            <p class="section-content">{{ competition.requirements || '暂无参赛要求' }}</p>
          </section>

          <section class="section">
            <h2 class="section-title">报名方式</h2>
            <p class="section-content">{{ competition.signupMethod || '暂无报名方式说明' }}</p>
          </section>
        </div>

        <div class="actions">
          <el-button
            v-if="officialUrl"
            tag="a"
            :href="officialUrl"
            target="_blank"
            rel="noopener noreferrer"
            type="primary"
            :icon="Link"
          >
            访问官网
          </el-button>
          <el-button
            v-if="signupHref"
            tag="a"
            :href="signupHref"
            target="_blank"
            rel="noopener noreferrer"
            type="success"
            :icon="Edit"
          >
            立即报名
          </el-button>
          <el-button
            :type="favorited ? 'warning' : 'default'"
            :icon="favorited ? StarFilled : Star"
            @click="toggleFavorite"
          >
            {{ favorited ? '已收藏' : '收藏' }}
          </el-button>
          <el-button :icon="Back" @click="goBack">返回列表</el-button>
        </div>
      </template>

      <el-empty v-else description="赛事不存在或已下线">
        <el-button type="primary" @click="goBack">返回首页</el-button>
      </el-empty>
    </main>

    <StudentAuthDialog v-model="loginVisible" @success="onLoginSuccess" />

    <AppFooter />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Clock, Back, Link, Edit, Star, StarFilled } from '@element-plus/icons-vue'
import AppHeader from '@/components/common/AppHeader.vue'
import AppFooter from '@/components/common/AppFooter.vue'
import StudentAuthDialog from '@/components/common/StudentAuthDialog.vue'
import { getPublicCompetitionDetail, reportCompetitionView } from '@/api/competition'
import { useStudentAuth } from '@/store/studentAuth'
import { isFavorited, addFavorite, removeFavorite } from '@/api/student'
import {
  levelMap,
  levelColors,
  categoryMap,
  organizerTypeMap,
  statusMap,
  statusColors,
  isUrgent,
  isExpired,
  formatDateRange
} from '@/utils/contest'

const route = useRoute()
const router = useRouter()
const auth = useStudentAuth()

const competition = ref(null)
const loading = ref(true)

const loginVisible = ref(false)
const pendingAction = ref('')
const favorited = ref(false)

const deadlineText = computed(() => {
  const d = competition.value?.deadline
  if (!d) return '截止日期待定'
  if (isExpired(d)) return `已截止 · ${d}`
  return `报名截止：${d}`
})

const deadlineClass = computed(() => {
  const d = competition.value?.deadline
  if (isExpired(d)) return 'expired'
  if (isUrgent(d)) return 'urgent'
  return ''
})

const signupRange = computed(() =>
  formatDateRange(competition.value?.signupStart, competition.value?.deadline)
)

const contestRange = computed(() =>
  formatDateRange(competition.value?.contestStart, competition.value?.contestEnd)
)

const officialUrl = computed(() => competition.value?.officialUrl || '')
const signupHref = computed(
  () => competition.value?.signupUrl || competition.value?.officialUrl || ''
)

async function fetchDetail() {
  loading.value = true
  try {
    const res = await getPublicCompetitionDetail(route.params.id)
    competition.value = res.data
    reportView()
  } catch {
    competition.value = null
  } finally {
    loading.value = false
  }
}

async function reportView() {
  try {
    const res = await reportCompetitionView(competition.value.id)
    if (res.data && competition.value) {
      competition.value.viewCount = (competition.value.viewCount ?? 0) + 1
    }
  } catch {
    // 浏览计数失败不影响详情展示
  }
}

function goBack() {
  router.push('/')
}

async function loadUserState() {
  if (!auth.isLoggedIn || !competition.value) {
    favorited.value = false
    return
  }
  try {
    const res = await isFavorited(competition.value.id)
    favorited.value = Boolean(res.data?.favorited)
  } catch {
    // 拦截器已提示
  }
}

async function toggleFavorite() {
  if (!auth.isLoggedIn) {
    pendingAction.value = 'favorite'
    loginVisible.value = true
    return
  }
  try {
    if (favorited.value) {
      await removeFavorite(competition.value.id)
      favorited.value = false
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite(competition.value.id)
      favorited.value = true
      ElMessage.success('已收藏')
    }
  } catch {
    // 拦截器已提示
  }
}

async function onLoginSuccess() {
  await loadUserState()
  const action = pendingAction.value
  pendingAction.value = ''
  if (action === 'favorite') {
    await toggleFavorite()
  }
}

watch(
  () => auth.isLoggedIn,
  () => loadUserState()
)

onMounted(async () => {
  await fetchDetail()
  await loadUserState()
})
</script>

<style scoped>
.detail-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.page-container {
  flex: 1;
  width: 100%;
}

.breadcrumb {
  margin-bottom: 20px;
}

.detail-card {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 28px;
}

.title {
  margin: 0 0 16px;
  font-size: 24px;
  line-height: 1.4;
}

.info-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.deadline {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--color-text-regular);
  font-size: 14px;
}

.deadline.urgent {
  color: var(--color-urgent);
  font-weight: 600;
}

.deadline.expired {
  color: var(--color-expired);
}

.meta-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px 24px;
  margin: 20px 0 4px;
  padding: 16px;
  background: var(--color-bg-page);
  border-radius: 8px;
}

.meta-item {
  display: flex;
  gap: 8px;
  font-size: 14px;
  line-height: 1.6;
}

.meta-label {
  flex-shrink: 0;
  color: var(--color-text-secondary);
}

.meta-value {
  color: var(--color-text-main);
  word-break: break-word;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.section {
  margin-bottom: 20px;
}

.section-title {
  margin: 0 0 8px;
  font-size: 17px;
  padding-left: 10px;
  border-left: 4px solid var(--color-primary);
  line-height: 1.4;
}

.section-content {
  margin: 0;
  color: var(--color-text-regular);
  white-space: pre-wrap;
  word-break: break-word;
}

.actions {
  margin-top: 24px;
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
}

@media (max-width: 575px) {
  .detail-card {
    padding: 18px;
  }

  .title {
    font-size: 20px;
  }

  .meta-grid {
    grid-template-columns: 1fr;
  }
}
</style>
