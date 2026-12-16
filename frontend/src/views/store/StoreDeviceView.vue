<template>
  <div>
    <div class="sv-head">
      <div>
        <h2 class="sv-title">终端设备</h2>
        <p class="sv-sub">查看本店 POS、收款码与平板的在线状态与最近活动</p>
      </div>
      <div class="sv-actions">
        <span class="sv-tag ok">{{ onlineCount }} 台在线</span>
        <span class="sv-tag danger">{{ offlineCount }} 台离线</span>
      </div>
    </div>

    <div class="sv-notice">
      <span class="nt-tag">只读</span>
      设备状态供店长与店员共同查看；设备登记与配置由超级管理员在「组织与系统」中维护。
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
        <div class="sv-kpi-value">{{ Math.round(onlineCount / terminal.devices.length * 100) }}%</div>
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
          <dt>最近活动</dt><dd class="num">{{ d.lastActive.slice(5) }}</dd>
        </dl>
      </div>
    </div>
    <div v-if="!filtered.length" class="paper-card sv-panel sv-empty">没有符合条件的设备</div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useStoreTerminal } from '@/stores/storeTerminal'
import type { DeviceType } from '@/types/store'

const terminal = useStoreTerminal()
const deviceTypes: DeviceType[] = ['POS', '收款码', '平板']
const type = ref<DeviceType | ''>('')
const status = ref('')

const onlineCount = computed(() => terminal.devices.filter((d) => d.online).length)
const offlineCount = computed(() => terminal.devices.length - onlineCount.value)
const filtered = computed(() => terminal.devices.filter((d) =>
  (!type.value || d.type === type.value) &&
  (!status.value || (status.value === 'online' ? d.online : !d.online)),
))
const iconOf = (t: DeviceType) => ({ POS: '▣', 收款码: '▦', 平板: '▤' })[t]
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
@media (max-width: 1100px) {
  .device-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
