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
      <svg viewBox="-21 -12 42 25" class="blueprint-svg" preserveAspectRatio="xMidYMid meet">
        <defs>
          <pattern id="bpGrid" width="2" height="2" patternUnits="userSpaceOnUse">
            <path d="M 2 0 L 0 0 0 2" fill="none" stroke="#e2e8f0" stroke-width="0.06" />
          </pattern>
          <marker id="arrowHead" markerWidth="6" markerHeight="6" refX="3" refY="3" orient="auto">
            <path d="M0,0 L6,3 L0,6 Z" fill="#0284c7" />
          </marker>
        </defs>

        <!-- Building Outer Shell -->
        <rect x="-20" y="-11" width="40" height="23" rx="1.2" fill="#f8fafc" stroke="#94a3b8" stroke-width="0.22" />
        <rect x="-20" y="-11" width="40" height="23" rx="1.2" fill="url(#bpGrid)" />

        <!-- Central Main Corridor -->
        <rect x="-18.5" y="-2.2" width="37" height="4.4" rx="0.4" fill="#eef6ff" stroke="#cbd5e1" stroke-width="0.12" />
        <text x="-17.6" y="0.35" font-size="0.82" fill="#64748b" font-weight="600">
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
            :stroke-width="isRoomRecommended(node) ? 0.34 : 0.16"
          />

          <!-- Door marker facing central corridor -->
          <rect
            v-if="node.nodeType !== 'STAIR'"
            :x="node.x - 0.7"
            :y="node.z < 0 ? node.z + node.depth / 2 - 0.15 : node.z - node.depth / 2 - 0.15"
            width="1.4"
            height="0.3"
            fill="#ffffff"
            stroke="#0f766e"
            stroke-width="0.08"
          />

          <!-- Room code & name -->
          <text
            :x="node.x"
            :y="node.z - (doctorOf(node) ? 0.85 : 0.2)"
            text-anchor="middle"
            font-size="0.86"
            font-weight="700"
            fill="#0f172a"
          >
            {{ shortRoomTitle(node) }}
          </text>

          <!-- Doctor live status inside clinic room -->
          <template v-if="doctorOf(node)">
            <text
              :x="node.x"
              :y="node.z + 0.35"
              text-anchor="middle"
              font-size="0.72"
              font-weight="600"
              fill="#334155"
            >
              {{ doctorOf(node).name }} · {{ doctorOf(node).title.slice(0, 2) }}
            </text>
            <rect
              :x="node.x - 1.85"
              :y="node.z + 0.85"
              width="3.7"
              height="1.15"
              rx="0.55"
              :fill="doctorOf(node).status === 'IDLE' ? '#10b981' : '#f59e0b'"
            />
            <text
              :x="node.x"
              :y="node.z + 1.65"
              text-anchor="middle"
              font-size="0.68"
              font-weight="700"
              fill="#ffffff"
            >
              {{ isRoomRecommended(node) ? '★ AI推荐空闲' : (doctorOf(node).status === 'IDLE' ? '● 空闲' : '● 忙碌') }}
            </text>
          </template>

          <text
            v-else
            :x="node.x"
            :y="node.z + 0.95"
            text-anchor="middle"
            font-size="0.62"
            fill="#64748b"
          >
            {{ node.roomCode || node.nodeType }}
          </text>
        </g>

        <!-- Active Floor Route Segments -->
        <g v-for="(seg, idx) in floorRouteSegments" :key="idx">
          <polyline
            :points="seg.pointsStr"
            fill="none"
            stroke="#bae6fd"
            stroke-width="0.95"
            stroke-linecap="round"
            stroke-linejoin="round"
          />
          <polyline
            :points="seg.pointsStr"
            fill="none"
            stroke="#0284c7"
            stroke-width="0.42"
            stroke-dasharray="0.9 0.55"
            stroke-linecap="round"
            stroke-linejoin="round"
            class="animated-path"
          />
        </g>

        <!-- Start / End Pins if on this floor -->
        <g v-if="routeStartOnFloor">
          <circle :cx="routeStartOnFloor.x" :cy="routeStartOnFloor.z" r="0.72" fill="#10b981" stroke="#ffffff" stroke-width="0.2" />
          <text :x="routeStartOnFloor.x" :y="routeStartOnFloor.z - 1.1" text-anchor="middle" font-size="0.82" font-weight="800" fill="#047857">
            起点
          </text>
        </g>

        <g v-if="routeEndOnFloor">
          <circle :cx="routeEndOnFloor.x" :cy="routeEndOnFloor.z" r="0.8" fill="#ef4444" stroke="#ffffff" stroke-width="0.2" />
          <text :x="routeEndOnFloor.x" :y="routeEndOnFloor.z - 1.15" text-anchor="middle" font-size="0.85" font-weight="800" fill="#b91c1c">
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
            :x="floorTransferHint.x - 4.2"
            :y="floorTransferHint.z - 2.9"
            width="8.4"
            height="1.75"
            rx="0.85"
            fill="#4f46e5"
            stroke="#ffffff"
            stroke-width="0.16"
          />
          <text
            :x="floorTransferHint.x"
            :y="floorTransferHint.z - 1.75"
            text-anchor="middle"
            font-size="0.72"
            font-weight="700"
            fill="#ffffff"
          >
            {{ floorTransferHint.label }}
          </text>
        </g>
      </svg>
    </div>

    <div class="blueprint-footer">
      <span>当前图层：<strong>{{ activeFloorMeta.title }}</strong>（点击任意诊室可查看医师详情）</span>
      <span v-if="floorTransferHint" class="jump-hint" @click="currentFloor = floorTransferHint.nextFloor">
        👉 点击切换至 {{ floorTransferHint.nextFloor }}F 查看后续路线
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
  routePlan: { type: Object, default: null }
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

function isRoomRecommended(node) {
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
        nextFloor,
        label: `🛗 乘电梯${dir}至 ${nextFloor}F →`
      }
    }
  }
  return null
})

function roomFill(node) {
  if (isRoomRecommended(node)) return '#ccfbf1'
  const doc = doctorOf(node)
  if (doc) return doc.status === 'IDLE' ? '#ecfdf5' : '#fffbeb'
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
  if (isRoomRecommended(node)) return '#0d9488'
  const doc = doctorOf(node)
  if (doc) return doc.status === 'IDLE' ? '#10b981' : '#f59e0b'
  if (node.nodeType === 'PHARMACY') return '#059669'
  if (node.nodeType === 'ELEVATOR') return '#4f46e5'
  return '#94a3b8'
}

function shortRoomTitle(node) {
  return node.name.replace(/^[123]F\s*/, '')
}

// Auto switch to the start floor whenever a new route arrives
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
  background: #ffffff;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.floor-tabs {
  padding: 10px 14px;
  background: #f8fafc;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.floor-tab {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 12px;
  border-radius: 10px;
  background: #ffffff;
  border: 1px solid var(--border-strong);
  color: var(--text-secondary);
  font-size: 12.5px;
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
  background: #e0f2fe;
  color: #0369a1;
}

.floor-tab.active .route-dot {
  background: rgba(255, 255, 255, 0.22);
  color: #ffffff;
}

.blueprint-stage {
  flex: 1;
  padding: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #f1f5f9;
}

.blueprint-svg {
  width: 100%;
  height: 100%;
  max-height: 100%;
}

.room-group {
  cursor: pointer;
  transition: opacity 0.15s;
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
  from { stroke-dashoffset: 2.9; }
  to { stroke-dashoffset: 0; }
}

.blueprint-footer {
  padding: 9px 14px;
  border-top: 1px solid var(--border-light);
  background: #ffffff;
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
