<template>
  <div class="map2d-wrap">
    <div class="floor-tabs">
      <button
        v-for="fl in floorsList"
        :key="fl.floor"
        :class="['floor-tab', { active: currentFloor === fl.floor, hasRoute: routeFloors.includes(fl.floor) }]"
        @click="currentFloor = fl.floor"
      >
        <span class="fl-num">{{ fl.floor }}F</span>
        <span class="fl-name">{{ fl.shortName }}</span>
        <span v-if="routeFloors.includes(fl.floor)" class="route-dot" title="当前路线途经此楼层">路线</span>
      </button>
    </div>

    <div class="blueprint-stage">
      <svg viewBox="-21 -12.4 42 25.4" class="blueprint-svg" preserveAspectRatio="xMidYMid meet">
        <defs>
          <pattern id="bpGrid" width="2" height="2" patternUnits="userSpaceOnUse">
            <path d="M 2 0 L 0 0 0 2" fill="none" :stroke="isDark ? '#1e304d' : '#e2e8f0'" stroke-width="0.06" />
          </pattern>
          <clipPath
            v-for="node in floorRooms"
            :key="'clip-' + node.nodeId"
            :id="'clip-' + node.nodeId"
          >
            <rect
              :x="node.x - node.width / 2 + 0.18"
              :y="node.z - node.depth / 2 + 0.14"
              :width="Math.max(0.5, node.width - 0.36)"
              :height="Math.max(0.5, node.depth - 0.28)"
              rx="0.4"
            />
          </clipPath>
        </defs>

        <!-- Building Outer Shell -->
        <rect x="-20" y="-11" width="40" height="23" rx="1.2" :fill="isDark ? '#0f1b2e' : '#f8fafc'" :stroke="isDark ? '#334155' : '#94a3b8'" stroke-width="0.22" />
        <rect x="-20" y="-11" width="40" height="23" rx="1.2" fill="url(#bpGrid)" />

        <!-- Central Main Corridor -->
        <rect x="-18.5" y="-2.2" width="37" height="4.4" rx="0.4" :fill="isDark ? '#162742' : '#eef6ff'" :stroke="isDark ? '#2a3f63' : '#cbd5e1'" stroke-width="0.12" />
        <text x="-17.6" y="0.28" font-size="0.68" :fill="isDark ? '#94a3b8' : '#64748b'" font-weight="600">
          {{ currentFloor }}F 中央主走廊
        </text>

        <!-- Rooms on active floor -->
        <g
          v-for="node in floorRooms"
          :key="node.nodeId"
          class="room-group"
          @click="$emit('room-click', node)"
        >
          <rect
            :x="node.x - node.width / 2"
            :y="node.z - node.depth / 2"
            :width="node.width"
            :height="node.depth"
            rx="0.55"
            :fill="roomFill(node)"
            :stroke="roomStroke(node)"
            :stroke-width="isRoomHighlighted(node) ? 0.34 : 0.16"
          />

          <!-- Door marker facing central corridor -->
          <rect
            v-if="node.nodeType !== 'STAIR'"
            :x="node.x - 0.65"
            :y="node.z < 0 ? node.z + node.depth / 2 - 0.14 : node.z - node.depth / 2 - 0.14"
            width="1.3"
            height="0.28"
            fill="#ffffff"
            stroke="#0f766e"
            stroke-width="0.08"
          />

          <!-- Clipped room text content so text NEVER overflows outside its room box -->
          <g :clip-path="`url(#clip-${node.nodeId})`">
            <!-- Room title -->
            <text
              :x="node.x"
              :y="node.z - (doctorOf(node) ? 1.05 : 0.25)"
              text-anchor="middle"
              :font-size="roomTitleFontSize(node)"
              font-weight="700"
              :fill="isDark ? '#f1f5f9' : '#0f172a'"
            >
              {{ shortRoomTitle(node) }}
            </text>

            <!-- Doctor live status inside clinic room -->
            <template v-if="doctorOf(node)">
              <text
                :x="node.x"
                :y="node.z + 0.18"
                text-anchor="middle"
                font-size="0.58"
                font-weight="600"
                :fill="isDark ? '#cbd5e1' : '#334155'"
              >
                {{ doctorOf(node).name }} · {{ shortTitle(doctorOf(node).title) }}
              </text>
              <rect
                :x="node.x - Math.min(2.15, (node.width - 0.9) / 2)"
                :y="node.z + 0.72"
                :width="Math.min(4.3, node.width - 0.9)"
                height="1.08"
                rx="0.54"
                :fill="doctorOf(node).status === 'IDLE' ? '#10b981' : '#f59e0b'"
              />
              <text
                :x="node.x"
                :y="node.z + 1.46"
                text-anchor="middle"
                font-size="0.54"
                font-weight="700"
                fill="#ffffff"
              >
                {{ roomBadgeText(node) }}
              </text>
            </template>

            <text
              v-else
              :x="node.x"
              :y="node.z + 0.85"
              text-anchor="middle"
              font-size="0.52"
              fill="#64748b"
            >
              {{ shortRoomSub(node) }}
            </text>
          </g>
        </g>

        <!-- Active Floor Route Segments -->
        <g v-for="(seg, idx) in floorRouteSegments" :key="idx">
          <polyline
            :points="seg.pointsStr"
            fill="none"
            stroke="#bae6fd"
            stroke-width="0.82"
            stroke-linecap="round"
            stroke-linejoin="round"
          />
          <polyline
            :points="seg.pointsStr"
            fill="none"
            stroke="#0284c7"
            stroke-width="0.36"
            stroke-dasharray="0.85 0.5"
            stroke-linecap="round"
            stroke-linejoin="round"
            class="animated-path"
          />
        </g>

        <!-- Start Pin placed cleanly outside room center so it never covers room labels -->
        <g v-if="routeStartOnFloor">
          <circle
            :cx="routeStartOnFloor.x"
            :cy="pinDotY(routeStartOnFloor)"
            r="0.56"
            fill="#10b981"
            stroke="#ffffff"
            stroke-width="0.18"
          />
          <rect
            :x="routeStartOnFloor.x - 1.55"
            :y="pinBadgeY(routeStartOnFloor)"
            width="3.1"
            height="1.15"
            rx="0.55"
            fill="#059669"
            stroke="#ffffff"
            stroke-width="0.12"
          />
          <text
            :x="routeStartOnFloor.x"
            :y="pinBadgeY(routeStartOnFloor) + 0.8"
            text-anchor="middle"
            font-size="0.6"
            font-weight="800"
            fill="#ffffff"
          >
            起点
          </text>
        </g>

        <!-- End Pin placed cleanly outside room text -->
        <g v-if="routeEndOnFloor">
          <circle
            :cx="routeEndOnFloor.x"
            :cy="pinDotY(routeEndOnFloor)"
            r="0.6"
            fill="#ef4444"
            stroke="#ffffff"
            stroke-width="0.18"
          />
          <rect
            :x="routeEndOnFloor.x - 1.85"
            :y="pinBadgeY(routeEndOnFloor)"
            width="3.7"
            height="1.15"
            rx="0.55"
            fill="#dc2626"
            stroke="#ffffff"
            stroke-width="0.12"
          />
          <text
            :x="routeEndOnFloor.x"
            :y="pinBadgeY(routeEndOnFloor) + 0.8"
            text-anchor="middle"
            font-size="0.6"
            font-weight="800"
            fill="#ffffff"
          >
            目的地
          </text>
        </g>

        <!-- Elevator Transfer Callout Button -->
        <g
          v-if="floorTransferHint"
          class="transfer-badge"
          @click="currentFloor = floorTransferHint.nextFloor"
        >
          <rect
            :x="floorTransferHint.x - 3.9"
            :y="floorTransferHint.z - floorTransferHint.depth / 2 - 1.45"
            width="7.8"
            height="1.35"
            rx="0.65"
            fill="#4f46e5"
            stroke="#ffffff"
            stroke-width="0.14"
          />
          <text
            :x="floorTransferHint.x"
            :y="floorTransferHint.z - floorTransferHint.depth / 2 - 0.56"
            text-anchor="middle"
            font-size="0.6"
            font-weight="700"
            fill="#ffffff"
          >
            {{ floorTransferHint.label }}
          </text>
        </g>
      </svg>
    </div>

    <div class="blueprint-footer">
      <span>当前图层：<strong>{{ activeFloorMeta.title }}</strong>（点击诊室查看详情）</span>
      <span v-if="floorTransferHint" class="jump-hint" @click="currentFloor = floorTransferHint.nextFloor">
        👉 切换至 {{ floorTransferHint.nextFloor }}F 查看后续路线
      </span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  mapData: { type: Object, default: null },
  doctors: { type: Array, default: () => [] },
  recommendedIds: { type: Array, default: () => [] },
  routePlan: { type: Object, default: null },
  isDark: { type: Boolean, default: false }
})

defineEmits(['room-click'])

const currentFloor = ref(1)

const floorsList = [
  { floor: 1, shortName: '门诊大厅 · 药房', title: '1F 门诊大厅与中心取药房' },
  { floor: 2, shortName: '内科诊区 · 检验', title: '2F 内科综合诊区与检验中心' },
  { floor: 3, shortName: '外科专科 · 影像', title: '3F 外科专科与 CT/B超 影像中心' }
]

const activeFloorMeta = computed(() => floorsList.find((f) => f.floor === currentFloor.value) || floorsList[0])

const docMap = computed(() => {
  const m = {}
  for (const d of props.doctors || []) {
    m[d.nodeId] = d
  }
  return m
})

function doctorOf(node) {
  return docMap.value[node.nodeId] || null
}

// Fix #2: When a route is active (especially pharmacy route), ONLY highlight the route's endpoints — never unrelated clinics!
function isRoomHighlighted(node) {
  if (props.routePlan) {
    return node.nodeId === props.routePlan.toNodeId || node.nodeId === props.routePlan.fromNodeId
  }
  const doc = doctorOf(node)
  return Boolean(doc && props.recommendedIds.includes(doc.id))
}

function isRoomRecommendedBadge(node) {
  if (props.routePlan?.toNodeId === 'F1_PHARMACY') {
    return false
  }
  if (props.routePlan) {
    return node.nodeId === props.routePlan.toNodeId
  }
  const doc = doctorOf(node)
  return Boolean(doc && props.recommendedIds.includes(doc.id))
}

const floorRooms = computed(() => {
  return (props.mapData?.nodes || []).filter(
    (n) => n.floor === currentFloor.value && n.nodeType !== 'CORRIDOR'
  )
})

const routeFloors = computed(() => props.routePlan?.involvedFloors || [])

const floorRouteSegments = computed(() => {
  const nodes = props.routePlan?.pathNodes || []
  if (nodes.length < 2) return []
  const segments = []
  let current = []
  for (const n of nodes) {
    if (n.floor === currentFloor.value) {
      current.push(`${n.x},${n.z}`)
    } else if (current.length > 0) {
      if (current.length >= 2) segments.push({ pointsStr: current.join(' ') })
      current = []
    }
  }
  if (current.length >= 2) {
    segments.push({ pointsStr: current.join(' ') })
  }
  return segments
})

const routeStartOnFloor = computed(() => {
  const nodes = props.routePlan?.pathNodes || []
  if (!nodes.length) return null
  return nodes[0].floor === currentFloor.value ? nodes[0] : null
})

const routeEndOnFloor = computed(() => {
  const nodes = props.routePlan?.pathNodes || []
  if (!nodes.length) return null
  const last = nodes[nodes.length - 1]
  return last.floor === currentFloor.value ? last : null
})

const floorTransferHint = computed(() => {
  const nodes = props.routePlan?.pathNodes || []
  for (let i = 0; i < nodes.length - 1; i++) {
    if (nodes[i].floor === currentFloor.value && nodes[i + 1].floor !== currentFloor.value) {
      const nextFloor = nodes[i + 1].floor
      const dir = nextFloor > currentFloor.value ? '上行' : '下行'
      return {
        x: nodes[i].x,
        z: nodes[i].z,
        depth: nodes[i].depth || 4.6,
        nextFloor,
        label: `🛗 乘电梯${dir}至 ${nextFloor}F →`
      }
    }
  }
  return null
})

function pinDotY(node) {
  const halfD = (node.depth || 4.4) / 2
  return node.z < 0 ? node.z + halfD : node.z - halfD
}

function pinBadgeY(node) {
  const halfD = (node.depth || 4.4) / 2
  return node.z < 0 ? node.z - halfD - 1.38 : node.z + halfD + 0.24
}

function roomTitleFontSize(node) {
  if (node.width <= 3.6) return 0.52
  if (node.width <= 5.2) return 0.58
  return 0.64
}

function shortRoomTitle(node) {
  if (node.nodeType === 'STAIR') return '楼梯间'
  if (node.nodeType === 'ELEVATOR') return '主电梯'
  return node.name
    .replace(/^[123]F\s*/, '')
    .replace('诊室', '')
    .replace('专家室', '专家')
    .replace('门诊大厅入口', '门诊大厅')
    .replace('一楼候诊休息区', '候诊休息区')
    .replace('心血管内科', '心内科')
    .replace('全科门诊', '全科')
    .replace('检验科/抽血室', '检验抽血')
    .replace('影像科 (CT/B超)', '影像 CT/B超')
    .trim()
}

function shortRoomSub(node) {
  if (node.nodeType === 'STAIR') return `${node.floor}F`
  if (node.nodeType === 'ELEVATOR') return `电梯${node.floor}F`
  return node.roomCode || ''
}

function shortTitle(title) {
  if (!title) return ''
  if (title.includes('副主任')) return '副主任'
  if (title.includes('主任')) return '主任'
  if (title.includes('主治')) return '主治'
  return title.slice(0, 2)
}

function roomBadgeText(node) {
  const doc = doctorOf(node)
  if (!doc) return ''
  if (isRoomRecommendedBadge(node)) return '★ 推荐空闲'
  return doc.status === 'IDLE' ? '● 空闲' : '● 忙碌'
}

function roomFill(node) {
  if (props.isDark) {
    if (isRoomHighlighted(node)) {
      return node.nodeType === 'PHARMACY' ? '#0d3b32' : '#113a45'
    }
    const doc = doctorOf(node)
    if (doc) return doc.status === 'IDLE' ? '#102d2a' : '#2d2314'
    switch (node.nodeType) {
      case 'LOBBY': return '#132a45'
      case 'PHARMACY': return '#0f332c'
      case 'ER': return '#381922'
      case 'ELEVATOR': return '#1e244d'
      case 'STAIR': return '#261e45'
      case 'BILLING': return '#2f2616'
      default: return '#16243a'
    }
  }
  if (isRoomHighlighted(node)) {
    return node.nodeType === 'PHARMACY' ? '#a7f3d0' : '#ccfbf1'
  }
  const doc = doctorOf(node)
  if (doc) return doc.status === 'IDLE' ? '#f0fdf4' : '#fffbeb'
  switch (node.nodeType) {
    case 'LOBBY': return '#e0f2fe'
    case 'PHARMACY': return '#d1fae5'
    case 'ER': return '#fee2e2'
    case 'ELEVATOR': return '#e0e7ff'
    case 'STAIR': return '#ede9fe'
    case 'BILLING': return '#fef3c7'
    default: return '#f1f5f9'
  }
}

function roomStroke(node) {
  if (isRoomHighlighted(node)) return '#0d9488'
  const doc = doctorOf(node)
  if (doc) return doc.status === 'IDLE' ? '#34d399' : '#f59e0b'
  if (node.nodeType === 'PHARMACY') return '#059669'
  if (node.nodeType === 'ELEVATOR') return '#4f46e5'
  return '#94a3b8'
}

watch(
  () => props.routePlan,
  (r) => {
    if (r?.pathNodes?.length) {
      currentFloor.value = r.pathNodes[0].floor
    }
  }
)

defineExpose({
  setFloor(f) {
    if (f >= 1 && f <= 3) currentFloor.value = f
  }
})
</script>

<style scoped>
.map2d-wrap {
  width: 100%;
  height: 100%;
  background: var(--bg-card);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.floor-tabs {
  padding: 9px 12px;
  background: var(--bg-subtle);
  border-bottom: 1px solid var(--border-light);
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.floor-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 11px;
  border-radius: 10px;
  background: var(--bg-card);
  border: 1px solid var(--border-strong);
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 700;
}

.floor-tab.active {
  background: linear-gradient(135deg, #0d9488, #0f766e);
  border-color: #0d9488;
  color: #ffffff;
}

.fl-num {
  font-weight: 900;
}

.route-dot {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 99px;
  background: var(--accent-soft);
  color: var(--accent);
}

.floor-tab.active .route-dot {
  background: rgba(255, 255, 255, 0.22);
  color: #ffffff;
}

.blueprint-stage {
  flex: 1;
  padding: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: var(--bg-muted);
}

.blueprint-svg {
  width: 100%;
  height: 100%;
  max-height: 100%;
}

.room-group {
  cursor: pointer;
}
.room-group:hover rect {
  filter: brightness(0.96);
}

.transfer-badge {
  cursor: pointer;
}

.animated-path {
  animation: march 1.1s linear infinite;
}

@keyframes march {
  from { stroke-dashoffset: 2.7; }
  to { stroke-dashoffset: 0; }
}

.blueprint-footer {
  padding: 8px 12px;
  border-top: 1px solid var(--border-light);
  background: var(--bg-card);
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: var(--text-secondary);
}

.jump-hint {
  color: #4f46e5;
  font-weight: 700;
  cursor: pointer;
}
.jump-hint:hover {
  text-decoration: underline;
}
</style>
