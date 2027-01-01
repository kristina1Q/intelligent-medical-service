<template>
  <div v-if="visible && prescription" class="modal-backdrop" @click.self="$emit('close')">
    <div class="pay-modal">
      <div class="pay-header">
        <div>
          <div class="pay-kicker">智配医 · 在线处方药费结算</div>
          <h3>{{ isPaid ? '处方缴费已完成' : '请核对药品功效与金额并完成在线缴费' }}</h3>
        </div>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>

      <div class="rx-meta">
        <span>处方编号：<strong>{{ prescription.rxNo }}</strong></span>
        <span>开方医师：<strong>{{ prescription.departmentName }} · {{ prescription.doctorName }}</strong></span>
        <span>拟诊：<strong>{{ prescription.diagnosis }}</strong></span>
        <span>取药窗口：<strong>{{ prescription.pharmacyWindow }}</strong></span>
      </div>

      <div class="med-list">
        <div v-for="(item, idx) in prescription.items" :key="item.id || idx" class="med-item">
          <div class="med-top">
            <div>
              <span class="med-index">{{ idx + 1 }}</span>
              <span class="med-name">{{ item.drugName }}</span>
              <span class="med-spec">{{ item.specification }}</span>
            </div>
            <div class="med-price">
              <span class="unit">¥{{ Number(item.unitPrice).toFixed(2) }} × {{ item.quantity }}</span>
              <strong class="subtotal">¥{{ Number(item.subtotal).toFixed(2) }}</strong>
            </div>
          </div>
          <div class="med-efficacy">
            <span class="eff-tag">主治功效</span>
            <span>{{ item.efficacy }}</span>
          </div>
          <div class="med-dosage">
            <span>用法用量：{{ item.dosage }}</span>
            <span v-if="item.caution" class="med-caution">注意：{{ item.caution }}</span>
          </div>
        </div>
      </div>

      <div v-if="!isPaid" class="pay-methods">
        <div class="method-label">选择在线支付方式</div>
        <div class="method-grid">
          <button
            v-for="m in methods"
            :key="m.id"
            :class="['method-card', { active: selectedMethod === m.id }]"
            @click="selectedMethod = m.id"
          >
            <span class="method-icon">{{ m.icon }}</span>
            <div>
              <div class="method-title">{{ m.name }}</div>
              <div class="method-desc">{{ m.desc }}</div>
            </div>
          </button>
        </div>
      </div>

      <div v-else class="paid-banner">
        <div class="paid-check">✓</div>
        <div>
          <div class="paid-title">在线缴费成功 · 已生成电子取药凭证</div>
          <div class="paid-sub">请直接前往 <strong>{{ prescription.pharmacyWindow }}</strong> 扫码领药，也可在对话中继续咨询用药注意事项。</div>
        </div>
      </div>

      <div class="pay-footer">
        <div class="total-box">
          <span class="total-label">{{ isPaid ? '实付总金额' : '应付药费总计' }}</span>
          <span class="total-amount">¥{{ Number(prescription.totalAmount).toFixed(2) }}</span>
        </div>
        <div class="footer-btns">
          <button class="btn btn-outline" @click="$emit('close')">
            {{ isPaid ? '关闭窗口' : '稍后支付' }}
          </button>
          <button
            v-if="!isPaid"
            class="btn btn-primary pay-now-btn"
            :disabled="paying"
            @click="$emit('confirm-pay', { prescriptionId: prescription.id, paymentMethod: selectedMethod })"
          >
            {{ paying ? '正在安全结算...' : `确认在线缴费 ¥${Number(prescription.totalAmount).toFixed(2)}` }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  prescription: { type: Object, default: null },
  paying: { type: Boolean, default: false }
})

defineEmits(['close', 'confirm-pay'])

const selectedMethod = ref('WECHAT')
const methods = [
  { id: 'WECHAT', name: '微信支付', desc: '极速免密 · 推荐', icon: '💬' },
  { id: 'ALIPAY', name: '支付宝', desc: '即时到账 · 信用免押', icon: '💠' },
  { id: 'MEDICAL_INSURANCE', name: '医保电子凭证', desc: '统筹/个人账户直结', icon: '🏥' }
]

const isPaid = computed(() => props.prescription?.payStatus === 'PAID')
</script>

<style scoped>
.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.58);
  backdrop-filter: blur(5px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1100;
  padding: 20px;
}

.pay-modal {
  width: 100%;
  max-width: 720px;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
  background: #ffffff;
  border-radius: 22px;
  overflow: hidden;
  box-shadow: 0 24px 64px rgba(15, 23, 42, 0.28);
}

.pay-header {
  padding: 20px 24px;
  background: linear-gradient(135deg, #0f172a, #0f766e);
  color: #ffffff;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.pay-kicker {
  font-size: 11.5px;
  color: #5eead4;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.pay-header h3 {
  font-size: 18px;
  margin-top: 3px;
}

.close-btn {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.14);
  color: #ffffff;
}

.rx-meta {
  padding: 12px 24px;
  background: #f8fafc;
  border-bottom: 1px solid var(--border-light);
  display: flex;
  flex-wrap: wrap;
  gap: 10px 20px;
  font-size: 12.5px;
  color: var(--text-secondary);
}

.med-list {
  padding: 16px 24px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 330px;
}

.med-item {
  border: 1px solid var(--border-light);
  border-radius: 12px;
  padding: 12px 14px;
  background: #ffffff;
}

.med-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.med-index {
  display: inline-flex;
  width: 20px;
  height: 20px;
  border-radius: 6px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 11px;
  font-weight: 800;
  align-items: center;
  justify-content: center;
  margin-right: 8px;
}

.med-name {
  font-size: 14.5px;
  font-weight: 800;
  color: var(--text-main);
}

.med-spec {
  margin-left: 8px;
  font-size: 12px;
  color: var(--text-muted);
}

.med-price {
  display: flex;
  align-items: baseline;
  gap: 8px;
  white-space: nowrap;
}

.med-price .unit {
  font-size: 12px;
  color: var(--text-muted);
}

.med-price .subtotal {
  font-size: 15px;
  color: #dc2626;
}

.med-efficacy {
  margin-top: 8px;
  font-size: 12.5px;
  line-height: 1.5;
  color: #0f172a;
  background: #f0fdfa;
  padding: 7px 10px;
  border-radius: 8px;
  display: flex;
  gap: 8px;
  align-items: flex-start;
}

.eff-tag {
  background: #0d9488;
  color: #ffffff;
  font-size: 11px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 4px;
  white-space: nowrap;
  margin-top: 1px;
}

.med-dosage {
  margin-top: 7px;
  font-size: 12px;
  color: var(--text-secondary);
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
}

.med-caution {
  color: #b45309;
}

.pay-methods {
  padding: 14px 24px 6px;
  border-top: 1px solid var(--border-light);
}

.method-label {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--text-secondary);
  margin-bottom: 10px;
}

.method-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.method-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  border: 1.5px solid var(--border-light);
  background: #ffffff;
  text-align: left;
}

.method-card.active {
  border-color: var(--primary);
  background: #f0fdfa;
  box-shadow: 0 0 0 3px rgba(13, 148, 136, 0.12);
}

.method-icon { font-size: 20px; }
.method-title { font-size: 13px; font-weight: 700; color: var(--text-main); }
.method-desc { font-size: 11px; color: var(--text-muted); margin-top: 2px; }

.paid-banner {
  margin: 14px 24px 6px;
  padding: 14px 16px;
  border-radius: 12px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  display: flex;
  align-items: center;
  gap: 12px;
}

.paid-check {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: #10b981;
  color: #ffffff;
  font-size: 18px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.paid-title { font-size: 14px; font-weight: 800; color: #065f46; }
.paid-sub { font-size: 12.5px; color: #047857; margin-top: 2px; }

.pay-footer {
  padding: 16px 24px;
  border-top: 1px solid var(--border-light);
  background: #f8fafc;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.total-label {
  font-size: 12.5px;
  color: var(--text-muted);
  display: block;
}

.total-amount {
  font-size: 24px;
  font-weight: 900;
  color: #dc2626;
}

.footer-btns {
  display: flex;
  gap: 10px;
}

.pay-now-btn {
  padding: 10px 20px;
  font-size: 14px;
}
</style>
