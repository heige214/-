<template>
  <div class="dashboard">
    <div class="page-head">
      <div>
        <h2>工作台</h2>
        <p>经营概览 · 演示数据</p>
      </div>
      <span class="date">2026-12-14</span>
    </div>

    <div class="kpi-grid">
      <div v-for="kpi in kpis" :key="kpi.label" class="kpi paper-card">
        <span class="kpi-label">{{ kpi.label }}</span>
        <strong class="kpi-value">{{ kpi.value }}</strong>
        <span class="kpi-trend" :class="kpi.up ? 'up' : 'down'">
          {{ kpi.up ? '↑' : '↓' }} {{ kpi.delta }}
        </span>
      </div>
    </div>

    <div class="two-col">
      <div class="panel paper-card">
        <div class="panel-head">
          <span>实时交易流水</span>
          <span class="live-tag"><i />LIVE</span>
        </div>
        <table class="tx-table">
          <thead>
            <tr>
              <th>订单号</th>
              <th>门店</th>
              <th>金额</th>
              <th>状态</th>
              <th>时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="tx in data?.transactions ?? []" :key="tx.id" class="tx-row">
              <td class="mono">{{ tx.orderNo }}</td>
              <td>{{ tx.store }}</td>
              <td class="amount">¥{{ (tx.amount / 100).toFixed(2) }}</td>
              <td>
                <span class="status" :class="tx.status">
                  {{ statusText(tx.status) }}
                </span>
              </td>
              <td class="mono faint">{{ tx.createdAt }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="panel paper-card">
        <div class="panel-head">门店排行</div>
        <div class="ranking">
          <div v-for="(r, i) in data?.ranking ?? []" :key="r.name" class="rank-row">
            <span class="rank-no" :class="{ top: i === 0 }">{{ i + 1 }}</span>
            <span class="rank-name">{{ r.name }}</span>
            <span class="rank-amount">¥{{ (r.amount / 100).toFixed(2) }}</span>
          </div>
        </div>
        <div class="panel-note">演示数据 · 金额单位为分</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getDashboardMock } from '@/mock'
import { useDemoStore } from '@/stores/demo'
import type { DashboardData, PayStatus } from '@/types'

const demo = useDemoStore()
const data = ref<DashboardData | null>(null)

onMounted(() => {
  data.value = getDashboardMock(demo.scenario).data
})

function fenToYuan(fen: number) {
  return `¥${(fen / 100).toLocaleString('zh-CN', { minimumFractionDigits: 2 })}`
}

const kpis = computed(() => [
  { label: '今日交易额', value: fenToYuan(data.value?.todayAmount ?? 0), delta: '12.4%', up: true },
  { label: '交易笔数', value: (data.value?.orders ?? 0).toLocaleString('zh-CN'), delta: '8.1%', up: true },
  { label: '待结算金额', value: fenToYuan(data.value?.pendingSettlement ?? 0), delta: '3.2%', up: false },
  { label: '活跃门店', value: String(data.value?.stores ?? 0), delta: '2', up: true },
])

function statusText(s: PayStatus) {
  return { paid: '已支付', pending: '待支付', refunded: '已退款' }[s]
}
</script>

<style scoped>
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 20px;
}
h2 {
  font-family: var(--font-serif);
  font-size: 22px;
  margin: 0 0 4px;
  font-weight: 500;
}
.page-head p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-soft);
}
.date {
  font-size: 12px;
  color: var(--ink-faint);
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 18px;
}
.kpi {
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.kpi-label {
  font-size: 12px;
  color: var(--ink-soft);
}
.kpi-value {
  font-size: clamp(18px, 2vw, 28px);
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.kpi-trend {
  font-size: 11px;
}
.kpi-trend.up { color: var(--cinnabar); }
.kpi-trend.down { color: var(--success); }
.two-col {
  display: grid;
  grid-template-columns: 3fr 2fr;
  gap: 16px;
}
.panel {
  padding: 18px 20px;
}
.panel-head {
  font-family: var(--font-serif);
  font-size: 15px;
  margin-bottom: 14px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.live-tag {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-family: var(--font-sans);
  font-size: 11px;
  color: var(--cinnabar);
}
.live-tag i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--cinnabar);
  animation: pulse 1.6s ease-in-out infinite;
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.tx-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}
.tx-table th {
  text-align: left;
  font-weight: 400;
  color: var(--ink-faint);
  padding: 8px 6px;
  border-bottom: 1px solid var(--line);
}
.tx-table td {
  padding: 10px 6px;
  border-bottom: 1px dashed var(--line);
}
.tx-table td.amount {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.mono {
  font-family: var(--font-serif);
}
.faint {
  color: var(--ink-faint);
}
.status {
  padding: 2px 8px;
  border-radius: 3px;
  font-size: 11px;
}
.status.paid { color: var(--success); background: rgba(74, 124, 89, 0.1); }
.status.refunded { color: var(--cinnabar); background: rgba(178, 58, 46, 0.1); }
.status.pending { color: var(--warning); background: rgba(192, 138, 46, 0.1); }
.ranking {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.rank-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}
.rank-no {
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--paper-deep);
  font-size: 11px;
  color: var(--ink-soft);
}
.rank-no.top {
  background: var(--cinnabar);
  color: #fff;
}
.rank-name { flex: 1; }
.rank-amount {
  font-variant-numeric: tabular-nums;
  font-weight: 500;
}
.panel-note {
  margin-top: 16px;
  font-size: 11px;
  color: var(--ink-faint);
}
@media (max-width: 1100px) {
  .two-col { grid-template-columns: 1fr; }
}
@media (max-width: 900px) {
  .kpi-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
