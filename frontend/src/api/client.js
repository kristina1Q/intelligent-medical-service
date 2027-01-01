import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 60000
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('zpy_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return payload
  },
  (error) => {
    if (error.response?.status === 401 || error.response?.status === 403) {
      localStorage.removeItem('zpy_token')
      localStorage.removeItem('zpy_user')
      if (window.location.pathname !== '/auth') {
        window.location.href = '/auth'
      }
    }
    const msg = error.response?.data?.message || error.message || '网络请求失败'
    return Promise.reject(new Error(msg))
  }
)

export default api
