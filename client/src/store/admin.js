import { defineStore } from 'pinia'

export const useAdminStore = defineStore('admin', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    realName: localStorage.getItem('realName') || ''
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
    logout() {
      this.token = ''
      this.realName = ''
      localStorage.removeItem('token')
      localStorage.removeItem('realName')
    }
  },
  getters: {
    isLoggedIn: (state) => !!state.token
  }
})
