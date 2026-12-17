<template>
  <div class="login-page">
    <!-- 左侧品牌区 -->
    <div class="login-brand">
      <RouterLink to="/site" class="brand-top">
        <img class="brand-logo" src="/logo.svg" alt="青禾支付云标志" />
        <span>青禾支付云</span>
      </RouterLink>
      <div class="brand-body">
        <span class="brand-seal seal">禾</span>
        <h1>让每一笔交易，<br />都清清楚楚</h1>
        <p>聚合全渠道收款、可视化编排分账链路、自动化清结算与对账，让每一笔资金流转，都有迹可循、可审可信。</p>
      </div>
      <div class="brand-foot">青禾支付云 · 宣纸账本美学支付与收银云平台</div>
    </div>

    <!-- 右侧登录区 -->
    <div class="login-panel">
      <div class="login-card paper-card">
        <div class="role-tag">{{ isAdmin ? '企业后台' : '门店终端' }}</div>
        <h2>{{ isAdmin ? '管理员登录' : '收银员登录' }}</h2>
        <p class="login-sub">
          {{ isAdmin ? '请输入管理员账号与密码，登录后按角色权限展示模块' : '请输入手机号与密码，登录后进入门店收银终端' }}
        </p>

        <form class="login-form" @submit.prevent="onSubmit">
            <label class="field">
              <span class="field-label">手机号（账号）</span>
              <input v-model="username" type="text" autocomplete="username" placeholder="请输入手机号" />
            </label>
            <label class="field">
              <span class="field-label">密码</span>
              <input v-model="password" type="password" autocomplete="current-password" placeholder="请输入密码" />
            </label>
            <p v-if="error" class="error-msg">{{ error }}</p>
            <button type="submit" class="login-btn" :disabled="loading">
              {{ loading ? '登录中…' : '登 录' }}
            </button>
          </form>

          <div class="demo-tip">
            <div class="tip-title">演示账号 · 每个角色一个真实数据库用户（统一密码 123456）</div>
            <div v-for="a in accounts.filter(a => a.role === (isAdmin ? 'admin' : 'store'))" :key="a.username" class="tip-row">
              <span>{{ a.title }}</span>
              <button type="button" @click="fillAccount(a)">{{ a.username }} / {{ a.password }}</button>
            </div>
            <p class="tip-foot">全部来自 qinghe_pay_cloud.sys_user · BCrypt 校验 · 登录后菜单按该角色权限点过滤，可切换账号观察差异。</p>
          </div>

        <RouterLink to="/site" class="back-home">← 返回官网首页</RouterLink>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { login, type LoginRole } from '@/api/auth'

const route = useRoute()
const router = useRouter()

const role = computed<LoginRole>(() => (route.query.role === 'store' ? 'store' : 'admin'))
const isAdmin = computed(() => role.value === 'admin')
const redirect = computed(() => {
  const r = route.query.redirect
  return typeof r === 'string' && r.startsWith('/') ? r : isAdmin.value ? '/admin' : '/store'
})

const username = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)

interface DemoAccount { title: string; username: string; password: string; role: LoginRole }
const PWD = '123456'
/** 12 个角色各一个真实数据库用户（qinghe_pay_cloud.sys_user），密码统一 123456 */
const accounts: DemoAccount[] = [
  { title: '超级管理员 · 全部权限', username: 'admin', password: PWD, role: 'admin' },
  { title: '财务总监 · 清结算/审批', username: 'finance_director', password: PWD, role: 'admin' },
  { title: '首席财务官 · 转账终审', username: 'cfo', password: PWD, role: 'admin' },
  { title: '财务专员 · 转账/退款', username: 'finance_specialist', password: PWD, role: 'admin' },
  { title: '部门主管 · 复核(区域)', username: 'dept_supervisor', password: PWD, role: 'admin' },
  { title: '审批人 · 本级审批', username: 'approver', password: PWD, role: 'admin' },
  { title: '运营经理 · 交易/商品', username: 'operations', password: PWD, role: 'admin' },
  { title: '风控专员 · 规则/预警', username: 'risk', password: PWD, role: 'admin' },
  { title: '平台商户管理员 · 分账', username: 'merchant_admin', password: PWD, role: 'admin' },
  { title: '查看者 · 只读', username: 'viewer', password: PWD, role: 'admin' },
  { title: '门店店长 · 本店全部', username: '13900001001', password: PWD, role: 'store' },
  { title: '门店店员 · 收银/会员', username: '13900001002', password: PWD, role: 'store' },
]

function fillAccount(account: DemoAccount) {
  username.value = account.username
  password.value = account.password
  error.value = ''
  // 若账号与当前端不匹配，自动切到对应端
  if (account.role !== role.value) {
    router.replace({ path: '/login', query: { role: account.role, redirect: account.role === 'admin' ? '/admin' : '/store' } })
  }
}

async function onSubmit() {
  if (loading.value) return
  error.value = ''
  loading.value = true
  try {
    const result = await login(username.value, password.value, role.value)
    if (!result.ok) {
      error.value = result.message
      return
    }
    await router.replace(redirect.value)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
  background: var(--paper);
}
.login-brand {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 36px 56px;
  background: linear-gradient(160deg, var(--paper-deep), var(--paper-card));
  border-right: 1px solid var(--line);
}
.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
  font-family: var(--font-serif);
  font-size: 18px;
  color: var(--ink);
}
.brand-logo {
  width: 40px;
  height: 40px;
}
.brand-body {
  margin: auto 0;
  max-width: 480px;
}
.brand-seal {
  width: 46px;
  height: 46px;
  font-size: 16px;
  margin-bottom: 24px;
}
.brand-body h1 {
  font-family: var(--font-serif);
  font-size: 42px;
  line-height: 1.4;
  font-weight: 500;
  margin: 0 0 20px;
}
.brand-body p {
  font-size: 14px;
  line-height: 2;
  color: var(--ink-soft);
  margin: 0;
}
.brand-foot {
  font-size: 11px;
  color: var(--ink-faint);
}
.login-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 40px;
}
.login-card {
  width: 100%;
  max-width: 400px;
  padding: 40px 36px;
}
.role-tag {
  display: inline-block;
  font-size: 11px;
  color: var(--cinnabar);
  border: 1px solid var(--cinnabar);
  border-radius: 2px;
  padding: 2px 10px;
  margin-bottom: 16px;
}
.login-card h2 {
  font-family: var(--font-serif);
  font-size: 27px;
  font-weight: 500;
  margin: 0 0 10px;
}
.login-sub {
  font-size: 12px;
  color: var(--ink-soft);
  line-height: 1.7;
  margin: 0 0 28px;
}
.login-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.field-label {
  font-size: 12px;
  color: var(--ink-soft);
}
.field input {
  height: 42px;
  padding: 0 14px;
  font-size: 14px;
  font-family: inherit;
  color: var(--ink);
  background: var(--paper-card);
  border: 1px solid var(--line-strong);
  border-radius: 3px;
  outline: none;
}
.field input:focus {
  border-color: var(--cinnabar);
}
.field input::placeholder {
  color: var(--ink-faint);
}
.error-msg {
  margin: -6px 0 0;
  font-size: 12px;
  color: var(--cinnabar);
}
.login-btn {
  height: 44px;
  margin-top: 4px;
  font-size: 15px;
  letter-spacing: 4px;
  font-family: var(--font-serif);
  color: #fff;
  background: #115e59;
  border: 1px solid #115e59;
  border-radius: 3px;
  cursor: pointer;
}
.login-btn:hover {
  background: #0d4f4a;
}
.login-btn:disabled {
  opacity: 0.65;
  cursor: wait;
}
.link-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  letter-spacing: 1px;
  font-size: 14px;
  text-decoration: none;
}
.demo-tip {
  margin-top: 26px;
  padding-top: 18px;
  border-top: 1px dashed var(--line-strong);
}
.tip-title {
  font-size: 12px;
  color: var(--ink-soft);
  margin-bottom: 12px;
}
.tip-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
}
.tip-row span {
  font-size: 12px;
  color: var(--ink);
}
.tip-row button {
  font-size: 11px;
  font-family: inherit;
  color: var(--cinnabar);
  background: transparent;
  border: 1px solid var(--line-strong);
  border-radius: 2px;
  padding: 4px 8px;
  cursor: pointer;
}
.tip-row button:hover {
  border-color: var(--cinnabar);
}
.tip-foot {
  font-size: 11px;
  line-height: 1.6;
  color: var(--ink-faint);
  margin: 12px 0 0;
}
.back-home {
  display: inline-block;
  margin-top: 22px;
  font-size: 12px;
  color: var(--ink-soft);
}
.back-home:hover {
  color: var(--cinnabar);
}
@media (max-width: 900px) {
  .login-page { flex-direction: column; }
  .login-brand { display: none; }
  .login-panel { padding: 32px 20px; }
}
</style>
