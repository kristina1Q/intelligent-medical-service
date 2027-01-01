import { defineStore } from 'pinia'
import api from '../api/client'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('zpy_token') || '',
    user: JSON.parse(localStorage.getItem('zpy_user') || 'null')
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token)
  },
  actions: {
    setSession(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem('zpy_token', token)
      localStorage.setItem('zpy_user', JSON.stringify(user))
    },
    async login(username, password) {
      const res = await api.post('/auth/login', { username, password })
      this.setSession(res.data.token, res.data.user)
      return res.data
    },
    async register(payload) {
      const res = await api.post('/auth/register', payload)
      this.setSession(res.data.token, res.data.user)
      return res.data
    },
    async fetchMe() {
      if (!this.token) return null
      const res = await api.get('/auth/me')
      this.user = res.data
      localStorage.setItem('zpy_user', JSON.stringify(res.data))
      return res.data
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('zpy_token')
      localStorage.removeItem('zpy_user')
    }
  }
})
