<template>
  <div>
    <div class="sv-head">
      <div>
        <h2 class="sv-title">终端设备</h2>
        <p class="sv-sub">查看本店 POS、扫码盒、打印机与收款立牌的在线状态与最近活动{{ terminal.isManager ? '，登记与维护本店设备' : '' }}</p>
      </div>
      <div class="sv-actions">
        <button v-if="terminal.isManager" class="sv-btn primary" @click="openAdd">＋ 登记设备</button>
        <span class="sv-tag ok">{{ onlineCount }} 台在线</span>
        <span class="sv-tag danger">{{ offlineCount }} 台离线</span>
      </div>
    </div>

    <div v-if="!terminal.isManager" class="sv-notice">
      <span class="nt-tag">只读</span>
      设备由店长登记与维护，你只能查看本店设备状态。
    </div>
    <div v-else class="sv-notice">
      <span class="nt-tag">店长</span>
      可登记本店 POS / 收款码 / 平板 / 打印机并维护在线状态；设备编号须全店唯一。
    </div>

    <div class="sv-kpis">
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">设备总数</div>
        <div class="sv-kpi-value">{{ terminal.devices.length }}</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">在线</div>
        <div class="sv-kpi-value ok">{{ onlineCount }}</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">离线</div>
        <div class="sv-kpi-value em">{{ offlineCount }}</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">在线率</div>
        <div class="sv-kpi-value">{{ terminal.devices.length ? Math.round(onlineCount / terminal.devices.length * 100) : 0 }}%</div>
      </div>
    </div>

    <div class="sv-filters">
      <label class="sv-field">
        <span>设备类型</span>
        <select v-model="type" class="sv-select">
          <option value="">全部</option>
          <option v-for="t in deviceTypes" :key="t" :value="t">{{ t }}</option>
        </select>
      </label>
      <label class="sv-field">
        <span>在线状态</span>
        <select v-model="status" class="sv-select">
          <option value="">全部</option>
          <option value="online">在线</option>
          <option value="offline">离线</option>
        </select>
      </label>
      <button class="sv-btn ghost" @click="type = ''; status = ''">重置</button>
    </div>

    <div class="device-grid">
      <div v-for="d in filtered" :key="d.id" class="paper-card device-card">
        <div class="device-top">
          <span class="device-icon">{{ iconOf(d.type) }}</span>
          <span class="sv-tag" :class="d.online ? 'ok' : 'danger'">{{ d.online ? '在线' : '离线' }}</span>
        </div>
        <h3>{{ d.name }}</h3>
        <div class="device-code">{{ d.code }}</div>
        <dl class="sv-detail" style="grid-template-columns: 72px 1fr; margin: 12px 0 0">
          <dt>类型</dt><dd>{{ d.type }}</dd>
          <dt>最近活动</dt><dd class="num">{{ d.lastActive ? d.lastActive.slice(5) : '—' }}</dd>
        </dl>
        <div v-if="terminal.isManager" class="device-actions">
          <button class="sv-btn sm" @click="onToggle(d)">{{ d.online ? '设为离线' : '设为在线' }}</button>
        </div>
      </div>
    </div>
    <div v-if="!filtered.length" class="paper-card sv-panel sv-empty">没有符合条件的设备</div>

    <StoreModal v-model="addVisible" title="登记本店设备">
      <div class="sv-form-row">
        <label>设备名称</label>
        <input v-model="addForm.name" class="sv-input" placeholder="如 收银台 POS 2 号机" />
      </div>
      <div class="sv-form-row">
        <label>设备类型</label>
        <select v-model="addForm.type" class="sv-select">
          <option v-for="t in deviceTypes" :key="t" :value="t">{{ t }}</option>
        </select>
      </div>
      <div class="sv-form-row">
        <label>设备编号</label>
        <input v-model="addForm.code" class="sv-input" placeholder="如 POS-GM-005" />
      </div>
      <p v-if="formError" class="sv-error">{{ formError }}</p>
      <p class="sv-hint">登记后设备默认在线，可在设备卡片上切换在线 / 离线；编号全店唯一。</p>
      <template #footer>
        <button class="sv-btn" @click="addVisible = false">取消</button>
        <button class="sv-btn primary" @click="onAdd">确认登记</button>
      </template>
    </StoreModal>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import StoreModal from '@/components/store/StoreModal.vue'
import { toast } from '@/composables/useToast'
import { useStoreTerminal } from '@/stores/storeTerminal'
import type { DeviceType } from '@/types/store'

const terminal = useStoreTerminal()
const deviceTypes: DeviceType[] = ['POS', '收款码', '平板', '打印机']
const type = ref<DeviceType | ''>('')
const status = ref('')

const onlineCount = computed(() => terminal.devices.filter((d) => d.online).length)
const offlineCount = computed(() => terminal.devices.length - onlineCount.value)
const filtered = computed(() => terminal.devices.filter((d) =>
  (!type.value || d.type === type.value) &&
  (!status.value || (status.value === 'online' ? d.online : !d.online)),
))
const iconOf = (t: DeviceType) => ({ POS: '▣', 收款码: '▦', 平板: '▤', 打印机: '▥' })[t]

const addVisible = ref(false)
const formError = ref('')
const addForm = ref<{ name: string; type: DeviceType; code: string }>({ name: '', type: 'POS', code: '' })

function openAdd() {
  if (!terminal.isManager) { toast('仅店长可登记本店设备', true); return }
  addForm.value = { name: '', type: 'POS', code: '' }
  formError.value = ''
  addVisible.value = true
}

async function onAdd() {
  const r = await terminal.addDevice(addForm.value)
  if (!r.ok) { formError.value = r.message; return }
  addVisible.value = false
  toast(r.message)
}

async function onToggle(d: { id: string }) {
  const r = await terminal.toggleDeviceOnline(d.id)
  toast(r.message, !r.ok)
}
</script>

<style scoped>
.device-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}
.device-card { padding: 16px 18px; }
.device-top {
  display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px;
}
.device-icon {
  width: 36px; height: 36px; display: flex; align-items: center; justify-content: center;
  font-size: 18px; color: #115e59; border: 1px solid var(--line-strong); border-radius: 3px;
  background: rgba(17, 94, 89, 0.05);
}
.device-card h3 {
  font-family: var(--font-serif); font-size: 15px; font-weight: 500; margin: 0 0 4px;
}
.device-code { font-size: 11px; color: var(--ink-faint); letter-spacing: 0.5px; }
.device-actions {
  display: flex; justify-content: flex-end; margin-top: 12px; padding-top: 10px;
  border-top: 1px dashed var(--line);
}
@media (max-width: 1100px) {
  .device-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
