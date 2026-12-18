<template>
  <div class="dashboard">
    <div class="page-head">
      <div>
        <h2>工作台</h2>
        <p>青禾支付云 · 企业管理后台概览</p>
      </div>
      <span class="date">{{ data?.today ?? '—' }}</span>
    </div>

    <div v-if="loading" class="state-card paper-card">
      <span class="spinner" />
      <span>正在加载工作台数据…</span>
    </div>

    <div v-else-if="error" class="state-card paper-card error">
      <strong>工作台加载失败</strong>
      <p>{{ error }}</p>
      <button type="button" class="retry-btn" @click="load">重试</button>
    </div>

    <template v-else-if="data">
      <!-- 欢迎语 + 当前角色 -->
      <section class="welcome paper-card">
        <span class="welcome-avatar seal">{{ avatarChar }}</span>
        <div class="welcome-text">
          <strong>{{ greeting }}，{{ user?.name ?? '管理员' }}</strong>
          <p>
            账号 {{ user?.username ?? '—' }}
            <template v-if="user?.phone"> · {{ user.phone }}</template>
            <template v-if="user?.storeName"> · {{ user.storeName }}</template>
            <template v-else-if="user?.tenantId"> · 租户 {{ user.tenantId }}</template>
          </p>
        </div>
        <div class="welcome-right">
          <div class="role-chips">
            <span v-for="label in roleLabels" :key="label" class="role-chip">{{ label }}</span>
          </div>
          <span class="login-at">上次登录 {{ user?.lastLoginAt || '—' }}</span>
        </div>
      </section>

      <!-- KPI 指标卡 -->
      <section class="kpi-grid">
        <div v-for="k in kpiCards" :key="k.label" class="kpi paper-card">
          <span class="kpi-label">{{ k.label }}</span>
          <strong class="kpi-value" :class="k.tone">{{ k.value }}</strong>
          <span class="kpi-sub">{{ k.sub }}</span>
        </div>
      </section>

      <div class="lower-grid">
        <!-- 待办占位 -->
        <div class="panel paper-card">
          <div class="panel-head">
            <span>待办事项</span>
            <span class="panel-tag">占位</span>
          </div>
          <div class="todo-list">
            <div v-for="t in todoItems" :key="t.label" class="todo-row">
              <span class="todo-label">{{ t.label }}</span>
              <span class="todo-count" :class="{ zero: t.count === 0 }">{{ t.count }}</span>
            </div>
          </div>
          <p class="panel-note">转账审批 / 退款复核 / 风险预警接入后展示真实待办，当前返回 0 占位。</p>
        </div>

        <!-- 按权限显示的快捷入口 -->
        <div class="panel paper-card">
          <div class="panel-head">
            <span>快捷入口</span>
            <span class="panel-tag">{{ shortcuts.length }} 个可用模块</span>
          </div>
          <div v-if="shortcuts.length" class="shortcut-grid">
            <RouterLink v-for="m in shortcuts" :key="m.key" :to="`/admin/${m.key}`" class="shortcut">
              <span class="shortcut-no">{{ String(m.no).padStart(2, '0') }}</span>
              <span class="shortcut-icon">{{ m.icon }}</span>
              <span class="shortcut-label">{{ m.label }}</span>
            </RouterLink>
          </div>
          <p v-else class="panel-note">当前角色暂无其它可进入的后台模块。</p>
        </div>
      </div>

      <p class="foot-note">数据实时取自业务库 · 生成时间 {{ data.generatedAt }}</p>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { adminModules } from '@/router'
import { ApiError } from '@/api/http'
import { sessionRef } from '@/api/session'
import {
  fetchAdminAuthContext,
  fetchAdminDashboard,
  type AdminAuthContext,
  type AdminDashboardOverview,
  type AdminDashboardUser,
} from '@/api/adminDashboard'

const ROLE_LABELS: Record<string, string> = {
  SUPER_ADMIN: '超级管理员',
  FINANCE_DIRECTOR: '财务总监',
  CFO: '首席财务官',
  FINANCE_SPECIALIST: '财务专员',
  DEPT_SUPERVISOR: '部门主管',
  APPROVER: '审批人',
  OPERATIONS_MANAGER: '运营经理',
  RISK_SPECIALIST: '风控专员',
  PLATFORM_MERCHANT_ADMIN: '平台商户管理员',
  VIEWER: '查看者',
}

const loading = ref(true)
const error = ref('')
const data = ref<AdminDashboardOverview | null>(null)
const authCtx = ref<AdminAuthContext | null>(null)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [overview, ctx] = await Promise.all([fetchAdminDashboard(), fetchAdminAuthContext()])
    data.value = overview
    authCtx.value = ctx
  } catch (e) {
    data.value = null
    authCtx.value = null
    error.value = e instanceof ApiError ? e.message : '加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

onMounted(load)

const user = computed<AdminDashboardUser | null>(() => {
  if (data.value?.user) return data.value.user
  const s = sessionRef.value
  if (!s) return null
  return {
    id: s.staffId ?? '',
    username: s.username,
    name: s.name,
    phone: '',
    portal: s.portal,
    roles: s.roles ?? [],
    storeId: s.storeId,
    storeName: s.storeName,
  }
})

const roles = computed(() => authCtx.value?.roles ?? data.value?.user.roles ?? sessionRef.value?.roles ?? [])
const roleLabels = computed(() => roles.value.map((code) => ROLE_LABELS[code] ?? code))

const permissions = computed(
  () => new Set(authCtx.value?.permissions ?? sessionRef.value?.permissions ?? []),
)

/** 快捷入口 = 当前角色拥有权限点的后台模块（排除工作台自身；路由与菜单口径同 router/adminModules） */
const shortcuts = computed(() =>
  adminModules.filter((m) => m.key !== 'dashboard' && permissions.value.has(m.permission)),
)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const avatarChar = computed(() => (user.value?.name || '管').slice(0, 1))

function fenToYuan(fen: number): string {
  return `¥${(fen / 100).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`
}

const kpiCards = computed(() => {
  const k = data.value?.kpi
  if (!k) return []
  return [
    { label: '今日订单数', value: k.todayOrderCount.toLocaleString('zh-CN'), sub: '当日支付成功订单', tone: '' },
    { label: '今日实收金额', value: fenToYuan(k.todayPaidAmount), sub: '当日成功订单实收合计', tone: 'success' },
    { label: '今日退款单数', value: k.todayRefundCount.toLocaleString('zh-CN'), sub: '当日退款记录', tone: '' },
    { label: '今日退款金额', value: fenToYuan(k.todayRefundAmount), sub: '当日退款金额合计', tone: 'danger' },
    { label: '门店数', value: `${k.storeCount.toLocaleString('zh-CN')} 家`, sub: '租户内门店总数', tone: '' },
    { label: '商品数', value: `${k.productCount.toLocaleString('zh-CN')} 款`, sub: '租户内商品总数', tone: '' },
    { label: '会员数', value: `${k.memberCount.toLocaleString('zh-CN')} 位`, sub: '有效会员档案', tone: '' },
    { label: '终端设备数', value: `${k.terminalCount.toLocaleString('zh-CN')} 台`, sub: '租户内终端设备', tone: '' },
  ]
})

const todoItems = computed(() => {
  const t = data.value?.todo
  return [
    { label: '待审批转账', count: t?.pendingTransferApprovals ?? 0 },
    { label: '待复核退款', count: t?.pendingRefundReviews ?? 0 },
    { label: '待处理风控预警', count: t?.activeRiskAlerts ?? 0 },
  ]
})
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
  font-variant-numeric: tabular-nums;
}
.state-card {
  padding: 48px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  font-size: 13px;
  color: var(--ink-soft);
}
.state-card.error strong {
  font-family: var(--font-serif);
  font-size: 16px;
  color: var(--cinnabar);
}
.state-card.error p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-soft);
}
.retry-btn {
  font-family: inherit;
  font-size: 12px;
  color: var(--cinnabar);
  background: transparent;
  border: 1px solid var(--cinnabar);
  border-radius: 2px;
  padding: 5px 16px;
  cursor: pointer;
}
.retry-btn:hover {
  background: rgba(178, 58, 46, 0.06);
}
.spinner {
  width: 20px;
  height: 20px;
  border: 2px solid var(--line);
  border-top-color: var(--cinnabar);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.welcome {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 20px;
  margin-bottom: 16px;
}
.welcome-avatar {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  border-radius: 50%;
  font-size: 16px;
  text-indent: 0;
  letter-spacing: 0;
}
.welcome-text {
  flex: 1;
  min-width: 0;
}
.welcome-text strong {
  display: block;
  font-family: var(--font-serif);
  font-size: 17px;
  font-weight: 600;
  margin-bottom: 4px;
}
.welcome-text p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-soft);
}
.welcome-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  flex-shrink: 0;
}
.role-chips {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}
.role-chip {
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 2px;
  color: var(--cinnabar);
  background: rgba(178, 58, 46, 0.07);
  border: 1px solid rgba(178, 58, 46, 0.25);
}
.login-at {
  font-size: 11px;
  color: var(--ink-faint);
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 16px;
}
.kpi {
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}
.kpi-label {
  font-size: 12px;
  color: var(--ink-soft);
}
.kpi-value {
  font-size: clamp(18px, 1.8vw, 25px);
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.kpi-value.success {
  color: var(--success);
}
.kpi-value.danger {
  color: var(--cinnabar);
}
.kpi-sub {
  font-size: 11px;
  color: var(--ink-faint);
}
.lower-grid {
  display: grid;
  grid-template-columns: 1fr 1.7fr;
  gap: 16px;
}
.panel {
  padding: 18px 20px;
  min-width: 0;
}
.panel-head {
  font-family: var(--font-serif);
  font-size: 15px;
  margin-bottom: 14px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.panel-tag {
  font-family: var(--font-sans);
  font-size: 11px;
  color: var(--ink-soft);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 2px 8px;
}
.todo-list {
  display: flex;
  flex-direction: column;
}
.todo-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 11px 2px;
  border-bottom: 1px dashed var(--line);
  font-size: 13px;
}
.todo-row:last-child {
  border-bottom: none;
}
.todo-label {
  color: var(--ink);
}
.todo-count {
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--cinnabar);
  font-variant-numeric: tabular-nums;
}
.todo-count.zero {
  color: var(--ink-faint);
}
.panel-note {
  margin: 14px 0 0;
  font-size: 11px;
  color: var(--ink-faint);
  line-height: 1.6;
}
.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}
.shortcut {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 11px 12px;
  border: 1px solid var(--line);
  border-radius: 3px;
  background: rgba(255, 255, 255, 0.35);
  font-size: 13px;
  color: var(--ink);
  transition: border-color 0.15s ease, color 0.15s ease;
}
.shortcut:hover {
  border-color: var(--cinnabar);
  color: var(--cinnabar);
}
.shortcut-no {
  font-size: 11px;
  color: var(--ink-faint);
  font-variant-numeric: tabular-nums;
}
.shortcut-icon {
  font-size: 14px;
  line-height: 1;
  color: var(--ink-soft);
}
.shortcut:hover .shortcut-icon {
  color: var(--cinnabar);
}
.shortcut-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.foot-note {
  margin: 14px 0 0;
  font-size: 11px;
  color: var(--ink-faint);
  text-align: right;
}
@media (max-width: 1200px) {
  .shortcut-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 1100px) {
  .lower-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 900px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .welcome {
    flex-wrap: wrap;
  }
  .welcome-right {
    align-items: flex-start;
  }
  .role-chips {
    justify-content: flex-start;
  }
}
</style>
