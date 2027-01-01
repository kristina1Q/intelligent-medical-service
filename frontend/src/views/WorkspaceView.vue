<template>
  <div class="workspace" :class="{ 'is-dragging': isDragging }">
    <!-- Top Header -->
    <header class="topbar">
      <div class="top-left">
        <div class="logo-box">医</div>
        <div class="brand-name">智配医 ZhiPeiYi</div>
        <!-- Sun / Moon Theme Switch right next to main title -->
        <button
          type="button"
          class="theme-switch"
          :class="{ dark: isDark }"
          :title="isDark ? '切换为明亮模式' : '切换为黑暗模式'"
          @click="toggleTheme"
        >
          <span class="theme-thumb"></span>
          <span class="theme-icon sun" aria-label="明亮模式">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1">
              <circle cx="12" cy="12" r="4.5" />
              <path d="M12 2.5v2.2M12 19.3v2.2M4.9 4.9l1.6 1.6M17.5 17.5l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.9 19.1l1.6-1.6M17.5 6.5l1.6-1.6" stroke-linecap="round" />
            </svg>
          </span>
          <span class="theme-icon moon" aria-label="黑暗模式">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1">
              <path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8Z" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </span>
        </button>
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
          💊 完成面诊 · 去取药缴费
        </button>
        <button
          v-else-if="activePrescription"
          class="btn btn-primary top-action"
          @click="openPaymentModal(activePrescription)"
        >
          💳 {{ activePrescription.payStatus === 'PAID' ? '查看处方凭证' : `在线缴费 ¥${Number(activePrescription.totalAmount).toFixed(2)}` }}
        </button>

        <!-- Requirement 7: Profile Box to the left of user chip -->
        <button
          :class="['profile-trigger-box', { incomplete: !authStore.isProfileComplete }]"
          @click="openProfileModal()"
        >
          <span class="profile-icon">{{ authStore.isProfileComplete ? '👤' : '⚠️' }}</span>
          <span>{{ authStore.isProfileComplete ? '个人信息' : '请先填写个人资料' }}</span>
        </button>

        <div class="user-chip" @click="openProfileModal()" title="点击编辑个人信息">
          <span class="user-dot">{{ userDisplayInitial }}</span>
          <span class="user-name">{{ userDisplayName }}</span>
        </div>
        <button class="btn btn-outline logout-btn" @click="handleLogout">退出</button>
      </div>
    </header>

    <!-- Toast Banner -->
    <transition name="fade">
      <div v-if="toastMsg" class="toast-banner">{{ toastMsg }}</div>
    </transition>

    <!-- Main Flexible Workspace -->
    <main ref="workspaceBodyRef" class="workspace-body">
      <!-- Requirement 5: Left Edge Trigger Tab (when Doctor Sidebar is collapsed) -->
      <button
        v-if="!doctorSidebarOpen"
        class="edge-strip edge-strip-left"
        title="点击向右展开医师状态看板"
        @click="doctorSidebarOpen = true"
      >
        <span class="strip-icon">🩺</span>
        <span class="strip-label">查看医师状态</span>
        <span class="strip-count">{{ idleDoctorCount }} 空闲</span>
      </button>

      <!-- Requirement 5: Left Doctor Status Dedicated Box (smooth slide right) -->
      <div
        class="left-doctor-box"
        :class="{ open: doctorSidebarOpen, 'no-transition': draggingType === 'left' }"
        :style="{ width: doctorSidebarOpen ? `${leftWidth}px` : '0px' }"
      >
        <div class="box-inner" :style="{ minWidth: `${Math.max(220, leftWidth)}px` }">
          <DoctorDirectory
            :doctors="doctors"
            :recommended-ids="recommendedDoctorIds"
            :selected-doctor-id="selectedDoctor?.id || null"
            @select-doctor="openDoctorDetail"
            @close="doctorSidebarOpen = false"
          />
        </div>
      </div>

      <!-- Requirement 6: Draggable Splitter between Left Doctor Box and Center-Right Shared Box -->
      <div
        v-if="doctorSidebarOpen"
        class="splitter splitter-outer"
        title="左右拖动调整医师栏宽度"
        @pointerdown="startDrag('left', $event)"
      >
        <div class="splitter-grip"></div>
      </div>

      <!-- Requirement 4: Shared Box containing Center Agent Area + Right Slide-Out Route Map (never overlapping) -->
      <div ref="sharedBoxRef" class="shared-main-box">
        <!-- Center Hero: AI Agent Conversation -->
        <div class="agent-pane">
          <AgentChatPanel
            :messages="chatMessages"
            :quick-replies="quickReplies"
            :sending="chatSending"
            @send="handleSendMessage"
            @select-doctor="openDoctorDetail"
            @apply-route="handleViewRouteFromAgent"
            @open-payment="openPaymentModal"
            @clear-history="handleClearHistory"
          />
        </div>

        <!-- Requirement 6: Draggable Splitter between Agent Area and Route Map Area -->
        <div
          v-if="mapDrawerOpen"
          class="splitter splitter-inner"
          title="左右拖动调整对话与路线图比例"
          @pointerdown="startDrag('right', $event)"
        >
          <div class="splitter-grip"></div>
        </div>

        <!-- Right Map Drawer (initially hidden width: 0, slides smoothly left, shares the box with Agent) -->
        <div
          class="right-map-drawer"
          :class="{ open: mapDrawerOpen, 'no-transition': draggingType === 'right' }"
          :style="{ width: mapDrawerOpen ? `${mapWidth}px` : '0px' }"
        >
          <section class="map-studio">
            <div class="map-toolbar">
              <div class="toolbar-left">
                <div class="view-switch">
                  <button :class="['switch-btn', { active: viewMode === '3D' }]" @click="viewMode = '3D'">
                    🧊 3D 立体
                  </button>
                  <button :class="['switch-btn', { active: viewMode === '2D' }]" @click="viewMode = '2D'">
                    📐 2D 平面图
                  </button>
                </div>

                <div class="preset-routes">
                  <button class="preset-btn" @click="planLobbyToDoctor">
                    🚶 大厅→诊室
                  </button>
                  <button class="preset-btn pharmacy" @click="planDoctorToPharmacy">
                    💊 诊室→取药房
                  </button>
                </div>
              </div>

              <div class="toolbar-right">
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
                <button class="collapse-map-btn" title="收起路线图" @click="mapDrawerOpen = false">
                  收起 ›
                </button>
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
                :is-dark="isDark"
                @room-click="handleRoomClick"
              />
            </div>

            <!-- Bottom Route Stepper Strip -->
            <div class="route-strip">
              <div class="route-summary-row">
                <div class="route-headline">
                  <span class="route-tag">{{ activeRoute ? '当前路线' : '暂无规划路线' }}</span>
                  <strong>{{ activeRoute?.routeLabel || '点击上方快捷路线或向左侧智能体咨询路线' }}</strong>
                  <span v-if="activeRoute" class="route-stats">
                    约 {{ activeRoute.totalDistanceM }} 米 · {{ activeRoute.estimatedWalkSec }} 秒 · {{ activeRoute.involvedFloors?.map(f => f + 'F').join(' → ') }}
                  </span>
                </div>

                <button
                  v-if="isPharmacyRoute"
                  class="btn btn-primary btn-xs settle-cta"
                  :disabled="workflowBusy"
                  @click="handleArrivePharmacySettle"
                >
                  🧾 到达取药房 · 功效与在线缴费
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
        </div>

        <!-- Requirement 4: Right Edge Trigger Strip (when Route Map is hidden) -->
        <button
          v-if="!mapDrawerOpen"
          :class="['edge-strip edge-strip-right', { 'has-route': Boolean(activeRoute) }]"
          title="点击向左平滑展开 3D/2D 院内路线图"
          @click="mapDrawerOpen = true"
        >
          <span class="strip-icon">🗺️</span>
          <span class="strip-label">查看路线图</span>
          <span v-if="activeRoute" class="strip-route-badge">已规划</span>
        </button>
      </div>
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

    <!-- Requirement 3 & 7: Profile Info Edit Modal -->
    <ProfileModal
      :visible="profileModalVisible"
      :user="authStore.user"
      :reminder-text="profileReminderText"
      :saving="savingProfile"
      @close="profileModalVisible = false"
      @save="handleSaveProfile"
    />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api/client'
import { useAuthStore } from '../stores/auth'
import DoctorDirectory from '../components/DoctorDirectory.vue'
import DoctorDetailModal from '../components/DoctorDetailModal.vue'
import PaymentModal from '../components/PaymentModal.vue'
import ProfileModal from '../components/ProfileModal.vue'
import AgentChatPanel from '../components/AgentChatPanel.vue'
import HospitalMap3D from '../components/HospitalMap3D.vue'
import HospitalMap2D from '../components/HospitalMap2D.vue'

const router = useRouter()
const authStore = useAuthStore()

// Dark / Light mode theme state
const isDark = ref(localStorage.getItem('zpy_theme') === 'dark')

function applyTheme(dark) {
  document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light')
  localStorage.setItem('zpy_theme', dark ? 'dark' : 'light')
}

function toggleTheme() {
  isDark.value = !isDark.value
  applyTheme(isDark.value)
}

// Layout drawer & resizable splitter state
const workspaceBodyRef = ref(null)
const sharedBoxRef = ref(null)
const doctorSidebarOpen = ref(false) // Req 5: left doctor status sidebar, smoothly slides right
const mapDrawerOpen = ref(false)     // Req 4: right route map initially hidden, smoothly slides left
const leftWidth = ref(300)
const mapWidth = ref(640)
const draggingType = ref(null)       // 'left' | 'right' | null
const isDragging = computed(() => draggingType.value !== null)

// Profile modal state
const profileModalVisible = ref(false)
const profileReminderText = ref('')
const savingProfile = ref(false)

// Domain state
const mapData = ref(null)
const doctors = ref([])
const recommendedDoctorIds = ref([])
const selectedDoctor = ref(null)

const viewMode = ref('3D')
const map2dRef = ref(null)
const activeRoute = ref(null) // Req 4: initially NO route!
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

const idleDoctorCount = computed(() => doctors.value.filter((d) => d.status === 'IDLE').length)
const isPharmacyRoute = computed(() => activeRoute.value?.toNodeId === 'F1_PHARMACY')

const userDisplayName = computed(() => {
  return authStore.user?.realName?.trim() || authStore.user?.username || '患者'
})
const userDisplayInitial = computed(() => userDisplayName.value.slice(0, 1).toUpperCase())

function showToast(msg) {
  toastMsg.value = msg
  setTimeout(() => {
    if (toastMsg.value === msg) toastMsg.value = ''
  }, 3600)
}

// === Requirement 3 & 7: Profile Completeness Gate ===
function openProfileModal(reminder = '') {
  profileReminderText.value =
    reminder || (!authStore.isProfileComplete ? '请先填写个人资料（姓名、联系电话、性别、年龄），完善后即可正常使用智能导诊与挂号服务。' : '')
  profileModalVisible.value = true
}

function ensureProfileComplete(serviceName = '就医服务') {
  if (authStore.isProfileComplete) return true
  openProfileModal(`请先填写个人资料后再使用「${serviceName}」`)
  showToast('请先填写个人资料')
  return false
}

async function handleSaveProfile(payload) {
  savingProfile.value = true
  try {
    await authStore.updateProfile(payload)
    profileModalVisible.value = false
    profileReminderText.value = ''
    showToast('个人资料保存成功，您现在可以使用全部智能就医服务！')
  } catch (err) {
    showToast('保存失败：' + err.message)
  } finally {
    savingProfile.value = false
  }
}

// === Requirement 6: Draggable Splitter Logic ===
let dragStartX = 0
let dragStartWidth = 0

function startDrag(type, event) {
  event.preventDefault()
  draggingType.value = type
  dragStartX = event.clientX
  dragStartWidth = type === 'left' ? leftWidth.value : mapWidth.value
  window.addEventListener('pointermove', onDragMove)
  window.addEventListener('pointerup', stopDrag)
}

function onDragMove(event) {
  if (!draggingType.value) return
  const dx = event.clientX - dragStartX
  const totalWidth = workspaceBodyRef.value?.clientWidth || window.innerWidth

  if (draggingType.value === 'left') {
    const maxLeft = Math.max(260, Math.min(520, totalWidth - 460))
    leftWidth.value = Math.max(220, Math.min(maxLeft, dragStartWidth + dx))
  } else if (draggingType.value === 'right') {
    const sharedW = sharedBoxRef.value?.clientWidth || totalWidth
    const maxMap = Math.max(360, sharedW - 300)
    // Dragging divider left increases mapWidth; dragging right decreases mapWidth
    mapWidth.value = Math.max(320, Math.min(maxMap, dragStartWidth - dx))
  }
}

function stopDrag() {
  draggingType.value = null
  window.removeEventListener('pointermove', onDragMove)
  window.removeEventListener('pointerup', stopDrag)
}

function computeDefaultMapWidth() {
  const sharedW = sharedBoxRef.value?.clientWidth || window.innerWidth - 40
  mapWidth.value = Math.max(420, Math.min(760, Math.round(sharedW * 0.56)))
}

async function loadInitialData() {
  try {
    // Refresh latest profile from MySQL
    await authStore.fetchMe().catch(() => {})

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
          content: `您好 **${userDisplayName.value}**！我是**智配医 ZhiPeiYi** 智能体。\n\n• 左侧边缘可随时展开**全院医师实时状态看板**\n• 右侧边缘可随时展开 **3D / 2D 院内路线图**\n• 直接告诉我您的**身体症状、路线问题或用药问题**，我会为您智能推荐空闲医师、规划院内路线并协助取药在线缴费！`
        }
      ]
    }

    // Requirement 4: Initially NO route (activeRoute stays null) and right map starts hidden
    activeRoute.value = null
    computeDefaultMapWidth()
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

async function planRoute(fromNodeId, toNodeId, routeType = 'CUSTOM', openDrawer = true) {
  if (!ensureProfileComplete('路线规划')) return null
  try {
    const res = await api.post('/routes/plan', { fromNodeId, toNodeId, routeType })
    activeRoute.value = res.data
    customFrom.value = fromNodeId
    customTo.value = toNodeId
    if (openDrawer) {
      mapDrawerOpen.value = true
    }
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
  planRoute('F1_LOBBY', targetDoc.nodeId, 'LOBBY_TO_CLINIC', true)
}

function planDoctorToPharmacy() {
  const fromClinic =
    activeVisit.value?.clinicNodeId ||
    doctors.value.find((d) => recommendedDoctorIds.value.includes(d.id))?.nodeId ||
    'F2_R201'
  planRoute(fromClinic, 'F1_PHARMACY', 'CLINIC_TO_PHARMACY', true)
}

function planCustomRoute() {
  planRoute(customFrom.value, customTo.value, 'CUSTOM', true)
}

// Triggered when user clicks "查看路线" on an Agent route card
function handleViewRouteFromAgent(route) {
  activeRoute.value = route
  if (route?.fromNodeId) customFrom.value = route.fromNodeId
  if (route?.toNodeId) customTo.value = route.toNodeId
  mapDrawerOpen.value = true
  showToast(`已展开路线图：${route.routeLabel}`)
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
    showToast(`已选中地标：${node.name}`)
  }
}

function handlePreviewDoctorRoute(doc) {
  if (!ensureProfileComplete('查看路线')) return
  selectedDoctor.value = null
  planRoute('F1_LOBBY', doc.nodeId, 'LOBBY_TO_CLINIC', true)
}

async function handleToggleDoctorStatus(doctorId) {
  try {
    await api.post(`/hospital/doctors/${doctorId}/toggle-status`)
    await refreshDoctors()
    showToast('已更新医师空闲/忙碌状态')
  } catch (err) {
    showToast(err.message)
  }
}

async function handleRegisterDoctor({ doctor, symptomSummary }) {
  if (!ensureProfileComplete('在线挂号')) return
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
    recommendedDoctorIds.value = [doctor.id]
    selectedDoctor.value = null
    mapDrawerOpen.value = true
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
    showToast(`挂号成功！已为您展开前往 ${doctor.roomCode} 的路线图`)
  } catch (err) {
    showToast('挂号失败：' + err.message)
  } finally {
    workflowBusy.value = false
  }
}

async function handleCompleteConsultation() {
  if (!ensureProfileComplete('取药与在线缴费')) return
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
    recommendedDoctorIds.value = []
    mapDrawerOpen.value = true
    await refreshDoctors()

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
  if (!ensureProfileComplete('取药缴费')) return
  if (activePrescription.value) {
    paymentModalVisible.value = true
    return
  }
  if (activeVisit.value) {
    await handleCompleteConsultation()
    return
  }
  await handleSendMessage('我已完成面诊到达取药房，请给出每种用药的功效和金额并发起在线缴费')
}

function openPaymentModal(rx) {
  if (!ensureProfileComplete('在线缴费')) return
  if (rx) activePrescription.value = rx
  paymentModalVisible.value = true
}

async function handleConfirmPay({ prescriptionId, paymentMethod }) {
  if (!ensureProfileComplete('在线缴费')) return
  paying.value = true
  try {
    const res = await api.post('/visits/prescriptions/pay', { prescriptionId, paymentMethod })
    const flow = res.data
    activePrescription.value = flow.prescription
    if (flow.visitOrder) activeVisit.value = flow.visitOrder
    if (flow.routePlan) activeRoute.value = flow.routePlan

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
  if (!ensureProfileComplete('智能体对话')) return

  if (text === '打开在线缴费框' && activePrescription.value) {
    paymentModalVisible.value = true
    return
  }

  chatMessages.value.push({ role: 'user', content: text })
  chatSending.value = true
  const nonSymptom = /路线|怎么去|缴费|用药|禁忌|一起吃|一起服用|功效|取药|怎么走|饭前|饭后/.test(text)
  if (!nonSymptom) {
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
  applyTheme(isDark.value)
  loadInitialData()
})

onBeforeUnmount(() => {
  stopDrag()
})
</script>

<style scoped>
.workspace {
  width: 100vw;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--bg-workspace);
  color: var(--text-main);
  transition: background-color 0.25s ease, color 0.25s ease;
}

.workspace.is-dragging {
  user-select: none;
  cursor: col-resize;
}

.topbar {
  height: 58px;
  padding: 0 18px;
  background: var(--bg-card);
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-shrink: 0;
  z-index: 20;
  transition: background-color 0.25s ease, border-color 0.25s ease;
}

.top-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* Sun / Moon pill switch right next to title */
.theme-switch {
  position: relative;
  margin-left: 6px;
  width: 62px;
  height: 30px;
  padding: 3px;
  border-radius: 999px;
  background: #e2e8f0;
  border: 1px solid #cbd5e1;
  display: inline-flex;
  align-items: center;
  justify-content: space-between;
  transition: background 0.28s ease, border-color 0.28s ease;
}

.theme-switch.dark {
  background: #1e293b;
  border-color: #334155;
}

.theme-thumb {
  position: absolute;
  top: 2px;
  left: 2px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #ffffff;
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.22);
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), background 0.28s ease;
}

.theme-switch.dark .theme-thumb {
  transform: translateX(32px);
  background: #0f172a;
  box-shadow: 0 0 10px rgba(56, 189, 248, 0.4);
}

.theme-icon {
  position: relative;
  z-index: 1;
  width: 24px;
  height: 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.theme-icon svg {
  width: 14px;
  height: 14px;
}

.theme-icon.sun {
  color: #f59e0b;
}

.theme-icon.moon {
  color: #64748b;
}

.theme-switch.dark .theme-icon.sun {
  color: #64748b;
}

.theme-switch.dark .theme-icon.moon {
  color: #38bdf8;
}

.logo-box {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #0d9488, #0284c7);
  color: #ffffff;
  font-size: 17px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-name {
  font-size: 16px;
  font-weight: 800;
  color: var(--text-main);
  letter-spacing: 0.3px;
}

.visit-tracker {
  display: flex;
  align-items: center;
  gap: 6px;
  background: var(--bg-subtle);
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
  background: var(--idle-soft);
  color: #059669;
}
.stage-pill.active {
  background: var(--primary);
  color: #ffffff;
}
.stage-sep {
  color: var(--text-muted);
  font-size: 11px;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 9px;
}

.top-action {
  padding: 7px 12px;
  font-size: 12px;
}

/* Requirement 7: Top-right Profile Box */
.profile-trigger-box {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 10px;
  background: var(--primary-soft);
  border: 1px solid var(--primary);
  color: var(--primary-dark);
  font-size: 12.5px;
  font-weight: 700;
}
.profile-trigger-box:hover {
  filter: brightness(1.06);
}
.profile-trigger-box.incomplete {
  background: var(--busy-soft);
  border: 1.5px solid #f59e0b;
  color: #d97706;
  animation: amberPulse 2s infinite;
}
@keyframes amberPulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(245, 158, 11, 0.35); }
  50% { box-shadow: 0 0 0 5px rgba(245, 158, 11, 0); }
}

.profile-icon {
  font-size: 13px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 4px 11px 4px 5px;
  background: var(--bg-muted);
  color: var(--text-main);
  border-radius: 99px;
  cursor: pointer;
}
.user-chip:hover {
  filter: brightness(0.96);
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
  top: 68px;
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

/* === Main Workspace Layout (Boxes + Smooth Slide Drawers + Draggable Splitters) === */
.workspace-body {
  flex: 1;
  min-height: 0;
  padding: 10px;
  display: flex;
  align-items: stretch;
  overflow: hidden;
  position: relative;
}

/* Dedicated Left Doctor Sidebar Box */
.left-doctor-box {
  height: 100%;
  overflow: hidden;
  flex-shrink: 0;
  border-radius: 14px;
  background: var(--bg-card);
  box-shadow: var(--shadow-sm);
  border: 0 solid transparent;
  transition: width 0.32s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.24s ease;
  opacity: 0;
}
.left-doctor-box.open {
  border: 1px solid var(--border-light);
  opacity: 1;
}
.left-doctor-box.no-transition {
  transition: none !important;
}

.box-inner {
  height: 100%;
  width: 100%;
}

/* Shared Main Box: Center Agent + Right Route Map */
.shared-main-box {
  flex: 1;
  min-width: 0;
  height: 100%;
  display: flex;
  align-items: stretch;
  background: var(--bg-card);
  border-radius: 14px;
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  position: relative;
}

.agent-pane {
  flex: 1;
  min-width: 300px;
  height: 100%;
  overflow: hidden;
}
.agent-pane :deep(.chat-panel) {
  border-left: none;
}

/* Right Map Drawer inside Shared Box (slides smoothly left, shares space with Agent without overlapping) */
.right-map-drawer {
  height: 100%;
  overflow: hidden;
  flex-shrink: 0;
  transition: width 0.32s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.24s ease;
  opacity: 0;
}
.right-map-drawer.open {
  opacity: 1;
}
.right-map-drawer.no-transition {
  transition: none !important;
}

/* Edge Trigger Strips (Left: 查看医师状态, Right: 查看路线图) */
.edge-strip {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 42px;
  flex-shrink: 0;
  background: var(--bg-card);
  color: var(--primary-dark);
  font-weight: 800;
  transition: background 0.18s, color 0.18s, width 0.18s;
}

.edge-strip-left {
  margin-right: 8px;
  border-radius: 14px;
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-sm);
}
.edge-strip-left:hover {
  background: var(--primary-soft);
  border-color: var(--primary);
  width: 46px;
}

.edge-strip-right {
  border-left: 1px solid var(--border-light);
  background: var(--bg-subtle);
  color: var(--accent);
}
.edge-strip-right:hover {
  background: var(--accent-soft);
  width: 48px;
}
.edge-strip-right.has-route {
  background: var(--accent-soft);
  border-left: 2px solid var(--accent);
}

.strip-icon {
  font-size: 16px;
}

.strip-label {
  writing-mode: vertical-rl;
  text-orientation: upright;
  letter-spacing: 3px;
  font-size: 12.5px;
  font-weight: 800;
}

.strip-count {
  writing-mode: vertical-rl;
  font-size: 10.5px;
  padding: 4px 2px;
  border-radius: 99px;
  background: #d1fae5;
  color: #047857;
}

.strip-route-badge {
  writing-mode: vertical-rl;
  font-size: 10.5px;
  padding: 4px 2px;
  border-radius: 99px;
  background: #0284c7;
  color: #ffffff;
}

/* Requirement 6: Draggable Splitters */
.splitter {
  width: 10px;
  flex-shrink: 0;
  cursor: col-resize;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  z-index: 15;
  transition: background 0.15s;
}

.splitter-outer {
  background: transparent;
}

.splitter-inner {
  width: 9px;
  background: var(--bg-subtle);
  border-left: 1px solid var(--border-light);
  border-right: 1px solid var(--border-light);
}

.splitter:hover {
  background: rgba(13, 148, 136, 0.18);
}

.splitter-grip {
  width: 3px;
  height: 44px;
  border-radius: 99px;
  background: var(--border-strong);
  transition: background 0.15s, height 0.15s;
}

.splitter:hover .splitter-grip {
  background: var(--primary);
  height: 64px;
}

/* Map Studio inside Right Drawer */
.map-studio {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  min-width: 320px;
  overflow: hidden;
  background: var(--bg-card);
}

.map-toolbar {
  padding: 8px 12px;
  background: var(--bg-card);
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
}

.view-switch {
  display: inline-flex;
  background: var(--bg-muted);
  padding: 3px;
  border-radius: 9px;
}

.switch-btn {
  padding: 5px 10px;
  border-radius: 7px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 700;
}
.switch-btn.active {
  background: var(--bg-card);
  color: var(--primary-dark);
  box-shadow: var(--shadow-sm);
}

.preset-routes {
  display: flex;
  gap: 5px;
}

.preset-btn {
  padding: 5px 9px;
  border-radius: 8px;
  font-size: 11.5px;
  font-weight: 700;
  background: var(--accent-soft);
  color: var(--accent);
}
.preset-btn:hover {
  filter: brightness(1.06);
}
.preset-btn.pharmacy {
  background: var(--idle-soft);
  color: #10b981;
}
.preset-btn.pharmacy:hover {
  filter: brightness(1.06);
}

.custom-route-bar {
  display: flex;
  align-items: center;
  gap: 4px;
}

.node-select {
  max-width: 112px;
  padding: 4px 6px;
  border: 1px solid var(--border-strong);
  border-radius: 7px;
  font-size: 11px;
  background: var(--bg-subtle);
  color: var(--text-main);
}

.arrow-sep {
  color: var(--text-muted);
  font-weight: 700;
  font-size: 11px;
}

.btn-xs {
  padding: 5px 9px;
  font-size: 11.5px;
}

.collapse-map-btn {
  padding: 5px 9px;
  border-radius: 8px;
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: 11.5px;
  font-weight: 700;
}
.collapse-map-btn:hover {
  color: var(--text-main);
  filter: brightness(1.08);
}

.map-canvas-area {
  flex: 1;
  min-height: 0;
  position: relative;
}

.route-strip {
  background: var(--bg-card);
  border-top: 1px solid var(--border-light);
  padding: 9px 12px;
  display: flex;
  flex-direction: column;
  gap: 7px;
  flex-shrink: 0;
}

.route-summary-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.route-headline {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
  font-size: 12.5px;
}

.route-tag {
  background: var(--accent-soft);
  color: var(--accent);
  font-size: 11px;
  font-weight: 800;
  padding: 2px 7px;
  border-radius: 6px;
}

.route-stats {
  font-size: 11.5px;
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
  gap: 6px;
  overflow-x: auto;
  padding-bottom: 2px;
}

.step-chip {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border-radius: 8px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-light);
  font-size: 11px;
  color: var(--text-secondary);
}
.step-chip:hover {
  border-color: var(--primary);
  color: var(--primary-dark);
}

.step-num {
  width: 16px;
  height: 16px;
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

@media (max-width: 1120px) {
  .visit-tracker {
    display: none;
  }
}
</style>
