<template>
  <div class="auth-shell">
    <div class="auth-card">
      <div class="brand-panel">
        <div class="brand-top">
          <div class="brand-logo">医</div>
          <div>
            <div class="brand-title">智配医 ZhiPeiYi</div>
            <div class="brand-sub">医院通用服务智能体 · 智慧导诊闭环平台</div>
          </div>
        </div>

        <h1 class="hero-headline">智能分诊 · 3D 院内导航<br />透明用药 · 一键缴费</h1>
        <p class="hero-desc">
          融合大模型临床分诊与三维多楼层空间路径推理，实时感知全院医师空闲状态，打通从挂号、诊室寻路到取药在线结算的全流程就医服务闭环。
        </p>

        <div class="feature-list">
          <div class="feature-item">
            <span class="feat-icon">✦</span>
            <div>
              <div class="feat-title">AI 自动推荐空闲医师并实时标记</div>
              <div class="feat-sub">查看全院医师空闲/忙碌动态，点击卡片直达医师履历与一键挂号</div>
            </div>
          </div>
          <div class="feature-item">
            <span class="feat-icon">◈</span>
            <div>
              <div class="feat-title">Three.js 3D 立体观察 + 2D 逐层平面图</div>
              <div class="feat-sub">动态高亮大厅至诊室、诊室至 1F 取药房跨楼层精准路线</div>
            </div>
          </div>
          <div class="feature-item">
            <span class="feat-icon">✚</span>
            <div>
              <div class="feat-title">处方用药功效解析与在线缴费弹窗</div>
              <div class="feat-sub">取药结算逐项展示药品功效与金额，随时向智能体咨询用药与路线</div>
            </div>
          </div>
        </div>

        <div class="brand-footer">
          第二十届全国大学生软件创新大赛参赛作品 · Vue 3 + Java Spring Boot + MySQL + Three.js
        </div>
      </div>

      <div class="form-panel">
        <div class="mode-tabs">
          <button :class="['tab-btn', { active: mode === 'login' }]" @click="switchMode('login')">账号登录</button>
          <button :class="['tab-btn', { active: mode === 'register' }]" @click="switchMode('register')">新患者注册</button>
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
            {{ loading ? '登录中...' : '立即进入智慧就医系统' }}
          </button>

          <div class="demo-box">
            <span>想快速体验完整演示流程？</span>
            <button type="button" class="demo-link" @click="fillDemo">填充演示账号 (demo / 123456)</button>
          </div>
        </form>

        <form v-else @submit.prevent="handleRegister" class="auth-form">
          <div class="field-row">
            <div class="field">
              <label>用户名 *</label>
              <input v-model.trim="regForm.username" type="text" placeholder="3-32位字母或数字" required />
            </div>
            <div class="field">
              <label>登录密码 *</label>
              <input v-model="regForm.password" type="password" placeholder="至少6位密码" required />
            </div>
          </div>

          <div class="field-row">
            <div class="field">
              <label>患者姓名 *</label>
              <input v-model.trim="regForm.realName" type="text" placeholder="请输入真实姓名" required />
            </div>
            <div class="field">
              <label>联系电话</label>
              <input v-model.trim="regForm.phone" type="text" placeholder="11位手机号（选填）" />
            </div>
          </div>

          <div class="field-row">
            <div class="field">
              <label>性别</label>
              <select v-model="regForm.gender">
                <option value="男">男</option>
                <option value="女">女</option>
                <option value="未知">保密</option>
              </select>
            </div>
            <div class="field">
              <label>年龄</label>
              <input v-model.number="regForm.age" type="number" min="1" max="120" />
            </div>
          </div>

          <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
            {{ loading ? '注册中...' : '注册并进入系统' }}
          </button>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const mode = ref('login')
const loading = ref(false)
const errorMsg = ref('')

const loginForm = reactive({
  username: '',
  password: ''
})

const regForm = reactive({
  username: '',
  password: '',
  realName: '',
  phone: '',
  gender: '男',
  age: 24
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
  loading.value = true
  try {
    await authStore.register({ ...regForm })
    router.push('/')
  } catch (err) {
    errorMsg.value = err.message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-shell {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: radial-gradient(circle at 12% 18%, #ccfbf1 0%, transparent 40%),
              radial-gradient(circle at 88% 82%, #dbeafe 0%, transparent 42%),
              #eef4fa;
}

.auth-card {
  width: 100%;
  max-width: 1040px;
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  background: #ffffff;
  border-radius: 22px;
  overflow: hidden;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.12);
  border: 1px solid rgba(226, 232, 240, 0.9);
}

.brand-panel {
  background: linear-gradient(155deg, #0f172a 0%, #0f4c5c 52%, #0d9488 100%);
  color: #f8fafc;
  padding: 40px 38px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 24px;
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-logo {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.28);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 800;
  color: #5eead4;
}

.brand-title {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: 0.4px;
}
.brand-sub {
  font-size: 12px;
  color: #cbd5e1;
  margin-top: 2px;
}

.hero-headline {
  font-size: 28px;
  line-height: 1.32;
  font-weight: 800;
}

.hero-desc {
  font-size: 13.5px;
  line-height: 1.65;
  color: #cbd5e1;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.feature-item {
  display: flex;
  gap: 12px;
  padding: 12px 14px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 12px;
}

.feat-icon {
  color: #5eead4;
  font-size: 16px;
  margin-top: 2px;
}

.feat-title {
  font-size: 13.5px;
  font-weight: 700;
  color: #ffffff;
}

.feat-sub {
  font-size: 12px;
  color: #cbd5e1;
  margin-top: 3px;
}

.brand-footer {
  font-size: 11.5px;
  color: rgba(226, 232, 240, 0.72);
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  padding-top: 14px;
}

.form-panel {
  padding: 42px 38px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.mode-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  background: #f1f5f9;
  padding: 5px;
  border-radius: 12px;
  margin-bottom: 24px;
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

.field-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.field label {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-secondary);
}

.field input,
.field select {
  width: 100%;
  padding: 11px 13px;
  border: 1px solid var(--border-strong);
  border-radius: 10px;
  font-size: 14px;
  background: #f8fafc;
  transition: border-color 0.15s, background 0.15s;
}
.field input:focus,
.field select:focus {
  border-color: var(--primary);
  background: #ffffff;
  box-shadow: 0 0 0 3px rgba(13, 148, 136, 0.14);
}

.submit-btn {
  width: 100%;
  padding: 13px;
  font-size: 15px;
  margin-top: 6px;
}

.demo-box {
  margin-top: 8px;
  padding: 12px 14px;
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

@media (max-width: 860px) {
  .auth-card {
    grid-template-columns: 1fr;
  }
  .brand-panel {
    padding: 28px;
  }
}
</style>
