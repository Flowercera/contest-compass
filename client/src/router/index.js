import { createRouter, createWebHistory } from 'vue-router'
import { readStudentSession } from '@/store/studentAuth'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/public/HomePage.vue'),
    meta: { title: '赛事门户' }
  },
  {
    path: '/detail/:id',
    name: 'Detail',
    component: () => import('@/views/public/CompetitionDetail.vue'),
    meta: { title: '赛事详情' }
  },
  {
    path: '/timeline',
    name: 'Timeline',
    component: () => import('@/views/public/TimelinePage.vue'),
    meta: { title: '时间线' }
  },
  {
    path: '/changelog',
    name: 'Changelog',
    component: () => import('@/views/public/ChangelogPage.vue'),
    meta: { title: '更新日志' }
  },
  {
    path: '/my',
    name: 'My',
    component: () => import('@/views/public/MyPage.vue'),
    meta: { title: '我的', requiresStudent: true }
  },
  {
    path: '/assistant',
    name: 'Assistant',
    component: () => import('@/views/assistant/AssistantPage.vue'),
    meta: { title: 'AI 赛事顾问' }
  },
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('@/views/admin/AdminLogin.vue'),
    meta: { title: '管理登录' }
  },
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      { path: '', redirect: '/admin/competitions' },
      {
        path: 'competitions',
        name: 'CompetitionList',
        component: () => import('@/views/admin/CompetitionList.vue'),
        meta: { title: '赛事管理' }
      },
      {
        path: 'competitions/new',
        name: 'CompetitionNew',
        component: () => import('@/views/admin/CompetitionForm.vue'),
        meta: { title: '新建赛事' }
      },
      {
        path: 'competitions/:id/edit',
        name: 'CompetitionEdit',
        component: () => import('@/views/admin/CompetitionForm.vue'),
        meta: { title: '编辑赛事' }
      },
      {
        path: 'errors',
        name: 'ErrorLogList',
        component: () => import('@/views/admin/ErrorLogList.vue'),
        meta: { title: '报错日志' }
      },
      {
        path: 'users',
        name: 'StudentList',
        component: () => import('@/views/admin/StudentList.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'changelogs',
        name: 'ChangelogListAdmin',
        component: () => import('@/views/admin/ChangelogList.vue'),
        meta: { title: '更新日志' }
      },
      {
        path: 'changelogs/new',
        name: 'ChangelogNew',
        component: () => import('@/views/admin/ChangelogForm.vue'),
        meta: { title: '新建更新日志' }
      },
      {
        path: 'changelogs/:id/edit',
        name: 'ChangelogEdit',
        component: () => import('@/views/admin/ChangelogForm.vue'),
        meta: { title: '编辑更新日志' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - 学科竞赛门户` : '学科竞赛门户'
  if (to.meta.requiresAuth && !localStorage.getItem('token')) {
    return { path: '/admin/login' }
  }
  if (to.meta.requiresStudent && !readStudentSession()?.token) {
    return { path: '/', query: { login: 'student', redirect: to.fullPath } }
  }
})

export default router
