<template>
  <div class="report-view">
    <div class="page-head">
      <div>
        <h2>报表分析</h2>
        <p>基于真实订单数据的只读汇总 · 金额单位分（展示已转元）</p>
      </div>
    </div>

    <!-- 九大类标签 -->
    <div class="report-tabs">
      <button
        v-for="tab in reportTabs"
        :key="tab.key"
        class="report-tab"
        :class="{ active: activeTab === tab.key }"
        @click="activeTab = tab.key"
      >{{ tab.label }}</button>
    </div>

    <template v-if="activeTab === 'transaction'">
      <!-- 时间筛选 -->
      <div class="filter-bar paper-card">
        <el-radio-group v-model="preset" size="small" @change="applyPreset">
          <el-radio-button value="today">今日</el-radio-button>
          <el-radio-button value="yesterday">昨日</el-radio-button>
          <el-radio-button value="week">近7日</el-radio-button>
          <el-radio-button value="month">本月</el-radio-button>
          <el-radio-button value="custom">自定义</el-radio-button>
        </el-radio-group>
        <el-date-picker
          v-if="preset === 'custom'"
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 260px"
        />
        <span v-else class="range-hint">{{ range.startDate }} ~ {{ range.endDate }}</span>
        <el-button type="primary" :loading="loading" @click="load">查询</el-button>
        <el-button v-if="canExport" :loading="exporting" @click="doExport">导出 CSV</el-button>
      </div>

      <!-- 错误态 -->
      <div v-if="error" class="paper-card err-state">加载失败：{{ error }} <el-button link type="primary" @click="load">重试</el-button></div>

      <!-- 四个核心指标卡 -->
      <div v-if="!error" class="kpi-row">
        <div class="stat paper-card">
          <span class="stat-label">GMV（成功实收）</span>
          <span class="stat-value">¥{{ yuan(summary.paidAmount) }}</span>
        </div>
        <div class="stat paper-card">
          <span class="stat-label">客单价</span>
          <span class="stat-value">¥{{ yuan(avgTicket) }}</span>
        </div>
        <div class="stat paper-card">
          <span class="stat-label">退款率</span>
          <span class="stat-value">{{ refundRate }}%</span>
        </div>
        <div class="stat paper-card">
          <span class="stat-label">净额</span>
          <span class="stat-value">¥{{ yuan(summary.netAmount) }}</span>
        </div>
      </div>

      <!-- loading / 空态 -->
      <div v-if="loading && !data" class="paper-card loading-state">加载中…</div>
      <template v-else-if="data">
        <div v-if="data.daily.every(d => d.orderCount === 0 && d.refundCount === 0)" class="paper-card empty-state">
          当前筛选条件下暂无数据
        </div>
        <template v-else>
          <!-- 按天明细 -->
          <div class="paper-card section">
            <h3>按天明细</h3>
            <el-table :data="data.daily" stripe border size="small">
              <el-table-column prop="date" label="日期" width="130" />
              <el-table-column prop="orderCount" label="成功订单数" width="120" />
              <el-table-column label="实收金额" width="130" align="right">
                <template #default="{ row }">¥{{ yuan(row.paidAmount) }}</template>
              </el-table-column>
              <el-table-column prop="refundCount" label="退款笔数" width="110" />
              <el-table-column label="退款金额" width="130" align="right">
                <template #default="{ row }">¥{{ yuan(row.refundAmount) }}</template>
              </el-table-column>
              <el-table-column label="净额" align="right">
                <template #default="{ row }">¥{{ yuan(row.netAmount) }}</template>
              </el-table-column>
            </el-table>
          </div>

          <!-- 支付方式统计 -->
          <div class="paper-card section">
            <h3>支付方式统计（成功订单）</h3>
            <div v-if="data.methods.length === 0" class="empty-tip">暂无支付方式的成功订单</div>
            <div v-else class="method-list">
              <div v-for="m in data.methods" :key="m.method" class="method-item">
                <span class="method-name">{{ methodName(m.method) }}</span>
                <div class="bar-wrap">
                  <div class="bar" :style="{ width: methodPercent(m) + '%' }" />
                </div>
                <span class="method-amount">¥{{ yuan(m.amount) }}</span>
                <span class="method-count">{{ m.orderCount }} 笔 · {{ methodPercent(m) }}%</span>
              </div>
            </div>
          </div>
        </template>
      </template>
    </template>

    <!-- 其余八类：规划中 -->
    <div v-else class="paper-card planning-state">
      <div class="planning-icon seal">规</div>
      <h3>{{ activeLabel }} · 规划中</h3>
      <p>该报表的指标口径与数据源（分账 / 结算 / 转账 / 风控等）待对应模块落地后接入。</p>
      <small>当前版本已实现「交易分析」的真实数据（订单 SUCCESS/REFUNDED 聚合），其余分类将在后续工作包补齐。</small>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { can } from '@/api/auth'
import {
  getReportOverview, exportReportCsv, yuan, ymd,
  type ReportOverview, type ReportSummary, type ReportMethod,
} from '@/api/adminReport'

const reportTabs = [
  { key: 'transaction', label: '交易分析' },
  { key: 'channel', label: '渠道分析' },
  { key: 'store', label: '门店分析' },
  { key: 'merchant', label: '商户分析' },
  { key: 'split', label: '分账分析' },
  { key: 'refund', label: '退款分析' },
  { key: 'settlement', label: '结算分析' },
  { key: 'payment', label: '付款分析' },
  { key: 'risk', label: '风险分析' },
] as const
const activeTab = ref<string>('transaction')
const activeLabel = computed(() => reportTabs.find(t => t.key === activeTab.value)?.label ?? '')

const canExport = computed(() => can('report:export'))
const loading = ref(false)
const exporting = ref(false)
const data = ref<ReportOverview | null>(null)
const error = ref('')

const preset = ref<'today' | 'yesterday' | 'week' | 'month' | 'custom'>('week')
const dateRange = ref<[string, string] | null>(null)
const range = ref<{ startDate: string; endDate: string }>({ startDate: '', endDate: '' })

function applyPreset() {
  const today = new Date()
  let start: Date, end: Date = today
  switch (preset.value) {
    case 'today': start = today; break
    case 'yesterday': start = new Date(today); start.setDate(start.getDate() - 1); end = start; break
    case 'week': start = new Date(today); start.setDate(start.getDate() - 6); break
    case 'month': start = new Date(today.getFullYear(), today.getMonth(), 1); break
    default: return
  }
  range.value = { startDate: ymd(start), endDate: ymd(end) }
}

const summary = computed<ReportSummary>(() =>
  data.value?.summary ?? { successOrderCount: 0, paidAmount: 0, refundOrderCount: 0, refundAmount: 0, netAmount: 0 })
const avgTicket = computed(() => summary.value.successOrderCount > 0
  ? Math.round(summary.value.paidAmount / summary.value.successOrderCount) : 0)
const refundRate = computed(() => {
  const total = summary.value.successOrderCount + summary.value.refundOrderCount
  return total > 0 ? (summary.value.refundOrderCount / total * 100).toFixed(1) : '0.0'
})

const methodNames: Record<string, string> = { SCAN: '扫码支付', CARD: '银行卡', BALANCE: '会员储值' }
function methodName(m: string) { return methodNames[m] || m }
function methodPercent(m: ReportMethod) {
  const total = data.value?.methods.reduce((s, x) => s + x.amount, 0) || 0
  return total > 0 ? Math.round(m.amount / total * 100) : 0
}

async function load() {
  if (preset.value === 'custom') {
    if (!dateRange.value || dateRange.value.length !== 2) {
      ElMessage.warning('请选择自定义日期区间')
      return
    }
    range.value = { startDate: dateRange.value[0], endDate: dateRange.value[1] }
  } else {
    applyPreset()
  }
  loading.value = true
  error.value = ''
  try {
    data.value = await getReportOverview(range.value.startDate, range.value.endDate)
  } catch (e: any) {
    error.value = e?.message || '请求失败'
    data.value = null
  } finally {
    loading.value = false
  }
}

async function doExport() {
  exporting.value = true
  try {
    const csv = await exportReportCsv(range.value.startDate, range.value.endDate)
    const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `报表分析_按天明细_${range.value.startDate}_${range.value.endDate}.csv`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e: any) {
    ElMessage.error(e?.message || '导出失败')
  } finally {
    exporting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.report-view { padding: 4px 0; }
.page-head { margin-bottom: 14px; }
.page-head h2 { font-family: var(--font-serif); font-size: 22px; margin: 0 0 4px; font-weight: 500; }
.page-head p { margin: 0; color: var(--el-text-color-secondary); font-size: 13px; }
.report-tabs { display: flex; gap: 4px; flex-wrap: wrap; margin-bottom: 12px; border-bottom: 1px solid var(--el-border-color-lighter); padding-bottom: 8px; }
.report-tab { border: none; background: transparent; padding: 6px 12px; border-radius: 5px; cursor: pointer; font-size: 13px; color: var(--el-text-color-regular); }
.report-tab.active { background: var(--el-color-primary); color: #fff; }
.filter-bar { display: flex; gap: 10px; align-items: center; padding: 12px; margin-bottom: 12px; flex-wrap: wrap; }
.range-hint { font-size: 13px; color: var(--el-text-color-secondary); }
.kpi-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-bottom: 12px; }
.stat { padding: 14px 16px; display: flex; flex-direction: column; gap: 6px; }
.stat-label { font-size: 12px; color: var(--el-text-color-secondary); }
.stat-value { font-family: var(--font-serif); font-size: 22px; }
.section { padding: 14px; margin-bottom: 12px; }
.section h3 { margin: 0 0 12px; font-family: var(--font-serif); font-size: 15px; font-weight: 500; }
.method-list { display: flex; flex-direction: column; gap: 10px; }
.method-item { display: flex; align-items: center; gap: 12px; font-size: 13px; }
.method-name { width: 80px; }
.bar-wrap { flex: 1; height: 10px; background: var(--el-fill-color-light); border-radius: 5px; overflow: hidden; }
.bar { height: 100%; background: var(--el-color-primary); }
.method-amount { width: 100px; text-align: right; }
.method-count { width: 110px; text-align: right; color: var(--el-text-color-secondary); font-size: 12px; }
.empty-tip, .empty-state, .loading-state, .err-state { color: var(--el-text-color-secondary); font-size: 13px; padding: 24px; text-align: center; }
.planning-state { padding: 40px 24px; text-align: center; }
.planning-state h3 { font-family: var(--font-serif); font-weight: 500; margin: 12px 0 8px; }
.planning-state p { font-size: 13px; color: var(--el-text-color-regular); }
.planning-state small { font-size: 12px; color: var(--el-text-color-secondary); }
.planning-icon { width: 48px; height: 48px; line-height: 48px; margin: 0 auto; border-radius: 50%; font-family: var(--font-serif); font-size: 24px; }
</style>
