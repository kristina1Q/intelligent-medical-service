<template>
  <section class="chat-panel">
    <div class="chat-header">
      <div class="agent-id">
        <div class="agent-avatar">AI</div>
        <div>
          <div class="agent-name">智配医 AI 智能体</div>
          <div class="agent-sub">已接入本院地形 · 医师排班 · 挂号缴费 · 药品库</div>
        </div>
      </div>
      <button class="btn btn-ghost clear-btn" title="清空历史记录" @click="$emit('clear-history')">清空</button>
    </div>

    <div ref="scrollBox" class="chat-messages">
      <div
        v-for="(msg, index) in messages"
        :key="msg.id || index"
        :class="['msg-row', msg.role]"
      >
        <div class="msg-bubble">
          <div v-if="msg.meta?.emergencyAlert" class="emergency-banner">
            ⚠️ 危急重症红线预警 · 请立即前往 1F 急诊绿色通道
          </div>

          <div class="msg-text" v-html="formatMarkdown(msg.content)"></div>

          <!-- Recommended Idle Doctors Cards inside chat -->
          <div v-if="msg.meta?.recommendedDoctors?.length" class="embedded-section">
            <div class="embedded-title">✦ AI 自动推荐医师（点击查看详情与挂号）</div>
            <div class="rec-doc-list">
              <div
                v-for="doc in msg.meta.recommendedDoctors"
                :key="doc.id"
                class="rec-doc-card"
                @click="$emit('select-doctor', doc)"
              >
                <div class="rec-doc-left">
                  <div class="rec-doc-name">
                    <strong>{{ doc.name }}</strong>
                    <span>{{ doc.title }}</span>
                    <span :class="['badge', doc.status === 'IDLE' ? 'badge-idle' : 'badge-busy']">
                      {{ doc.status === 'IDLE' ? '空闲推荐' : '忙碌' }}
                    </span>
                  </div>
                  <div class="rec-doc-info">
                    {{ doc.departmentName }} · {{ doc.floor }}F {{ doc.roomCode }} · 约等 {{ doc.estWaitMin }} 分钟 · ¥{{ Number(doc.consultationFee).toFixed(0) }}
                  </div>
                </div>
                <span class="rec-arrow">查看详情 →</span>
              </div>
            </div>
          </div>

          <!-- Route Card inside chat -->
          <div v-if="msg.meta?.routePlan" class="embedded-section">
            <div class="route-card">
              <div class="route-card-top">
                <div>
                  <div class="route-card-title">🗺️ {{ msg.meta.routePlan.routeLabel }}</div>
                  <div class="route-card-sub">
                    全程约 {{ msg.meta.routePlan.totalDistanceM }} 米 · 预计 {{ msg.meta.routePlan.estimatedWalkSec }} 秒 · 途经 {{ msg.meta.routePlan.involvedFloors?.map(f => f + 'F').join(' → ') }}
                  </div>
                </div>
                <button class="btn btn-accent btn-sm" @click="$emit('apply-route', msg.meta.routePlan)">
                  🗺️ 查看路线
                </button>
              </div>
            </div>
          </div>

          <!-- Prescription Card inside chat -->
          <div v-if="msg.meta?.prescription" class="embedded-section">
            <div class="rx-card">
              <div class="rx-card-header">
                <div>
                  <div class="rx-title">💊 电子处方用药功效与金额</div>
                  <div class="rx-sub">{{ msg.meta.prescription.diagnosis }} · {{ msg.meta.prescription.pharmacyWindow }}</div>
                </div>
                <span :class="['badge', msg.meta.prescription.payStatus === 'PAID' ? 'badge-paid' : 'badge-unpaid']">
                  {{ msg.meta.prescription.payStatus === 'PAID' ? '已缴费' : '待在线缴费' }}
                </span>
              </div>
              <div class="rx-items">
                <div v-for="(item, i) in msg.meta.prescription.items" :key="i" class="rx-item">
                  <div class="rx-item-head">
                    <strong>{{ item.drugName }}</strong>
                    <span class="rx-item-price">¥{{ Number(item.subtotal).toFixed(2) }}</span>
                  </div>
                  <div class="rx-item-eff">功效：{{ item.efficacy }}</div>
                </div>
              </div>
              <div class="rx-card-footer">
                <span>合计：<strong class="rx-total">¥{{ Number(msg.meta.prescription.totalAmount).toFixed(2) }}</strong></span>
                <button class="btn btn-primary btn-sm" @click="$emit('open-payment', msg.meta.prescription)">
                  {{ msg.meta.prescription.payStatus === 'PAID' ? '查看缴费凭证' : '立即在线缴费' }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-if="sending" class="msg-row assistant">
        <div class="msg-bubble typing-bubble">
          <span class="dot"></span><span class="dot"></span><span class="dot"></span>
          <span class="typing-text">正在分析</span>
        </div>
      </div>
    </div>

    <div class="quick-chips">
      <button
        v-for="(q, idx) in quickReplies"
        :key="idx"
        class="quick-chip"
        :disabled="sending"
        @click="sendQuick(q)"
      >
        {{ q }}
      </button>
    </div>

    <form class="chat-input-bar" @submit.prevent="submitMessage">
      <input
        v-model="draft"
        type="text"
        placeholder="描述症状、询问路线、或咨询药品功效与缴费..."
        :disabled="sending"
      />
      <button type="submit" class="btn btn-primary send-btn" :disabled="sending || !draft.trim()">
        发送
      </button>
    </form>
  </section>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'

const props = defineProps({
  messages: { type: Array, default: () => [] },
  quickReplies: { type: Array, default: () => [] },
  sending: { type: Boolean, default: false }
})

const emit = defineEmits(['send', 'select-doctor', 'apply-route', 'open-payment', 'clear-history'])

const draft = ref('')
const scrollBox = ref(null)

function submitMessage() {
  const text = draft.value.trim()
  if (!text || props.sending) return
  draft.value = ''
  emit('send', text)
}

function sendQuick(text) {
  if (props.sending) return
  emit('send', text)
}

function formatMarkdown(raw) {
  if (!raw) return ''
  let safe = raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  safe = safe.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
  safe = safe.replace(/\*(.+?)\*/g, '<em>$1</em>')
  safe = safe.replace(/\n/g, '<br/>')
  return safe
}

watch(
  () => [props.messages.length, props.sending],
  async () => {
    await nextTick()
    if (scrollBox.value) {
      scrollBox.value.scrollTop = scrollBox.value.scrollHeight
    }
  }
)
</script>

<style scoped>
.chat-panel {
  background: var(--bg-card);
  border-left: 1px solid var(--border-light);
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

.chat-header {
  padding: 13px 16px;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.agent-id {
  display: flex;
  align-items: center;
  gap: 10px;
}

.agent-avatar {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  background: linear-gradient(135deg, #0d9488, #0284c7);
  color: #ffffff;
  font-weight: 900;
  font-size: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.agent-name {
  font-size: 14.5px;
  font-weight: 800;
}

.agent-sub {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
}

.clear-btn {
  padding: 5px 9px;
  font-size: 12px;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: var(--bg-subtle);
}

.msg-row {
  display: flex;
}

.msg-row.user {
  justify-content: flex-end;
}

.msg-row.assistant {
  justify-content: flex-start;
}

.msg-bubble {
  max-width: 92%;
  padding: 11px 14px;
  border-radius: 14px;
  font-size: 13px;
  line-height: 1.62;
  word-break: break-word;
}

.msg-row.user .msg-bubble {
  background: linear-gradient(135deg, #0d9488, #0f766e);
  color: #ffffff;
  border-bottom-right-radius: 4px;
}

.msg-row.assistant .msg-bubble {
  background: var(--bg-card);
  color: var(--text-main);
  border: 1px solid var(--border-light);
  border-bottom-left-radius: 4px;
  box-shadow: var(--shadow-sm);
}

.emergency-banner {
  background: #fef2f2;
  border: 1px solid #fca5a5;
  color: #b91c1c;
  font-weight: 800;
  font-size: 12px;
  padding: 7px 10px;
  border-radius: 8px;
  margin-bottom: 8px;
}

.embedded-section {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e2e8f0;
}

.embedded-title {
  font-size: 11.5px;
  font-weight: 800;
  color: #0f766e;
  margin-bottom: 7px;
}

.rec-doc-list {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.rec-doc-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 9px 10px;
  border-radius: 10px;
  background: var(--primary-soft);
  border: 1px solid var(--primary);
  cursor: pointer;
  transition: all 0.16s;
}
.rec-doc-card:hover {
  filter: brightness(1.06);
  transform: translateX(2px);
}

.rec-doc-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

.rec-doc-name span:nth-child(2) {
  font-size: 11px;
  color: var(--text-muted);
}

.rec-doc-info {
  font-size: 11.5px;
  color: var(--text-secondary);
  margin-top: 3px;
}

.rec-arrow {
  font-size: 11.5px;
  font-weight: 700;
  color: var(--primary-dark);
  white-space: nowrap;
}

.route-card {
  background: var(--accent-soft);
  border: 1px solid var(--accent);
  border-radius: 10px;
  padding: 9px 11px;
}

.route-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.route-card-title {
  font-size: 12.5px;
  font-weight: 800;
  color: var(--accent);
}

.route-card-sub {
  font-size: 11px;
  color: var(--text-secondary);
  margin-top: 2px;
}

.rx-card {
  background: var(--busy-soft);
  border: 1px solid rgba(245, 158, 11, 0.45);
  border-radius: 10px;
  padding: 10px 11px;
}

.rx-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
}

.rx-title {
  font-size: 12.5px;
  font-weight: 800;
  color: var(--text-main);
}

.rx-sub {
  font-size: 11px;
  color: var(--text-secondary);
  margin-top: 2px;
}

.rx-items {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.rx-item {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 7px 9px;
  border: 1px solid var(--border-light);
}

.rx-item-head {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
}

.rx-item-price {
  font-weight: 800;
  color: #dc2626;
}

.rx-item-eff {
  font-size: 11.5px;
  color: var(--text-secondary);
  margin-top: 3px;
}

.rx-card-footer {
  margin-top: 9px;
  padding-top: 8px;
  border-top: 1px dashed #fcd34d;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12.5px;
}

.rx-total {
  color: #dc2626;
  font-size: 15px;
}

.btn-sm {
  padding: 5px 10px;
  font-size: 11.5px;
}

.typing-bubble {
  display: flex;
  align-items: center;
  gap: 5px;
}

.typing-text {
  font-size: 12px;
  color: var(--text-muted);
  margin-left: 4px;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--primary);
  animation: bounce 1.1s infinite ease-in-out;
}
.dot:nth-child(2) { animation-delay: 0.16s; }
.dot:nth-child(3) { animation-delay: 0.32s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1.1); opacity: 1; }
}

.quick-chips {
  padding: 8px 12px;
  display: flex;
  gap: 6px;
  overflow-x: auto;
  border-top: 1px solid var(--border-light);
  background: var(--bg-card);
}

.quick-chip {
  flex-shrink: 0;
  padding: 6px 10px;
  border-radius: 99px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  border: 1px solid var(--primary);
  font-size: 11.5px;
  font-weight: 600;
}
.quick-chip:hover:not(:disabled) {
  filter: brightness(1.08);
}

.chat-input-bar {
  padding: 10px 12px 12px;
  border-top: 1px solid var(--border-light);
  display: flex;
  gap: 8px;
  background: var(--bg-card);
}

.chat-input-bar input {
  flex: 1;
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid var(--border-strong);
  font-size: 13px;
  background: var(--bg-subtle);
  color: var(--text-main);
}
.chat-input-bar input:focus {
  border-color: var(--primary);
  background: var(--bg-card);
}

.send-btn {
  padding: 0 18px;
}
</style>
