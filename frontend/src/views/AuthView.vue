<template>
  <div class="auth-shell">
    <!-- Silver-white discrete wavy particle field at bottom -->
    <canvas ref="particleCanvas" class="particle-canvas"></canvas>

    <div class="auth-vertical">
      <header class="brand-header">
        <div class="brand-logo">医</div>
        <h1 class="brand-title">智配医 ZhiPeiYi</h1>
      </header>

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
            <input
              v-model.trim="regForm.username"
              type="text"
              placeholder="请输入 3-20 位字母、数字或下划线"
              maxlength="20"
              required
            />
            <div class="rule-hints">
              <span :class="['rule-item', { ok: usernameValid }]">
                {{ usernameValid ? '✓' : '○' }} 3-20 位（支持字母、数字、下划线）
              </span>
            </div>
          </div>

          <div class="field">
            <label>登录密码 *</label>
            <input
              v-model="regForm.password"
              type="password"
              inputmode="numeric"
              placeholder="请输入至少 6 位纯数字（如 123456）"
              maxlength="20"
              required
            />
            <div class="rule-hints">
              <span :class="['rule-item', { ok: passwordLengthOk }]">
                {{ passwordLengthOk ? '✓' : '○' }} 长度 6-20 位
              </span>
              <span :class="['rule-item', { ok: passwordDigitsOnly }]">
                {{ passwordDigitsOnly ? '✓' : '○' }} 至少 6 位纯数字
              </span>
            </div>
          </div>

          <div class="field">
            <label>确认密码 *</label>
            <input
              v-model="regForm.confirmPassword"
              type="password"
              inputmode="numeric"
              placeholder="请再次输入相同的数字密码"
              maxlength="20"
              required
            />
            <div v-if="regForm.confirmPassword" class="rule-hints">
              <span :class="['rule-item', passwordMatch ? 'ok' : 'bad']">
                {{ passwordMatch ? '✓ 两次密码输入一致' : '✕ 两次密码输入不一致' }}
              </span>
            </div>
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
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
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

// Live registration input rule checks
const usernameValid = computed(() => /^[a-zA-Z0-9_]{3,20}$/.test(regForm.username))
const passwordLengthOk = computed(() => regForm.password.length >= 6 && regForm.password.length <= 20)
const passwordDigitsOnly = computed(() => /^\d{6,20}$/.test(regForm.password))
const passwordMatch = computed(() => regForm.password.length > 0 && regForm.password === regForm.confirmPassword)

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
  if (!usernameValid.value) {
    errorMsg.value = '用户名需为 3-20 位字母、数字或下划线'
    return
  }
  if (!passwordDigitsOnly.value) {
    errorMsg.value = '登录密码需为至少 6 位纯数字（6-20 位）'
    return
  }
  if (!passwordMatch.value) {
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

// === Silver-White Discrete Wavy Particle Field (NO connecting lines) ===
let rafId = null
let resizeHandler = null

function initParticleWave() {
  const canvas = particleCanvas.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')

  let width = 0
  let height = 0

  const COLS = 54
  const ROWS = 16

  const resize = () => {
    const dpr = Math.min(window.devicePixelRatio || 1, 2)
    width = window.innerWidth
    height = window.innerHeight
    canvas.width = Math.floor(width * dpr)
    canvas.height = Math.floor(height * dpr)
    canvas.style.width = `${width}px`
    canvas.style.height = `${height}px`
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  }

  resize()
  resizeHandler = resize
  window.addEventListener('resize', resize)

  let t = 0
  const render = () => {
    t += 0.022
    ctx.clearRect(0, 0, width, height)

    // Render discrete individual silver-white particles arranged in an undulating 3D-like wave surface at the bottom
    const fov = 420
    const centerX = width * 0.5
    const horizonY = height * 0.66 + 40
    const spacingX = Math.max(26, width / 26)
    const spacingZ = 34

    for (let row = ROWS - 1; row >= 0; row--) {
      // Depth from near (row = 0) to far (row = ROWS - 1)
      const z = 140 + row * spacingZ
      const scale = fov / (fov + z)

      for (let col = 0; col < COLS; col++) {
        const offsetCol = col - (COLS - 1) / 2
        const worldX = offsetCol * spacingX

        // Smooth rolling double-sine wave elevation
        const wave =
          Math.sin(col * 0.28 + t) * 28 +
          Math.cos(row * 0.42 - t * 0.85) * 20 +
          Math.sin((col + row) * 0.18 + t * 0.6) * 12

        const worldY = 125 + wave
        const screenX = centerX + worldX * scale
        const screenY = horizonY + worldY * scale

        if (screenX < -20 || screenX > width + 20 || screenY < height * 0.45 || screenY > height + 20) {
          continue
        }

        // Individual discrete silver-white dot size & alpha based on depth & crest height
        const depthFade = 1 - row / (ROWS + 1.5)
        const crestBoost = (wave + 60) / 120 // 0..1 brighter on wave crests
        const radius = Math.max(0.95, (1.75 + crestBoost * 1.35) * scale * 1.45)
        const alpha = Math.min(0.95, (0.22 + depthFade * 0.55 + crestBoost * 0.22))

        // Soft silvery halo around each individual dot
        ctx.beginPath()
        ctx.arc(screenX, screenY, radius * 2.1, 0, Math.PI * 2)
        ctx.fillStyle = `rgba(226, 232, 240, ${alpha * 0.18})`
        ctx.fill()

        // Crisp silver-white particle core (no connecting lines!)
        ctx.beginPath()
        ctx.arc(screenX, screenY, radius, 0, Math.PI * 2)
        ctx.fillStyle = `rgba(241, 245, 249, ${alpha})`
        ctx.fill()
      }
    }

    rafId = requestAnimationFrame(render)
  }

  render()
}

onMounted(() => {
  initParticleWave()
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
  padding: 28px 20px 80px;
  overflow: hidden;
  background: radial-gradient(circle at 50% 25%, #13233b 0%, #0b1324 62%, #070d19 100%);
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
  background: linear-gradient(135deg, rgba(20, 184, 166, 0.28), rgba(226, 232, 240, 0.2));
  border: 1px solid rgba(226, 232, 240, 0.42);
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.4);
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
  text-shadow: 0 4px 20px rgba(226, 232, 240, 0.25);
}

.form-card {
  width: 100%;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(18px);
  border-radius: 22px;
  padding: 30px 28px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.35);
  border: 1px solid rgba(255, 255, 255, 0.65);
}

.mode-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  background: #f1f5f9;
  padding: 5px;
  border-radius: 12px;
  margin-bottom: 20px;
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
  margin-bottom: 14px;
  border: 1px solid #fecaca;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 15px;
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

.rule-hints {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  margin-top: 2px;
}

.rule-item {
  font-size: 11.5px;
  color: #64748b;
  font-weight: 600;
  transition: color 0.15s;
}

.rule-item.ok {
  color: #059669;
}

.rule-item.bad {
  color: #dc2626;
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
