<template>
  <div class="workspace">
    <!-- Top Header -->
    <header class="topbar">
      <div class="top-left">
        <div class="logo-box">医</div>
        <div>
          <div class="brand-name">智配医 · 医院通用服务智能体</div>
          <div class="brand-caption">实时医院数据驱动 · 3D/2D 分层导航 · 智能推荐空闲医师 · 透明用药缴费</div>
        </div>
      </div>

      <!-- Active Visit FSM Progress Bar -->
      <div class="visit-tracker">
        <div :class="['stage-pill', { done: true }]">1. 症状分诊</div>
        <span class="stage-sep">→</span>
        <div :class="['stage-pill', { active: activeVisit && !activePrescription, done: Boolean(activePrescription) }]">
          2. 挂号前往诊室
        </div>
        <span class="stage-sep">→</span>
        <div :class="['stage-pill', { active: activePrescription && activePrescription.payStatus !== 'PAID', done: activePrescription?.payStatus === 'PAID' }]">
          3. 取药功效与在线缴费
        </div>
      </div>

      <div class="top-right">
        <button
          v-if="activeVisit && !activePrescription"
          class="btn btn-accent top-action"
          :disabled="workflowBusy"
          @click="handleCompleteConsultation"
        >
          💊 完成面诊 · 去取药并在线缴费
        </button>
        <button
          v-else-if="activePrescription"
          class="btn btn-primary top-action"
          @click="paymentModalVisible = true"
        >
          💳 {{ activePrescription.payStatus === 'PAID' ? '查看已缴处方凭证' : `在线缴费 ¥${Number(activePrescription.totalAmount).toFixed(2)}` }}
        </button>

        <div class="user-chip">
          <span class="user-dot">{{ (authStore.user?.realName || '患').slice(0, 1) }}</span>
          <span class="user-name">{{ authStore.user?.realName || authStore.user?.username }}</span>
        </div>
        <button class="btn btn-outline logout-btn" @click="handleLogout">退出</button>
      </div>
    </header>

    <!-- Toast Banner -->
    <transition name="fade">
      <div v-if="toastMsg" class="toast-banner">{{ toastMsg }}</div>
    </transition>

    <!-- Main 3-Column Body -->
    <main class="main-grid">
      <!-- Left: All Doctors Live Directory -->
      <DoctorDirectory
        :doctors="doctors"
        :recommended-ids="recommendedDoctorIds"
        :selected-doctor-id="selectedDoctor?.id || null"
        @select-doctor="openDoctorDetail"
      />

      <!-- Center: 3D Three.js + 2D Blueprint Navigation Studio -->
      <section class="map-studio">
        <div class="map-toolbar">
          <div class="view-switch">
            <button :class="['switch-btn', { active: viewMode === '3D' }]" @click="viewMode = '3D'">
              🧊 3D 立体观察
            </button>
            <button :class="['switch-btn', { active: viewMode === '2D' }]" @click="viewMode = '2D'">
              📐 2D 分层平面图
            </button>
          </div>

          <div class="preset-routes">
            <button class="preset-btn" @click="planLobbyToDoctor">
              🚶 大厅 → 医师房间
            </button>
            <button class="preset-btn pharmacy" @click="planDoctorToPharmacy">
              💊 医师房间 → 取药房
            </button>
          </div>

          <div class="custom-route-bar">
            <select v-model="customFrom" class="node-select" title="起点">
              <option v-for="n in selectableNodes" :key="n.nodeId" :value="n.nodeId">
                {{ n.floor }}F {{ n.name.replace(/^[123]F\s*/, '') }}
              </option>
            </select>
            <span class="arrow-sep">→</span>
            <select v-model="customTo" class="node-select" title="终点">
              <option v-for="n in selectableNodes" :key="n.nodeId" :value="n.nodeId">
                {{ n.floor }}F {{ n.name.replace(/^[123]F\s*/, '') }}
              </option>
            </select>
            <button class="btn btn-outline btn-xs" @click="planCustomRoute">规划</button>
          </div>
        </div>

        <div class="map-canvas-area">
          <HospitalMap3D
            v-if="viewMode === '3D'"
            :map-data="mapData"
            :doctors="doctors"
            :recommended-ids="recommendedDoctorIds"
            :route-plan="activeRoute"
            @room-click="handleRoomClick"
          />
          <HospitalMap2D
            v-else
            ref="map2dRef"
            :map-data="mapData"
            :doctors="doctors"
            :recommended-ids="recommendedDoctorIds"
            :route-plan="activeRoute"
            @room-click="handleRoomClick"
          />
        </div>

        <!-- Bottom Route Stepper Strip -->
        <div class="route-strip">
          <div class="route-summary-row">
            <div class="route-headline">
              <span class="route-tag">当前路线</span>
              <strong>{{ activeRoute?.routeLabel || '请选择起点与终点或直接询问 AI 路线' }}</strong>
              <span v-if="activeRoute" class="route-stats">
                约 {{ activeRoute.totalDistanceM }} 米 · 预计 {{ activeRoute.estimatedWalkSec }} 秒 · 楼层 {{ activeRoute.involvedFloors?.map(f => f + 'F').join(' → ') }}
              </span>
            </div>

            <button
              v-if="isPharmacyRoute"
              class="btn btn-primary btn-xs settle-cta"
              :disabled="workflowBusy"
              @click="handleArrivePharmacySettle"
            >
              🧾 到达取药房 · 展示药品功效与在线缴费
            </button>
          </div>

          <div v-if="activeRoute?.steps?.length" class="steps-scroll">
            <button
              v-for="step in activeRoute.steps"
              :key="step.stepIndex"
              class="step-chip"
              @click="focusStepFloor(step.floor)"
            >
              <span class="step-num">{{ step.stepIndex }}</span>
              <span class="step-fl">{{ step.floor }}F</span>
              <span>{{ step.instruction }}</span>
            </button>
          </div>
        </div>
      </section>

      <!-- Right: AI Agent Conversation -->
      <AgentChatPanel
        :messages="chatMessages"
        :quick-replies="quickReplies"
        :sending="chatSending"
        @send="handleSendMessage"
        @select-doctor="openDoctorDetail"
        @apply-route="applyRoute"
        @open-payment="openPaymentModal"
        @clear-history="handleClearHistory"
      />
    </main>

    <!-- Doctor Info Detail Modal -->
    <DoctorDetailModal
      :doctor="selectedDoctor"
      :is-recommended="Boolean(selectedDoctor && recommendedDoctorIds.includes(selectedDoctor.id))"
      :default-symptom="lastSymptomText"
      :registering="workflowBusy"
      @close="selectedDoctor = null"
      @register="handleRegisterDoctor"
      @preview-route="handlePreviewDoctorRoute"
      @toggle-status="handleToggleDoctorStatus"
    />

    <!-- Online Payment Modal -->
    <PaymentModal
      :visible="paymentModalVisible"
      :prescription="activePrescription"
      :paying="paying"
      @close="paymentModalVisible = false"
      @confirm-pay="handleConfirmPay"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api/client'
import { useAuthStore } from '../stores/auth'
import DoctorDirectory from '../components/DoctorDirectory.vue'
import DoctorDetailModal from '../components/DoctorDetailModal.vue'
import PaymentModal from '../components/PaymentModal.vue'
import AgentChatPanel from '../components/AgentChatPanel.vue'
import HospitalMap3D from '../components/HospitalMap3D.vue'
import HospitalMap2D from '../components/HospitalMap2D.vue'

const router = useRouter()
const authStore = useAuthStore()

const mapData = ref(null)
const doctors = ref([])
const recommendedDoctorIds = ref([])
const selectedDoctor = ref(null)

const viewMode = ref('3D')
const map2dRef = ref(null)
const activeRoute = ref(null)
const customFrom = ref('F1_LOBBY')
const customTo = ref('F2_R201')

const activeVisit = ref(null)
const activePrescription = ref(null)
const paymentModalVisible = ref(false)
const workflowBusy = ref(false)
const paying = ref(false)
const toastMsg = ref('')

const chatMessages = ref([])
const chatSending = ref(false)
const lastSymptomText = ref('')
const quickReplies = ref([
  '我咳嗽发烧两天了，请推荐空闲医生',
  '从大厅怎么去201呼吸内科诊室？',
  '我胃痛反酸该挂什么科？',
  '介绍一下挂号和取药缴费流程'
])

const selectableNodes = computed(() => {
  return (mapData.value?.nodes || []).filter((n) => n.nodeType !== 'CORRIDOR')
})

const isPharmacyRoute = computed(() => activeRoute.value?.toNodeId === 'F1_PHARMACY')

function showToast(msg) {
  toastMsg.value = msg
  setTimeout(() => {
    if (toastMsg.value === msg) toastMsg.value = ''
  }, 3600)
}

async function loadInitialData() {
  try {
    const [mapRes, docsRes, visitsRes, rxRes, histRes] = await Promise.all([
      api.get('/hospital/map'),
      api.get('/hospital/doctors'),
      api.get('/visits'),
      api.get('/visits/prescriptions'),
      api.get('/agent/history')
    ])

    mapData.value = mapRes.data
    doctors.value = docsRes.data || []

    if (visitsRes.data?.length) {
      activeVisit.value = visitsRes.data[0]
    }
    if (rxRes.data?.length) {
      activePrescription.value = rxRes.data[0]
    }

    if (histRes.data?.length) {
      chatMessages.value = histRes.data.map((m) => {
        let meta = null
        if (m.actionJson) {
          try {
            meta = JSON.parse(m.actionJson)
          } catch {}
        }
        return { id: m.id, role: m.role, content: m.content, meta }
      })
      // Restore last recommended doctors if present
      for (let i = chatMessages.value.length - 1; i >= 0; i--) {
        const rec = chatMessages.value[i].meta?.recommendedDoctors
        if (rec?.length) {
          recommendedDoctorIds.value = rec.map((d) => d.id)
          break
        }
      }
    } else {
      chatMessages.value = [
        {
          role: 'assistant',
          content: `您好 **${authStore.user?.realName || '患者'}**！我是**智配医**医院通用服务智能体。\n\n我已经加载了本院实时地形拓扑、全部 10 位医师的空闲/忙碌状态、挂号缴费流程及常用药品知识库。您可以：\n• 直接描述**身体症状**，我为您自动筛选并标记**空闲医师**\n• 询问任意**院内路线**（如大厅到诊室、诊室到取药房），在中间 3D/2D 地图实时演示\n• 就诊后**取药结算**，我为您逐项说明每种药品的**功效与金额**并弹出在线缴费框`
        }
      ]
    }

    // Load default route: Lobby -> Active Doctor or 201 Clinic
    const targetClinic = activeVisit.value?.clinicNodeId || 'F2_R201'
    customFrom.value = 'F1_LOBBY'
    customTo.value = targetClinic
    await planRoute('F1_LOBBY', targetClinic, 'LOBBY_TO_CLINIC')
  } catch (err) {
    showToast('加载医院数据失败：' + err.message)
  }
}

async function refreshDoctors() {
  const res = await api.get('/hospital/doctors')
  doctors.value = res.data || []
  if (selectedDoctor.value) {
    selectedDoctor.value = doctors.value.find((d) => d.id === selectedDoctor.value.id) || null
  }
}

async function planRoute(fromNodeId, toNodeId, routeType = 'CUSTOM') {
  try {
    const res = await api.post('/routes/plan', { fromNodeId, toNodeId, routeType })
    activeRoute.value = res.data
    customFrom.value = fromNodeId
    customTo.value = toNodeId
    return res.data
  } catch (err) {
    showToast('路线规划失败：' + err.message)
    return null
  }
}

function planLobbyToDoctor() {
  const targetDoc =
    doctors.value.find((d) => d.id === activeVisit.value?.doctorId) ||
    doctors.value.find((d) => recommendedDoctorIds.value.includes(d.id)) ||
    doctors.value.find((d) => d.status === 'IDLE') ||
    doctors.value[0]
  if (!targetDoc) return
  planRoute('F1_LOBBY', targetDoc.nodeId, 'LOBBY_TO_CLINIC')
  showToast(`已规划：1F 门诊大厅 → ${targetDoc.roomCode}（${targetDoc.name}）`)
}

function planDoctorToPharmacy() {
  const fromClinic =
    activeVisit.value?.clinicNodeId ||
    doctors.value.find((d) => recommendedDoctorIds.value.includes(d.id))?.nodeId ||
    'F2_R201'
  planRoute(fromClinic, 'F1_PHARMACY', 'CLINIC_TO_PHARMACY')
  showToast('已规划：医师诊室 → 1F 中心取药房')
}

function planCustomRoute() {
  planRoute(customFrom.value, customTo.value, 'CUSTOM')
}

function applyRoute(route) {
  activeRoute.value = route
  if (route?.fromNodeId) customFrom.value = route.fromNodeId
  if (route?.toNodeId) customTo.value = route.toNodeId
  showToast(`地图已切换至：${route.routeLabel}`)
}

function focusStepFloor(floor) {
  if (viewMode.value === '2D' && map2dRef.value) {
    map2dRef.value.setFloor(floor)
  }
}

function openDoctorDetail(doc) {
  const fresh = doctors.value.find((d) => d.id === doc.id) || doc
  selectedDoctor.value = fresh
}

function handleRoomClick(node) {
  const doc = doctors.value.find((d) => d.nodeId === node.nodeId)
  if (doc) {
    openDoctorDetail(doc)
  } else {
    customTo.value = node.nodeId
    showToast(`已选中地标：${node.name}（${node.description || ''}）`)
  }
}

function handlePreviewDoctorRoute(doc) {
  selectedDoctor.value = null
  planRoute('F1_LOBBY', doc.nodeId, 'LOBBY_TO_CLINIC')
  showToast(`已预览大厅前往 ${doc.roomCode}（${doc.name}）的路线`)
}

async function handleToggleDoctorStatus(doctorId) {
  try {
    await api.post(`/hospital/doctors/${doctorId}/toggle-status`)
    await refreshDoctors()
    showToast('已模拟更新医师空闲/忙碌状态')
  } catch (err) {
    showToast(err.message)
  }
}

async function handleRegisterDoctor({ doctor, symptomSummary }) {
  workflowBusy.value = true
  try {
    const res = await api.post('/visits/register', {
      doctorId: doctor.id,
      symptomSummary: symptomSummary || lastSymptomText.value || '门诊就诊'
    })
    const flow = res.data
    activeVisit.value = flow.visitOrder
    activePrescription.value = null
    activeRoute.value = flow.routePlan
    selectedDoctor.value = null
    await refreshDoctors()

    chatMessages.value.push({
      role: 'assistant',
      content: flow.agentSummary,
      meta: { routePlan: flow.routePlan }
    })
    quickReplies.value = [
      '我已看完医生，生成处方去取药并在线缴费',
      `从${flow.visitOrder.roomCode}怎么去中心取药房？`,
      '就诊和取药流程有哪些注意事项？'
    ]
    showToast(`挂号成功！已为您规划前往 ${doctor.roomCode} 的路线`)
  } catch (err) {
    showToast('挂号失败：' + err.message)
  } finally {
    workflowBusy.value = false
  }
}

async function handleCompleteConsultation() {
  if (!activeVisit.value) {
    showToast('请先选择一位空闲医师完成挂号')
    return
  }
  workflowBusy.value = true
  try {
    const res = await api.post(`/visits/${activeVisit.value.id}/complete-consultation`)
    const flow = res.data
    activeVisit.value = flow.visitOrder
    activePrescription.value = flow.prescription
    activeRoute.value = flow.routePlan

    chatMessages.value.push({
      role: 'assistant',
      content: flow.agentSummary,
      meta: {
        routePlan: flow.routePlan,
        prescription: flow.prescription,
        triggerPaymentModal: true
      }
    })
    quickReplies.value = [
      '这些药各自有什么功效？饭前还是饭后吃？',
      '从诊室怎么去1F中心取药房？',
      '打开在线缴费框'
    ]
    paymentModalVisible.value = true
  } catch (err) {
    showToast('生成处方失败：' + err.message)
  } finally {
    workflowBusy.value = false
  }
}

async function handleArrivePharmacySettle() {
  if (activePrescription.value) {
    paymentModalVisible.value = true
    return
  }
  if (activeVisit.value) {
    await handleCompleteConsultation()
    return
  }
  // If user hasn't registered yet, auto-register first IDLE doctor or guide them via Agent
  await handleSendMessage('我已完成面诊到达取药房，请给出每种用药的功效和金额并发起在线缴费')
}

function openPaymentModal(rx) {
  if (rx) activePrescription.value = rx
  paymentModalVisible.value = true
}

async function handleConfirmPay({ prescriptionId, paymentMethod }) {
  paying.value = true
  try {
    const res = await api.post('/visits/prescriptions/pay', { prescriptionId, paymentMethod })
    const flow = res.data
    activePrescription.value = flow.prescription
    if (flow.visitOrder) activeVisit.value = flow.visitOrder
    if (flow.routePlan) activeRoute.value = flow.routePlan

    // Update any embedded prescription cards in chat history
    for (const m of chatMessages.value) {
      if (m.meta?.prescription?.id === flow.prescription.id) {
        m.meta.prescription = flow.prescription
      }
    }

    chatMessages.value.push({
      role: 'assistant',
      content: flow.agentSummary,
      meta: { routePlan: flow.routePlan, prescription: flow.prescription }
    })
    quickReplies.value = [
      '这些药能一起服用吗？有什么禁忌？',
      '从诊室到取药房的路线再看一次',
      '还有其他症状想继续咨询'
    ]
    showToast('在线缴费成功！请前往 1F 中心取药房领药')
  } catch (err) {
    showToast('缴费失败：' + err.message)
  } finally {
    paying.value = false
  }
}

async function handleSendMessage(text) {
  if (text === '打开在线缴费框' && activePrescription.value) {
    paymentModalVisible.value = true
    return
  }

  chatMessages.value.push({ role: 'user', content: text })
  chatSending.value = true
  if (!text.includes('路线') && !text.includes('怎么去') && !text.includes('缴费')) {
    lastSymptomText.value = text
  }

  try {
    const res = await api.post('/agent/chat', {
      message: text,
      activeVisitId: activeVisit.value?.id || null,
      currentNodeId: activeVisit.value?.clinicNodeId || 'F1_LOBBY'
    })
    const data = res.data

    chatMessages.value.push({
      role: 'assistant',
      content: data.reply,
      meta: data
    })

    if (data.recommendedDoctors?.length) {
      recommendedDoctorIds.value = data.recommendedDoctors.map((d) => d.id)
    }
    if (data.routePlan) {
      activeRoute.value = data.routePlan
      if (data.routePlan.fromNodeId) customFrom.value = data.routePlan.fromNodeId
      if (data.routePlan.toNodeId) customTo.value = data.routePlan.toNodeId
    }
    if (data.prescription) {
      activePrescription.value = data.prescription
    }
    if (data.triggerPaymentModal && data.prescription) {
      setTimeout(() => {
        paymentModalVisible.value = true
      }, 350)
    }
    if (data.quickReplies?.length) {
      quickReplies.value = data.quickReplies
    }
  } catch (err) {
    chatMessages.value.push({
      role: 'assistant',
      content: '抱歉，智能体暂时遇到一点网络波动：' + err.message
    })
  } finally {
    chatSending.value = false
  }
}

async function handleClearHistory() {
  try {
    await api.delete('/agent/history')
    chatMessages.value = [
      {
        role: 'assistant',
        content: '对话历史已清空。请随时告诉我您的症状、院内路线需求或用药问题！'
      }
    ]
    recommendedDoctorIds.value = []
  } catch (err) {
    showToast(err.message)
  }
}

function handleLogout() {
  authStore.logout()
  router.push('/auth')
}

onMounted(() => {
  loadInitialData()
})
</script>

<style scoped>
.workspace {
  width: 100vw;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--bg-canvas);
}

.topbar {
  height: 60px;
  padding: 0 18px;
  background: #ffffff;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-shrink: 0;
  z-index: 20;
}

.top-left {
  display: flex;
  align-items: center;
  gap: 11px;
}

.logo-box {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #0d9488, #0284c7);
  color: #ffffff;
  font-size: 18px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-name {
  font-size: 15.5px;
  font-weight: 800;
  color: var(--text-main);
}

.brand-caption {
  font-size: 11px;
  color: var(--text-muted);
}

.visit-tracker {
  display: flex;
  align-items: center;
  gap: 6px;
  background: #f8fafc;
  padding: 5px 12px;
  border-radius: 99px;
  border: 1px solid var(--border-light);
}

.stage-pill {
  font-size: 11.5px;
  font-weight: 700;
  color: var(--text-muted);
  padding: 3px 9px;
  border-radius: 99px;
}
.stage-pill.done {
  background: #d1fae5;
  color: #065f46;
}
.stage-pill.active {
  background: #0d9488;
  color: #ffffff;
}
.stage-sep {
  color: #94a3b8;
  font-size: 11px;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.top-action {
  padding: 7px 13px;
  font-size: 12.5px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 4px 10px 4px 5px;
  background: #f1f5f9;
  border-radius: 99px;
}

.user-dot {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: #0f766e;
  color: #ffffff;
  font-size: 12px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-name {
  font-size: 12.5px;
  font-weight: 700;
}

.logout-btn {
  padding: 6px 11px;
  font-size: 12px;
}

.toast-banner {
  position: fixed;
  top: 70px;
  left: 50%;
  transform: translateX(-50%);
  background: #0f172a;
  color: #ffffff;
  padding: 9px 18px;
  border-radius: 99px;
  font-size: 13px;
  font-weight: 600;
  box-shadow: var(--shadow-lg);
  z-index: 2000;
}

.main-grid {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 296px minmax(460px, 1fr) 415px;
  overflow: hidden;
}

.map-studio {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-width: 0;
  overflow: hidden;
}

.map-toolbar {
  padding: 9px 14px;
  background: #ffffff;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}

.view-switch {
  display: inline-flex;
  background: #f1f5f9;
  padding: 3px;
  border-radius: 10px;
}

.switch-btn {
  padding: 6px 12px;
  border-radius: 8px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 12.5px;
  font-weight: 700;
}
.switch-btn.active {
  background: #ffffff;
  color: var(--primary-dark);
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.08);
}

.preset-routes {
  display: flex;
  gap: 6px;
}

.preset-btn {
  padding: 6px 11px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  background: #e0f2fe;
  color: #0369a1;
}
.preset-btn:hover {
  background: #bae6fd;
}
.preset-btn.pharmacy {
  background: #d1fae5;
  color: #047857;
}
.preset-btn.pharmacy:hover {
  background: #a7f3d0;
}

.custom-route-bar {
  display: flex;
  align-items: center;
  gap: 5px;
}

.node-select {
  max-width: 132px;
  padding: 5px 7px;
  border: 1px solid var(--border-strong);
  border-radius: 7px;
  font-size: 11.5px;
  background: #f8fafc;
}

.arrow-sep {
  color: var(--text-muted);
  font-weight: 700;
}

.btn-xs {
  padding: 5px 10px;
  font-size: 11.5px;
}

.map-canvas-area {
  flex: 1;
  min-height: 0;
  position: relative;
}

.route-strip {
  background: #ffffff;
  border-top: 1px solid var(--border-light);
  padding: 10px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex-shrink: 0;
}

.route-summary-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.route-headline {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 13px;
}

.route-tag {
  background: #e0f2fe;
  color: #0369a1;
  font-size: 11px;
  font-weight: 800;
  padding: 2px 7px;
  border-radius: 6px;
}

.route-stats {
  font-size: 12px;
  color: var(--text-muted);
}

.settle-cta {
  animation: subtlePulse 2.2s infinite;
}

@keyframes subtlePulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(13, 148, 136, 0.35); }
  50% { box-shadow: 0 0 0 6px rgba(13, 148, 136, 0); }
}

.steps-scroll {
  display: flex;
  gap: 7px;
  overflow-x: auto;
  padding-bottom: 2px;
}

.step-chip {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid var(--border-light);
  font-size: 11.5px;
  color: var(--text-secondary);
}
.step-chip:hover {
  border-color: var(--primary);
  color: var(--primary-dark);
}

.step-num {
  width: 17px;
  height: 17px;
  border-radius: 50%;
  background: #0284c7;
  color: #ffffff;
  font-size: 10px;
  font-weight: 800;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.step-fl {
  font-weight: 800;
  color: #0f766e;
}

@media (max-width: 1240px) {
  .main-grid {
    grid-template-columns: 250px 1fr 350px;
  }
  .visit-tracker {
    display: none;
  }
}
</style>
