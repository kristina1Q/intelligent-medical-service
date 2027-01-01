<template>
  <div v-if="doctor" class="modal-backdrop" @click.self="$emit('close')">
    <div class="modal-card">
      <div class="modal-header">
        <div class="header-left">
          <div class="avatar-lg" :style="{ background: doctor.avatarColor || '#0d9488' }">
            {{ doctor.name.slice(0, 1) }}
          </div>
          <div>
            <div class="name-line">
              <h3>{{ doctor.name }}</h3>
              <span class="title-chip">{{ doctor.title }}</span>
              <span :class="['badge', doctor.status === 'IDLE' ? 'badge-idle' : 'badge-busy']">
                <i :class="['status-dot', doctor.status === 'IDLE' ? 'idle' : 'busy']"></i>
                {{ doctor.status === 'IDLE' ? '当前空闲' : '当前忙碌' }}
              </span>
              <span v-if="isRecommended" class="badge badge-ai">✦ AI 智能推荐</span>
            </div>
            <div class="sub-line">
              {{ doctor.departmentName }} · {{ doctor.floor }}F {{ doctor.roomCode }} · 综合评分 ★ {{ doctor.rating }}
            </div>
          </div>
        </div>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>

      <div class="metrics-grid">
        <div class="metric-box">
          <div class="metric-label">当前候诊</div>
          <div class="metric-val">{{ doctor.queueCount }} 人</div>
        </div>
        <div class="metric-box">
          <div class="metric-label">预计等待</div>
          <div class="metric-val highlight">约 {{ doctor.estWaitMin }} 分钟</div>
        </div>
        <div class="metric-box">
          <div class="metric-label">剩余号源</div>
          <div class="metric-val">{{ doctor.remainSlots }} 号</div>
        </div>
        <div class="metric-box">
          <div class="metric-label">挂号费用</div>
          <div class="metric-val fee">¥{{ Number(doctor.consultationFee).toFixed(2) }}</div>
        </div>
      </div>

      <div class="detail-section">
        <div class="section-label">擅长病症</div>
        <p class="section-text">{{ doctor.specialty }}</p>
      </div>

      <div class="detail-section">
        <div class="section-label">医师简介</div>
        <p class="section-text">{{ doctor.bio }}</p>
      </div>

      <div class="detail-section">
        <div class="section-label">挂号备注（可选症状简述）</div>
        <input
          v-model="symptomNote"
          class="symptom-input"
          type="text"
          placeholder="例如：咳嗽发烧两天，伴轻度咽痛"
        />
      </div>

      <div class="modal-actions">
        <button class="btn btn-outline" @click="$emit('preview-route', doctor)">
          🗺️ 查看大厅 → {{ doctor.roomCode }} 路线
        </button>
        <button class="btn btn-ghost" @click="$emit('toggle-status', doctor.id)">
          🔄 模拟切换空闲/忙碌
        </button>
        <button
          class="btn btn-primary"
          :disabled="registering || doctor.remainSlots <= 0"
          @click="$emit('register', { doctor, symptomSummary: symptomNote })"
        >
          {{ registering ? '挂号中...' : `立即挂号并导航前往 ${doctor.roomCode}` }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  doctor: { type: Object, default: null },
  isRecommended: { type: Boolean, default: false },
  defaultSymptom: { type: String, default: '' },
  registering: { type: Boolean, default: false }
})

defineEmits(['close', 'register', 'preview-route', 'toggle-status'])

const symptomNote = ref('')

watch(
  () => props.doctor,
  () => {
    symptomNote.value = props.defaultSymptom || ''
  },
  { immediate: true }
)
</script>

<style scoped>
.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.52);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 20px;
}

.modal-card {
  width: 100%;
  max-width: 620px;
  background: #ffffff;
  border-radius: 20px;
  padding: 24px;
  box-shadow: var(--shadow-lg);
  animation: popIn 0.18s ease;
}

@keyframes popIn {
  from { opacity: 0; transform: scale(0.96) translateY(8px); }
  to { opacity: 1; transform: scale(1) translateY(0); }
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border-light);
}

.header-left {
  display: flex;
  gap: 14px;
  align-items: center;
}

.avatar-lg {
  width: 54px;
  height: 54px;
  border-radius: 16px;
  color: #ffffff;
  font-size: 22px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.name-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.name-line h3 {
  font-size: 20px;
  font-weight: 800;
}

.title-chip {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 6px;
  background: #f1f5f9;
  color: var(--text-secondary);
  font-weight: 600;
}

.sub-line {
  margin-top: 4px;
  font-size: 13px;
  color: var(--text-muted);
}

.close-btn {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: #f1f5f9;
  color: var(--text-secondary);
  font-size: 15px;
}
.close-btn:hover {
  background: #e2e8f0;
  color: var(--text-main);
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin: 18px 0;
}

.metric-box {
  background: #f8fafc;
  border: 1px solid var(--border-light);
  border-radius: 12px;
  padding: 12px;
  text-align: center;
}

.metric-label {
  font-size: 11.5px;
  color: var(--text-muted);
}

.metric-val {
  font-size: 16px;
  font-weight: 800;
  margin-top: 4px;
  color: var(--text-main);
}

.metric-val.highlight { color: #059669; }
.metric-val.fee { color: #0284c7; }

.detail-section {
  margin-bottom: 14px;
}

.section-label {
  font-size: 12px;
  font-weight: 700;
  color: var(--text-muted);
  margin-bottom: 5px;
}

.section-text {
  font-size: 13.5px;
  line-height: 1.6;
  color: var(--text-main);
  background: #f8fafc;
  padding: 10px 12px;
  border-radius: 10px;
}

.symptom-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid var(--border-strong);
  border-radius: 10px;
  font-size: 13.5px;
}
.symptom-input:focus {
  border-color: var(--primary);
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid var(--border-light);
}
</style>
