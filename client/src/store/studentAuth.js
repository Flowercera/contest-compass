import { defineStore } from 'pinia'
import { loginStudent, registerStudent } from '@/api/student'

// 与管理员登录态（token/realName/role）完全隔离的独立键
const STORAGE_KEY = 'studentAuth'

export function readStudentSession() {
  try {
    const value = localStorage.getItem(STORAGE_KEY)
    return value ? JSON.parse(value) : null
  } catch {
    localStorage.removeItem(STORAGE_KEY)
    return null
  }
}

export const useStudentAuth = defineStore('studentAuth', {
  state: () => ({
    session: readStudentSession()
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.session?.token && state.session?.user),
    token: (state) => state.session?.token ?? null,
    user: (state) => state.session?.user ?? null,
    userId: (state) => state.session?.user?.id ?? null,
    displayName: (state) =>
      state.session?.user?.nickname || state.session?.user?.email || '学生'
  },
  actions: {
    async login(form) {
      const res = await loginStudent(form)
      this.setSession(res.data)
    },
    async register(form) {
      const res = await registerStudent(form)
      this.setSession(res.data)
    },
    setSession(data) {
      this.session = { token: data.token, user: data.user }
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.session))
    },
    updateUser(partial) {
      if (!this.session) return
      this.session = {
        ...this.session,
        user: { ...this.session.user, ...partial }
      }
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.session))
    },
    logout() {
      this.session = null
      localStorage.removeItem(STORAGE_KEY)
    }
  }
})
