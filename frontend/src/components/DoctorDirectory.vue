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

    <div class="filter-bar">
      <button :class="['filter-pill', { active: filter === 'ALL' }]" @click="filter = 'ALL'">
        全部 ({{ doctors.length }})
      </button>
      <button :class="['filter-pill', { active: filter === 'IDLE' }]" @click="filter = 'IDLE'">
        仅看空闲 ({{ idleCount }})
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
            <div class="doc-dept">{{ doc.departmentName }} · {{ doc.floor }}F {{ doc.roomCode }}</div>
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

const idleCount = computed(() => props.doctors.filter((d) => d.status === 'IDLE').length)
const busyCount = computed(() => props.doctors.filter((d) => d.status !== 'IDLE').length)

function isRecommended(id) {
  return props.recommendedIds.includes(id)
}

const filteredDoctors = computed(() => {
  let list = [...props.doctors]
  if (filter.value === 'IDLE') {
    list = list.filter((d) => d.status === 'IDLE')
  } else if (filter.value === 'RECOMMENDED') {
    list = list.filter((d) => isRecommended(d.id))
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
  background: #f1f5f9;
  color: var(--text-secondary);
  font-size: 11.5px;
  font-weight: 700;
}
.collapse-btn:hover {
  background: #e2e8f0;
  color: var(--text-main);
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

.filter-bar {
  display: flex;
  gap: 6px;
  padding: 10px 14px;
  border-bottom: 1px solid #f1f5f9;
  flex-wrap: wrap;
}

.filter-pill {
  padding: 5px 10px;
  border-radius: 99px;
  font-size: 12px;
  font-weight: 600;
  background: #f1f5f9;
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
  background: #ffffff;
  cursor: pointer;
  transition: all 0.18s ease;
}

.doc-card:hover {
  border-color: #5eead4;
  box-shadow: 0 6px 16px rgba(13, 148, 136, 0.1);
  transform: translateY(-1px);
}

.doc-card.recommended {
  border: 1.5px solid #0d9488;
  background: linear-gradient(180deg, #f0fdfa 0%, #ffffff 42%);
  box-shadow: 0 6px 18px rgba(13, 148, 136, 0.14);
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
  border-top: 1px dashed #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11.5px;
  color: var(--text-muted);
}

.doc-fee {
  font-weight: 800;
  color: #0f766e;
  font-size: 13px;
}
</style>
