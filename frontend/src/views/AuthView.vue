<template>
  <div class="auth-shell">
    <!-- Dynamic flowing particle stream at bottom background -->
    <canvas ref="particleCanvas" class="particle-canvas"></canvas>

    <div class="auth-vertical">
      <!-- Top Title Only -->
      <header class="brand-header">
        <div class="brand-logo">医</div>
        <h1 class="brand-title">智配医 ZhiPeiYi</h1>
      </header>

      <!-- Bottom Form Card -->
      <main class="form-card">
        <div class="mode-tabs">
          <button :class="['tab-btn', { active: mode === 'login' }]" @click="switchMode('login')">账号登录</button>
          <button :class="['tab-btn', { active: mode === 'register' }]" @click="switchMode('register')">新用户注册</button>
        </div>

        <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

        <form v-if="mode === 'login'" @submit.prevent="handleLogin" class="auth-form">
          <div class="field">
            <label>用户名</label>
            <input v-model.trim="loginForm.username" type="text" placeholder="请输入用户名（如 demo）" required />
          </div>
          <div class="field">
            <label>密码</label>
            <input v-model="loginForm.password" type="password" placeholder="请输入登录密码" required />
          </div>

          <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
            {{ loading ? '登录中...' : '登录' }}
          </button>

          <div class="demo-box">
            <span>快速体验演示账号</span>
            <button type="button" class="demo-link" @click="fillDemo">填充 demo / 123456</button>
          </div>
        </form>

        <form v-else @submit.prevent="handleRegister" class="auth-form">
          <div class="field">
            <label>用户名 *</label>
            <input v-model.trim="regForm.username" type="text" placeholder="3-32位字母或数字" required />
          </div>
          <div class="field">
            <label>登录密码 *</label>
            <input v-model="regForm.password" type="password" placeholder="至少6位密码" required />
          </div>
          <div class="field">
            <label>确认密码 *</label>
            <input v-model="regForm.confirmPassword" type="password" placeholder="请再次输入密码" required />
          </div>

          <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
            {{ loading ? '注册中...' : '注册并进入系统' }}
          </button>
        </form>
      </main>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const mode = ref('login')
const loading = ref(false)
const errorMsg = ref('')
const particleCanvas = ref(null)

const loginForm = reactive({
  username: '',
  password: ''
})

const regForm = reactive({
  username: '',
  password: '',
  confirmPassword: ''
})

function switchMode(m) {
  mode.value = m
  errorMsg.value = ''
}

function fillDemo() {
  loginForm.username = 'demo'
  loginForm.password = '123456'
}

async function handleLogin() {
  errorMsg.value = ''
  loading.value = true
  try {
    await authStore.login(loginForm.username, loginForm.password)
    router.push('/')
  } catch (err) {
    errorMsg.value = err.message
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  errorMsg.value = ''
  if (regForm.password !== regForm.confirmPassword) {
    errorMsg.value = '两次输入的密码不一致'
    return
  }
  loading.value = true
  try {
    await authStore.register({
      username: regForm.username,
      password: regForm.password
    })
    router.push('/')
  } catch (err) {
    errorMsg.value = err.message
  } finally {
    loading.value = false
  }
}

// === Bottom Flowing Particle Stream Effect ===
let rafId = null
let resizeHandler = null

function initParticleStream() {
  const canvas = particleCanvas.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')

  let width = 0
  let height = 0
  let particles = []

  const resize = () => {
    const dpr = Math.min(window.devicePixelRatio || 1, 2)
    width = window.innerWidth
    height = window.innerHeight
    canvas.width = Math.floor(width * dpr)
    canvas.height = Math.floor(height * dpr)
    canvas.style.width = `${width}px`
    canvas.style.height = `${height}px`
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)

    const count = Math.max(95, Math.min(180, Math.floor(width / 9)))
    particles = Array.from({ length: count }, (_, i) => ({
      x: Math.random() * width,
      baseY: height * (0.62 + Math.random() * 0.36),
      speedX: 0.45 + Math.random() * 1.05,
      amp: 14 + Math.random() * 34,
      freq: 0.003 + Math.random() * 0.0045,
      phase: Math.random() * Math.PI * 2,
      size: 1.5 + Math.random() * 2.8,
      alpha: 0.28 + Math.random() * 0.62,
      hue: i % 3 === 0 ? '56, 189, 248' : i % 3 === 1 ? '20, 184, 166' : '94, 234, 212'
    }))
  }

  resize()
  resizeHandler = resize
  window.addEventListener('resize', resize)

  let t = 0
  const render = () => {
    t += 0.016
    ctx.clearRect(0, 0, width, height)

    // Soft glowing mist at bottom horizon
    const glowGrad = ctx.createLinearGradient(0, height * 0.55, 0, height)
    glowGrad.addColorStop(0, 'rgba(13, 148, 136, 0)')
    glowGrad.addColorStop(0.55, 'rgba(13, 148, 136, 0.12)')
    glowGrad.addColorStop(1, 'rgba(2, 132, 199, 0.24)')
    ctx.fillStyle = glowGrad
    ctx.fillRect(0, height * 0.55, width, height * 0.45)

    // Flowing wave stream ribbons
    for (let w = 0; w < 3; w++) {
      ctx.beginPath()
      const baseH = height * (0.74 + w * 0.075)
      for (let x = 0; x <= width; x += 18) {
        const y =
          baseH +
          Math.sin(x * (0.0032 + w * 0.001) + t * (1.1 + w * 0.35) + w * 1.4) * (24 - w * 4) +
          Math.cos(x * 0.006 - t * 0.8) * 10
        if (x === 0) ctx.moveTo(x, y)
        else ctx.lineTo(x, y)
      }
      ctx.strokeStyle =
        w === 0
          ? 'rgba(94, 234, 212, 0.28)'
          : w === 1
            ? 'rgba(56, 189, 248, 0.24)'
            : 'rgba(13, 148, 136, 0.22)'
      ctx.lineWidth = 1.6
      ctx.stroke()
    }

    // Update & draw flowing particles
    for (let i = 0; i < particles.length; i++) {
      const p = particles[i]
      p.x += p.speedX
      if (p.x > width + 20) {
        p.x = -20
        p.baseY = height * (0.62 + Math.random() * 0.36)
      }
      p.y = p.baseY + Math.sin(p.x * p.freq + t * 1.3 + p.phase) * p.amp

      // Subtle glowing halo
      ctx.beginPath()
      ctx.arc(p.x, p.y, p.size * 2.2, 0, Math.PI * 2)
      ctx.fillStyle = `rgba(${p.hue}, ${p.alpha * 0.22})`
      ctx.fill()

      // Crisp particle core
      ctx.beginPath()
      ctx.arc(p.x, p.y, p.size, 0, Math.PI * 2)
      ctx.fillStyle = `rgba(${p.hue}, ${p.alpha})`
      ctx.fill()
    }

    // Delicate flowing filament links between nearby stream particles
    for (let i = 0; i < particles.length; i++) {
      const a = particles[i]
      for (let j = i + 1; j < particles.length; j++) {
        const b = particles[j]
        const dx = a.x - b.x
        if (Math.abs(dx) > 95) continue
        const dy = a.y - b.y
        const dist = Math.hypot(dx, dy)
        if (dist < 95) {
          const lineAlpha = (1 - dist / 95) * 0.22
          ctx.beginPath()
          ctx.moveTo(a.x, a.y)
          ctx.lineTo(b.x, b.y)
          ctx.strokeStyle = `rgba(94, 234, 212, ${lineAlpha})`
          ctx.lineWidth = 0.85
          ctx.stroke()
        }
      }
    }

    rafId = requestAnimationFrame(render)
  }

  render()
}

onMounted(() => {
  initParticleStream()
})

onBeforeUnmount(() => {
  if (rafId) cancelAnimationFrame(rafId)
  if (resizeHandler) window.removeEventListener('resize', resizeHandler)
})
</script>

<style scoped>
.auth-shell {
  position: relative;
  min-height: 100vh;
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 20px 64px;
  overflow: hidden;
  background: linear-gradient(180deg, #0b1324 0%, #0f2438 56%, #0c3547 100%);
}

.particle-canvas {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 1;
}

.auth-vertical {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 440px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 24px;
}

.brand-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  text-align: center;
}

.brand-logo {
  width: 56px;
  height: 56px;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(20, 184, 166, 0.28), rgba(56, 189, 248, 0.25));
  border: 1px solid rgba(94, 234, 212, 0.45);
  box-shadow: 0 12px 30px rgba(13, 148, 136, 0.28);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  font-weight: 900;
  color: #5eead4;
}

.brand-title {
  font-size: 30px;
  font-weight: 900;
  letter-spacing: 1px;
  color: #ffffff;
  text-shadow: 0 4px 20px rgba(13, 148, 136, 0.35);
}

.form-card {
  width: 100%;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(18px);
  border-radius: 22px;
  padding: 32px 30px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.32);
  border: 1px solid rgba(255, 255, 255, 0.6);
}

.mode-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  background: #f1f5f9;
  padding: 5px;
  border-radius: 12px;
  margin-bottom: 22px;
}

.tab-btn {
  padding: 10px;
  border-radius: 8px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 14px;
  font-weight: 700;
}

.tab-btn.active {
  background: #ffffff;
  color: var(--primary-dark);
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.08);
}

.alert-error {
  background: var(--danger-soft);
  color: #b91c1c;
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 13px;
  margin-bottom: 16px;
  border: 1px solid #fecaca;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.field label {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--text-secondary);
}

.field input {
  width: 100%;
  padding: 11px 13px;
  border: 1px solid var(--border-strong);
  border-radius: 10px;
  font-size: 14px;
  background: #f8fafc;
  transition: border-color 0.15s, background 0.15s;
}

.field input:focus {
  border-color: var(--primary);
  background: #ffffff;
  box-shadow: 0 0 0 3px rgba(13, 148, 136, 0.14);
}

.submit-btn {
  width: 100%;
  padding: 12px;
  font-size: 15px;
  margin-top: 4px;
}

.demo-box {
  margin-top: 6px;
  padding: 10px 13px;
  background: #f0fdfa;
  border: 1px dashed #5eead4;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12.5px;
  color: #0f766e;
}

.demo-link {
  background: none;
  color: #0284c7;
  font-weight: 700;
  font-size: 12.5px;
  text-decoration: underline;
}
</style>
