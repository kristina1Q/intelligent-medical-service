<template>
  <div v-if="visible" class="modal-backdrop" @click.self="$emit('close')">
    <div class="profile-modal">
      <div class="modal-header">
        <div>
          <h3>个人信息管理</h3>
          <div class="sub">账号：{{ user?.username }}</div>
        </div>
        <button class="close-btn" @click="$emit('close')">✕</button>
      </div>

      <div v-if="reminderText" class="reminder-banner">
        ⚠️ {{ reminderText }}
      </div>

      <div v-if="errorMsg" class="error-banner">{{ errorMsg }}</div>
      <div v-if="successMsg" class="success-banner">✓ {{ successMsg }}</div>

      <form class="profile-form" @submit.prevent="handleSave">
        <div class="field">
          <label>患者姓名 *</label>
          <input v-model.trim="form.realName" type="text" placeholder="请输入真实姓名" required />
        </div>

        <div class="field">
          <label>联系电话 *</label>
          <input v-model.trim="form.phone" type="text" placeholder="请输入手机号或联系电话" required />
        </div>

        <div class="field-row">
          <div class="field">
            <label>性别 *</label>
            <select v-model="form.gender" required>
              <option value="" disabled>请选择性别</option>
              <option value="男">男</option>
              <option value="女">女</option>
            </select>
          </div>
          <div class="field">
            <label>年龄 *</label>
            <input v-model.number="form.age" type="number" min="1" max="120" placeholder="请输入年龄" required />
          </div>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn btn-outline" @click="$emit('close')">取消</button>
          <button type="submit" class="btn btn-primary" :disabled="saving">
            {{ saving ? '保存中...' : '保存个人资料' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  user: { type: Object, default: null },
  reminderText: { type: String, default: '' },
  saving: { type: Boolean, default: false }
})

const emit = defineEmits(['close', 'save'])

const errorMsg = ref('')
const successMsg = ref('')

const form = reactive({
  realName: '',
  phone: '',
  gender: '',
  age: null
})

watch(
  () => [props.visible, props.user],
  () => {
    if (props.visible && props.user) {
      form.realName = props.user.realName || ''
      form.phone = props.user.phone || ''
      form.gender = props.user.gender && props.user.gender !== '未知' ? props.user.gender : ''
      form.age = props.user.age || null
      errorMsg.value = ''
      successMsg.value = ''
    }
  },
  { immediate: true }
)

function handleSave() {
  errorMsg.value = ''
  if (!form.realName || !form.phone || !form.gender || !form.age) {
    errorMsg.value = '请完整填写姓名、联系电话、性别与年龄'
    return
  }
  emit('save', {
    realName: form.realName,
    phone: form.phone,
    gender: form.gender,
    age: Number(form.age)
  })
}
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
  z-index: 1200;
  padding: 20px;
}

.profile-modal {
  width: 100%;
  max-width: 460px;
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
  align-items: flex-start;
  justify-content: space-between;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--border-light);
}

.modal-header h3 {
  font-size: 18px;
  font-weight: 800;
  color: var(--text-main);
}

.sub {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 3px;
}

.close-btn {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #f1f5f9;
  color: var(--text-secondary);
}
.close-btn:hover {
  background: #e2e8f0;
  color: var(--text-main);
}

.reminder-banner {
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #fffbeb;
  border: 1px solid #fcd34d;
  color: #b45309;
  font-size: 12.5px;
  font-weight: 700;
  line-height: 1.5;
}

.error-banner {
  margin-top: 12px;
  padding: 9px 12px;
  border-radius: 10px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #b91c1c;
  font-size: 12.5px;
}

.success-banner {
  margin-top: 12px;
  padding: 9px 12px;
  border-radius: 10px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #047857;
  font-size: 12.5px;
}

.profile-form {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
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
  font-weight: 700;
  color: var(--text-secondary);
}

.field input,
.field select {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid var(--border-strong);
  border-radius: 10px;
  font-size: 13.5px;
  background: #f8fafc;
}

.field input:focus,
.field select:focus {
  border-color: var(--primary);
  background: #ffffff;
  box-shadow: 0 0 0 3px rgba(13, 148, 136, 0.14);
}

.modal-actions {
  margin-top: 8px;
  padding-top: 14px;
  border-top: 1px solid var(--border-light);
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
