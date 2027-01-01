<template>
  <aside class="doctor-panel">
    <div class="panel-header">
      <div>
        <h2 class="panel-title">全院医师实时看板</h2>
        <div class="panel-stats">
          <span class="stat-idle">● 空闲 {{ idleCount }} 位</span>
          <span class="stat-busy">● 忙碌 {{ busyCount }} 位</span>
        </div>
      </div>
      <div class="header-right">
        <span v-if="recommendedIds.length" class="badge badge-ai">AI 标出 {{ recommendedIds.length }}</span>
        <button class="collapse-btn" title="收起医师侧边栏" @click="$emit('close')">‹ 收起</button>
      </div>
    </div>

    <div class="category-tabs">
      <button :class="['cat-tab', { active: category === 'ALL' }]" @click="category = 'ALL'">
        全部科室 ({{ doctors.length }})
      </button>
      <button :class="['cat-tab', { active: category === 'INTERNAL' }]" @click="category = 'INTERNAL'">
        内科 ({{ internalCount }})
      </button>
      <button :class="['cat-tab', { active: category === 'SURGERY' }]" @click="category = 'SURGERY'">
        外科 ({{ surgeryCount }})
      </button>
    </div>

    <div class="filter-bar">
      <button :class="['filter-pill', { active: filter === 'ALL' }]" @click="filter = 'ALL'">
        全部 ({{ categoryDoctors.length }})
      </button>
      <button :class="['filter-pill', { active: filter === 'IDLE' }]" @click="filter = 'IDLE'">
        仅看空闲 ({{ categoryIdleCount }})
      </button>
      <button
        v-if="recommendedIds.length"
        :class="['filter-pill', { active: filter === 'RECOMMENDED' }]"
        @click="filter = 'RECOMMENDED'"
      >
        AI 推荐 ({{ recommendedIds.length }})
      </button>
    </div>

    <div class="doctor-list">
      <div
        v-for="doc in filteredDoctors"
        :key="doc.id"
        :class="['doc-card', { recommended: isRecommended(doc.id), active: selectedDoctorId === doc.id }]"
        @click="$emit('select-doctor', doc)"
      >
        <div class="doc-top">
          <div class="doc-avatar" :style="{ background: doc.avatarColor || '#0d9488' }">
            {{ doc.name.slice(0, 1) }}
          </div>
          <div class="doc-meta">
            <div class="doc-name-row">
              <span class="doc-name">{{ doc.name }}</span>
              <span class="doc-title">{{ doc.title }}</span>
            </div>
            <div class="doc-dept">
              <span :class="['cat-badge', getCategory(doc) === 'SURGERY' ? 'surgery' : 'internal']">
                {{ getCategory(doc) === 'SURGERY' ? '外科' : '内科' }}
              </span>
              {{ doc.departmentName }} · {{ doc.floor }}F {{ doc.roomCode }}
            </div>
          </div>
          <span :class="['badge', doc.status === 'IDLE' ? 'badge-idle' : 'badge-busy']">
            <i :class="['status-dot', doc.status === 'IDLE' ? 'idle' : 'busy']"></i>
            {{ doc.status === 'IDLE' ? '空闲' : '忙碌' }}
          </span>
        </div>

        <div v-if="isRecommended(doc.id)" class="ai-tag-bar">
          ✦ AI 智能体优先推荐 · 点击查看医师详情与路线
        </div>

        <div class="doc-specialty">{{ doc.specialty }}</div>

        <div class="doc-footer">
          <span>候诊 {{ doc.queueCount }} 人 · 约 {{ doc.estWaitMin }} 分钟</span>
          <span class="doc-fee">¥{{ Number(doc.consultationFee).toFixed(0) }}</span>
        </div>
      </div>
    </div>
  </aside>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  doctors: { type: Array, default: () => [] },
  recommendedIds: { type: Array, default: () => [] },
  selectedDoctorId: { type: Number, default: null }
})

defineEmits(['select-doctor', 'close'])

const filter = ref('ALL')
const category = ref('ALL') // ALL | INTERNAL | SURGERY

function getCategory(doc) {
  const dept = doc.departmentName || ''
  if (dept.includes('骨科') || dept.includes('外科') || dept.includes('耳鼻喉') || dept.includes('皮肤')) {
    return 'SURGERY'
  }
  return 'INTERNAL'
}

const idleCount = computed(() => props.doctors.filter((d) => d.status === 'IDLE').length)
const busyCount = computed(() => props.doctors.filter((d) => d.status !== 'IDLE').length)
const internalCount = computed(() => props.doctors.filter((d) => getCategory(d) === 'INTERNAL').length)
const surgeryCount = computed(() => props.doctors.filter((d) => getCategory(d) === 'SURGERY').length)

const categoryDoctors = computed(() => {
  if (category.value === 'ALL') return props.doctors
  return props.doctors.filter((d) => getCategory(d) === category.value)
})

const categoryIdleCount = computed(() => categoryDoctors.value.filter((d) => d.status === 'IDLE').length)

function isRecommended(id) {
  return props.recommendedIds.includes(id)
}

const filteredDoctors = computed(() => {
  let list = [...categoryDoctors.value]
  if (filter.value === 'IDLE') {
    list = list.filter((d) => d.status === 'IDLE')
  } else if (filter.value === 'RECOMMENDED') {
    list = props.doctors.filter((d) => isRecommended(d.id))
  }
  return list.sort((a, b) => {
    const recDiff = Number(isRecommended(b.id)) - Number(isRecommended(a.id))
    if (recDiff !== 0) return recDiff
    const idleDiff = Number(b.status === 'IDLE') - Number(a.status === 'IDLE')
    if (idleDiff !== 0) return idleDiff
    return a.estWaitMin - b.estWaitMin
  })
})
</script>

<style scoped>
.doctor-panel {
  background: var(--bg-card);
  display: flex;
  flex-direction: column;
  height: 100%;
  width: 100%;
  overflow: hidden;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 6px;
}

.collapse-btn {
  padding: 4px 8px;
  border-radius: 7px;
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: 11.5px;
  font-weight: 700;
}
.collapse-btn:hover {
  color: var(--text-main);
  filter: brightness(1.08);
}

.panel-header {
  padding: 14px 16px 10px;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.panel-title {
  font-size: 15px;
  font-weight: 800;
  color: var(--text-main);
}

.panel-stats {
  display: flex;
  gap: 10px;
  font-size: 11.5px;
  margin-top: 3px;
  font-weight: 600;
}

.stat-idle { color: #059669; }
.stat-busy { color: #d97706; }

.category-tabs {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
  padding: 10px 12px 0;
}

.cat-tab {
  padding: 7px 6px;
  border-radius: 9px;
  font-size: 12px;
  font-weight: 700;
  background: var(--bg-muted);
  color: var(--text-secondary);
  border: 1px solid transparent;
}
.cat-tab:hover {
  filter: brightness(1.06);
}
.cat-tab.active {
  background: var(--primary-soft);
  color: var(--primary-dark);
  border-color: var(--primary);
  box-shadow: 0 2px 6px rgba(13, 148, 136, 0.12);
}

.cat-badge {
  display: inline-block;
  font-size: 10px;
  font-weight: 800;
  padding: 1px 5px;
  border-radius: 4px;
  margin-right: 4px;
  vertical-align: middle;
}
.cat-badge.internal {
  background: var(--accent-soft);
  color: var(--accent);
}
.cat-badge.surgery {
  background: rgba(139, 92, 246, 0.16);
  color: #a78bfa;
}

.filter-bar {
  display: flex;
  gap: 6px;
  padding: 9px 12px 10px;
  border-bottom: 1px solid var(--border-light);
  flex-wrap: wrap;
}

.filter-pill {
  padding: 5px 10px;
  border-radius: 99px;
  font-size: 12px;
  font-weight: 600;
  background: var(--bg-muted);
  color: var(--text-secondary);
}
.filter-pill.active {
  background: var(--primary);
  color: #ffffff;
}

.doctor-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.doc-card {
  padding: 12px;
  border-radius: 12px;
  border: 1px solid var(--border-light);
  background: var(--bg-card);
  cursor: pointer;
  transition: all 0.18s ease;
}

.doc-card:hover {
  border-color: var(--primary);
  box-shadow: 0 6px 16px rgba(13, 148, 136, 0.14);
  transform: translateY(-1px);
}

.doc-card.recommended {
  border: 1.5px solid var(--primary);
  background: linear-gradient(180deg, var(--primary-soft) 0%, var(--bg-card) 48%);
  box-shadow: 0 6px 18px rgba(13, 148, 136, 0.16);
}

.doc-card.active {
  border-color: #0284c7;
}

.doc-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.doc-avatar {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  color: #ffffff;
  font-weight: 800;
  font-size: 15px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.doc-meta {
  flex: 1;
  min-width: 0;
}

.doc-name-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.doc-name {
  font-size: 14px;
  font-weight: 800;
  color: var(--text-main);
}

.doc-title {
  font-size: 11px;
  color: var(--text-muted);
}

.doc-dept {
  font-size: 12px;
  color: var(--primary-dark);
  font-weight: 600;
  margin-top: 2px;
}

.ai-tag-bar {
  margin-top: 8px;
  padding: 4px 8px;
  border-radius: 6px;
  background: linear-gradient(90deg, rgba(13, 148, 136, 0.12), rgba(2, 132, 199, 0.1));
  color: #0f766e;
  font-size: 11px;
  font-weight: 700;
}

.doc-specialty {
  margin-top: 8px;
  font-size: 11.5px;
  color: var(--text-secondary);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.doc-footer {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11.5px;
  color: var(--text-muted);
}

.doc-fee {
  font-weight: 800;
  color: var(--primary-dark);
  font-size: 13px;
}
</style>
