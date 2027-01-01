<template>
  <div class="auth-shell">
    <!-- Slow Cinematic Rain & Puddle Ripple Canvas -->
    <canvas ref="rainCanvas" class="rain-canvas"></canvas>

    <!-- Login/Register Complete Transition: Hide form & title, keep rain background, spin colorful accelerating arc -->
    <transition name="auth-out">
      <div v-if="!enteringSystem" class="auth-vertical">
        <header class="brand-header">
          <div class="brand-logo">医</div>
          <h1 class="brand-title">智配医 ZhiPeiYi</h1>
        </header>

        <main class="form-card">
        <div class="mode-tabs">
          <div class="tab-slider" :class="{ right: mode === 'register' }"></div>
          <button type="button" :class="['tab-btn', { active: mode === 'login' }]" @click="switchMode('login')">账号登录</button>
          <button type="button" :class="['tab-btn', { active: mode === 'register' }]" @click="switchMode('register')">新用户注册</button>
        </div>

        <div v-if="errorMsg" class="alert-error">{{ errorMsg }}</div>

        <div class="form-stage" :style="stageStyle">
          <transition
            :name="slideDir"
            mode="out-in"
            @before-leave="onBeforeLeave"
            @enter="onEnter"
            @after-enter="onAfterEnter"
          >
            <form v-if="mode === 'login'" key="login" @submit.prevent="handleLogin" class="auth-form">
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

            <form v-else key="register" @submit.prevent="handleRegister" class="auth-form">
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
          </transition>
        </div>
        </main>
      </div>
    </transition>

    <!-- Center Accelerating Colorful Arc Loader -->
    <transition name="loader-in">
      <div v-if="enteringSystem" class="enter-loader-overlay">
        <canvas ref="spinnerCanvas" class="spinner-canvas" width="220" height="220"></canvas>
        <div class="enter-text">正在进入智配医...</div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const mode = ref('login')
const slideDir = ref('slide-left')
const stageHeight = ref(null)
const loading = ref(false)
const enteringSystem = ref(false)
const errorMsg = ref('')
const rainCanvas = ref(null)
const spinnerCanvas = ref(null)

const stageStyle = computed(() =>
  stageHeight.value !== null ? { height: `${stageHeight.value}px` } : {}
)

const loginForm = reactive({
  username: '',
  password: ''
})

const regForm = reactive({
  username: '',
  password: '',
  confirmPassword: ''
})

const usernameValid = computed(() => /^[a-zA-Z0-9_]{3,20}$/.test(regForm.username))
const passwordLengthOk = computed(() => regForm.password.length >= 6 && regForm.password.length <= 20)
const passwordDigitsOnly = computed(() => /^\d{6,20}$/.test(regForm.password))
const passwordMatch = computed(() => regForm.password.length > 0 && regForm.password === regForm.confirmPassword)

function switchMode(m) {
  if (mode.value === m) return
  slideDir.value = m === 'register' ? 'slide-left' : 'slide-right'
  mode.value = m
  errorMsg.value = ''
}

function onBeforeLeave(el) {
  stageHeight.value = el.offsetHeight
}

function onEnter(el) {
  requestAnimationFrame(() => {
    stageHeight.value = el.scrollHeight
  })
}

function onAfterEnter() {
  stageHeight.value = null
}

function fillDemo() {
  loginForm.username = 'demo'
  loginForm.password = '123456'
}

let spinnerRafId = null
let navTimerId = null

async function playEnterTransitionAndNavigate() {
  enteringSystem.value = true
  await nextTick()
  startColorfulAcceleratingSpinner()
  navTimerId = setTimeout(() => {
    router.push('/')
  }, 1500)
}

function startColorfulAcceleratingSpinner() {
  const canvas = spinnerCanvas.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  const size = 180
  canvas.width = size * dpr
  canvas.height = size * dpr
  canvas.style.width = `${size}px`
  canvas.style.height = `${size}px`
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)

  const cx = size / 2
  const cy = size / 2
  const radius = 56
  const startTime = performance.now()
  let headAngle = -Math.PI / 2

  // Color palette cycling along the arc
  const palette = [
    [34, 211, 238],  // cyan
    [52, 211, 153],  // emerald
    [251, 191, 36],  // amber gold
    [244, 114, 182], // rose pink
    [167, 139, 250], // violet
    [56, 189, 248]   // sky blue
  ]

  const sampleColor = (u) => {
    const wrapped = ((u % 1) + 1) % 1
    const scaled = wrapped * palette.length
    const i0 = Math.floor(scaled) % palette.length
    const i1 = (i0 + 1) % palette.length
    const f = scaled - Math.floor(scaled)
    const c0 = palette[i0]
    const c1 = palette[i1]
    const r = Math.round(c0[0] + (c1[0] - c0[0]) * f)
    const g = Math.round(c0[1] + (c1[1] - c0[1]) * f)
    const b = Math.round(c0[2] + (c1[2] - c0[2]) * f)
    return `${r}, ${g}, ${b}`
  }

  let prevTime = startTime
  const draw = (now) => {
    const dt = Math.min(0.05, (now - prevTime) / 1000)
    prevTime = now
    const elapsed = (now - startTime) / 1000

    ctx.clearRect(0, 0, size, size)

    // Subtle frosted track ring
    ctx.beginPath()
    ctx.arc(cx, cy, radius, 0, Math.PI * 2)
    ctx.strokeStyle = 'rgba(255, 255, 255, 0.14)'
    ctx.lineWidth = 6
    ctx.stroke()

    // Within each single turn (0..1), speed gradually accelerates (ease-in), plus gentle overall momentum boost
    const turnPhase = (((headAngle + Math.PI / 2) % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2) / (Math.PI * 2)
    const inTurnAccel = Math.pow(turnPhase, 1.55)
    const angularSpeed = 2.6 + inTurnAccel * 9.8 + Math.min(elapsed * 1.4, 2.2) // rad/s

    headAngle += angularSpeed * dt

    // Arc length dynamically varies directly with current speed
    const speedRatio = Math.min(1, Math.max(0, (angularSpeed - 2.6) / 11.5))
    const arcLen = 0.55 + speedRatio * 3.65
    const segments = 56
    const colorShift = elapsed * 0.65

    ctx.lineCap = 'round'
    for (let s = 0; s < segments; s++) {
      const f0 = s / segments
      const f1 = (s + 1) / segments
      const a0 = headAngle - arcLen * (1 - f0)
      const a1 = headAngle - arcLen * (1 - f1)
      const rgb = sampleColor(colorShift + f0 * 0.85)
      const alpha = 0.12 + Math.pow(f1, 1.5) * 0.88
      const width = 4.2 + f1 * 4.4

      ctx.beginPath()
      ctx.arc(cx, cy, radius, a0, a1)
      ctx.strokeStyle = `rgba(${rgb}, ${alpha})`
      ctx.lineWidth = width
      ctx.stroke()
    }

    // Luminous leading spark at head of arc
    const tipX = cx + Math.cos(headAngle) * radius
    const tipY = cy + Math.sin(headAngle) * radius
    const tipRgb = sampleColor(colorShift + 0.85)
    const glow = ctx.createRadialGradient(tipX, tipY, 1, tipX, tipY, 16)
    glow.addColorStop(0, 'rgba(255, 255, 255, 0.98)')
    glow.addColorStop(0.4, `rgba(${tipRgb}, 0.72)`)
    glow.addColorStop(1, `rgba(${tipRgb}, 0)`)
    ctx.beginPath()
    ctx.arc(tipX, tipY, 16, 0, Math.PI * 2)
    ctx.fillStyle = glow
    ctx.fill()

    spinnerRafId = requestAnimationFrame(draw)
  }

  spinnerRafId = requestAnimationFrame(draw)
}

async function handleLogin() {
  errorMsg.value = ''
  loading.value = true
  try {
    await authStore.login(loginForm.username, loginForm.password)
    playEnterTransitionAndNavigate()
  } catch (err) {
    errorMsg.value = err.message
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
    playEnterTransitionAndNavigate()
  } catch (err) {
    errorMsg.value = err.message
    loading.value = false
  }
}

// === Gentle Slow-Motion Rain Streaks + Elliptical Water Ripples + Soft Splashes ===
let rafId = null
let resizeHandler = null

function initRainEffect() {
  const canvas = rainCanvas.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')

  let width = 0
  let height = 0
  let drops = []
  let ripples = []
  let splashes = []

  const createDrop = (randomY = false) => {
    const layer = Math.random()
    const isNear = layer > 0.72
    const speedY = 2.6 + layer * 4.2
    const length = 16 + layer * 36
    const targetY = height * (0.44 + Math.random() * 0.54)
    return {
      x: Math.random() * (width + 120) - 60,
      y: randomY ? Math.random() * height : -length - Math.random() * 140,
      vx: -0.18 - layer * 0.28,
      vy: speedY,
      len: length,
      width: isNear ? 1.3 : 0.7 + layer * 0.42,
      alpha: 0.16 + layer * 0.46,
      layer,
      targetY,
      warmTint: Math.random() > 0.72
    }
  }

  const spawnRipple = (x, y, layer, warmTint) => {
    if (ripples.length > 44) return
    ripples.push({
      x,
      y,
      radius: 1.5,
      maxRadius: 16 + layer * 32 + Math.random() * 16,
      speed: 0.24 + layer * 0.24,
      alpha: 0.34 + layer * 0.3,
      warmTint,
      rings: layer > 0.55 ? 2 : 1
    })
  }

  const spawnSplash = (x, y, warmTint) => {
    if (splashes.length > 55) return
    const count = 2 + Math.floor(Math.random() * 2)
    for (let i = 0; i < count; i++) {
      splashes.push({
        x,
        y,
        vx: (Math.random() - 0.5) * 1.8,
        vy: -(0.9 + Math.random() * 1.5),
        alpha: 0.58 + Math.random() * 0.28,
        size: 0.9 + Math.random() * 1.2,
        warmTint
      })
    }
  }

  const resize = () => {
    const dpr = Math.min(window.devicePixelRatio || 1, 2)
    width = window.innerWidth
    height = window.innerHeight
    canvas.width = Math.floor(width * dpr)
    canvas.height = Math.floor(height * dpr)
    canvas.style.width = `${width}px`
    canvas.style.height = `${height}px`
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)

    const dropCount = Math.max(115, Math.min(200, Math.floor(width / 7.5)))
    drops = Array.from({ length: dropCount }, () => createDrop(true))
  }

  resize()
  resizeHandler = resize
  window.addEventListener('resize', resize)

  const render = () => {
    ctx.clearRect(0, 0, width, height)

    for (let i = ripples.length - 1; i >= 0; i--) {
      const r = ripples[i]
      r.radius += r.speed
      const progress = r.radius / r.maxRadius
      const fade = (1 - progress) * r.alpha

      if (progress >= 1 || fade <= 0.01) {
        ripples.splice(i, 1)
        continue
      }

      const color = r.warmTint ? `rgba(255, 224, 168, ${fade})` : `rgba(219, 234, 254, ${fade})`
      ctx.save()
      ctx.strokeStyle = color
      ctx.lineWidth = Math.max(0.6, (1 - progress) * 1.35)
      ctx.beginPath()
      ctx.ellipse(r.x, r.y, r.radius, r.radius * 0.34, 0, 0, Math.PI * 2)
      ctx.stroke()

      if (r.rings === 2 && r.radius > 7) {
        ctx.strokeStyle = r.warmTint
          ? `rgba(255, 210, 130, ${fade * 0.55})`
          : `rgba(191, 219, 254, ${fade * 0.55})`
        ctx.lineWidth = Math.max(0.5, (1 - progress) * 0.9)
        ctx.beginPath()
        ctx.ellipse(r.x, r.y, r.radius * 0.62, r.radius * 0.62 * 0.34, 0, 0, Math.PI * 2)
        ctx.stroke()
      }
      ctx.restore()
    }

    for (let i = 0; i < drops.length; i++) {
      const d = drops[i]
      d.x += d.vx
      d.y += d.vy

      const tailX = d.x - d.vx * (d.len / d.vy)
      const tailY = d.y - d.len

      const grad = ctx.createLinearGradient(tailX, tailY, d.x, d.y)
      if (d.warmTint) {
        grad.addColorStop(0, 'rgba(255, 240, 210, 0)')
        grad.addColorStop(0.65, `rgba(235, 242, 255, ${d.alpha * 0.65})`)
        grad.addColorStop(1, `rgba(255, 232, 185, ${d.alpha})`)
      } else {
        grad.addColorStop(0, 'rgba(226, 232, 240, 0)')
        grad.addColorStop(0.65, `rgba(203, 225, 255, ${d.alpha * 0.65})`)
        grad.addColorStop(1, `rgba(241, 245, 249, ${d.alpha})`)
      }

      ctx.beginPath()
      ctx.moveTo(tailX, tailY)
      ctx.lineTo(d.x, d.y)
      ctx.strokeStyle = grad
      ctx.lineWidth = d.width
      ctx.lineCap = 'round'
      ctx.stroke()

      if (d.y >= d.targetY) {
        if (d.layer > 0.38 && Math.random() < 0.38) {
          spawnRipple(d.x, d.y, d.layer, d.warmTint)
          if (d.layer > 0.68) {
            spawnSplash(d.x, d.y, d.warmTint)
          }
        }
        drops[i] = createDrop(false)
      } else if (d.y > height + 40) {
        drops[i] = createDrop(false)
      }
    }

    for (let i = splashes.length - 1; i >= 0; i--) {
      const s = splashes[i]
      s.x += s.vx
      s.y += s.vy
      s.vy += 0.075
      s.alpha -= 0.02

      if (s.alpha <= 0.02) {
        splashes.splice(i, 1)
        continue
      }

      ctx.beginPath()
      ctx.arc(s.x, s.y, s.size, 0, Math.PI * 2)
      ctx.fillStyle = s.warmTint
        ? `rgba(255, 232, 185, ${s.alpha})`
        : `rgba(241, 245, 249, ${s.alpha})`
      ctx.fill()
    }

    rafId = requestAnimationFrame(render)
  }

  render()
}

onMounted(() => {
  initRainEffect()
})

onBeforeUnmount(() => {
  if (rafId) cancelAnimationFrame(rafId)
  if (spinnerRafId) cancelAnimationFrame(spinnerRafId)
  if (navTimerId) clearTimeout(navTimerId)
  if (resizeHandler) window.removeEventListener('resize', resizeHandler)
})
</script>

<style scoped>
.auth-shell {
  position: relative;
  min-height: 100vh;
  width: 100%;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: calc(clamp(56px, 12vh, 118px) + 50px) 20px 64px;
  overflow-x: hidden;
  background-color: #0b1324;
  background-image:
    linear-gradient(180deg, rgba(10, 17, 34, 0.42) 0%, rgba(10, 17, 34, 0.22) 50%, rgba(10, 17, 34, 0.48) 100%),
    url('/images/rain-bg.jpg');
  background-size: cover;
  background-position: center center;
  background-repeat: no-repeat;
}

.rain-canvas {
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
  text-shadow: 0 4px 20px rgba(15, 23, 42, 0.6);
}

.form-card {
  width: 100%;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(16px);
  border-radius: 22px;
  padding: 30px 28px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.42);
  border: 1px solid rgba(255, 255, 255, 0.55);
}

.mode-tabs {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0;
  background: #f1f5f9;
  padding: 5px;
  border-radius: 12px;
  margin-bottom: 20px;
}

.tab-slider {
  position: absolute;
  top: 5px;
  left: 5px;
  width: calc(50% - 5px);
  height: calc(100% - 10px);
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.08);
  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
  pointer-events: none;
}

.tab-slider.right {
  transform: translateX(100%);
}

.tab-btn {
  position: relative;
  z-index: 1;
  padding: 10px;
  border-radius: 8px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 14px;
  font-weight: 700;
  transition: color 0.24s ease;
}

.tab-btn.active {
  color: var(--primary-dark);
}

.form-stage {
  overflow: hidden;
  transition: height 0.32s cubic-bezier(0.22, 1, 0.36, 1);
}

.slide-left-enter-active,
.slide-left-leave-active,
.slide-right-enter-active,
.slide-right-leave-active {
  transition: opacity 0.22s ease, transform 0.26s cubic-bezier(0.22, 1, 0.36, 1);
}

.slide-left-enter-from {
  opacity: 0;
  transform: translateX(20px);
}
.slide-left-leave-to {
  opacity: 0;
  transform: translateX(-20px);
}

.slide-right-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}
.slide-right-leave-to {
  opacity: 0;
  transform: translateX(20px);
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

/* Smooth hide of auth title + card when entering system */
.auth-out-leave-active {
  transition: opacity 0.28s ease, transform 0.28s ease;
}
.auth-out-leave-to {
  opacity: 0;
  transform: scale(0.95) translateY(-10px);
}

/* Centered colorful accelerating spinner overlay */
.enter-loader-overlay {
  position: fixed;
  inset: 0;
  z-index: 5;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  pointer-events: none;
}

.spinner-canvas {
  display: block;
  filter: drop-shadow(0 0 18px rgba(56, 189, 248, 0.45));
}

.enter-text {
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 2px;
  color: rgba(241, 245, 249, 0.92);
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.65);
}

.loader-in-enter-active {
  transition: opacity 0.32s ease 0.12s, transform 0.32s cubic-bezier(0.22, 1, 0.36, 1) 0.12s;
}
.loader-in-enter-from {
  opacity: 0;
  transform: scale(0.84);
}
</style>
