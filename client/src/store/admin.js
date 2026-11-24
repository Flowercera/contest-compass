import { defineStore } from 'pinia'

export const useAdminStore = defineStore('admin', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    realName: localStorage.getItem('realName') || '',
    role: localStorage.getItem('role') !== null ? Number(localStorage.getItem('role')) : null
  }),
  actions: {
    setToken(token) {
      this.token = token
      localStorage.setItem('token', token)
    },
    setRealName(name) {
      this.realName = name
      localStorage.setItem('realName', name)
    },
    setRole(role) {
      this.role = role
      localStorage.setItem('role', role)
    },
    logout() {
      this.token = ''
      this.realName = ''
      this.role = null
      localStorage.removeItem('token')
      localStorage.removeItem('realName')
      localStorage.removeItem('role')
    }
  },
  getters: {
    isLoggedIn: (state) => !!state.token
  }
})
