import { defineStore } from 'pinia'
import api from '../api/client'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('zpy_token') || '',
    user: JSON.parse(localStorage.getItem('zpy_user') || 'null')
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    isProfileComplete: (state) => {
      const u = state.user
      if (!u) return false
      if (typeof u.profileCompleted === 'boolean') return u.profileCompleted
      return Boolean(
        u.realName &&
          u.realName.trim() &&
          u.phone &&
          u.phone.trim() &&
          u.gender &&
          u.gender.trim() &&
          u.gender !== '未知' &&
          u.age &&
          Number(u.age) > 0
      )
    }
  },
  actions: {
    setSession(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem('zpy_token', token)
      localStorage.setItem('zpy_user', JSON.stringify(user))
    },
    setUser(user) {
      this.user = user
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
      this.setUser(res.data)
      return res.data
    },
    async updateProfile(payload) {
      const res = await api.put('/auth/profile', payload)
      this.setUser(res.data)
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
