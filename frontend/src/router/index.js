import { createRouter, createWebHistory } from 'vue-router'
import AuthView from '../views/AuthView.vue'
import WorkspaceView from '../views/WorkspaceView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/auth', name: 'auth', component: AuthView },
    { path: '/', name: 'workspace', component: WorkspaceView, meta: { requiresAuth: true } }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('zpy_token')
  if (to.meta.requiresAuth && !token) {
    return '/auth'
  }
  if (to.path === '/auth' && token) {
    return '/'
  }
})

export default router
