<template>
  <div class="admin-layout">
    <aside class="admin-sidebar">
      <RouterLink to="/site" class="brand">
        <span class="brand-seal seal">青禾</span>
        <div class="brand-text">
          <strong>青禾支付云</strong>
          <small>企业后台</small>
        </div>
      </RouterLink>
      <nav class="nav-list">
        <RouterLink
          v-for="item in visibleModules"
          :key="item.key"
          :to="item.key === 'dashboard' ? '/admin' : `/admin/${item.key}`"
          class="nav-item"
          :class="{ active: activeKey === item.key }"
        >
          <span class="nav-no">{{ String(item.no).padStart(2, '0') }}</span>
          <span class="nav-icon">{{ item.icon }}</span>
          <span class="nav-label">{{ item.label }}</span>
        </RouterLink>
      </nav>
      <div class="sidebar-foot">演示数据 · 模拟流程</div>
    </aside>

    <section class="admin-main">
      <header class="admin-topbar">
        <span class="topbar-title">{{ currentTitle }}</span>
        <div class="topbar-right">
          <span class="live-tag"><i />LIVE</span>
          <span class="tenant">{{ scenarioNames[demo.scenario] }} · 演示</span>
          <span v-if="session" class="user-chip">{{ session.name }} · {{ roleText }}</span>
          <button class="logout-btn" @click="onLogout">退出</button>
        </div>
      </header>
      <main class="admin-content">
        <RouterView />
      </main>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { adminModules } from '@/router'
import { useDemoStore } from '@/stores/demo'
import { scenarioNames } from '@/mock'
import { can, getSession, logout } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const demo = useDemoStore()
const activeKey = computed(() => (route.meta.menuKey as string) ?? 'dashboard')
const currentTitle = computed(() => (route.meta.title as string) ?? '工作台')
const session = computed(() => getSession())
/** 菜单按权限点过滤（体验层；服务端每次访问重复校验） */
const visibleModules = computed(() => adminModules.filter((m) => can(m.permission)))
const roleText = computed(() => (session.value?.roles || []).join(' / ') || '未加载')

function onLogout() {
  logout()
  router.push('/site')
}
</script>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
}
.admin-sidebar {
  width: 210px;
  flex-shrink: 0;
  background: var(--paper-deep);
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 16px;
  border-bottom: 1px solid var(--line);
}
.brand-seal {
  width: 38px;
  height: 38px;
  font-size: 13px;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}
.brand-text strong {
  font-family: var(--font-serif);
  font-size: 15px;
}
.brand-text small {
  color: var(--ink-soft);
  font-size: 11px;
}
.nav-list {
  padding: 12px 8px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 12px;
  font-size: 13px;
  color: var(--ink-soft);
  border: 1px solid transparent;
  border-left: 2px solid transparent;
  border-radius: 4px;
}
.nav-item:hover {
  background: var(--paper-card);
}
.nav-item.active {
  background: var(--paper-card);
  color: var(--cinnabar);
  border-color: var(--line);
  border-left-color: var(--cinnabar);
  font-weight: 500;
}
.nav-no {
  font-size: 11px;
  color: var(--ink-faint);
  font-variant-numeric: tabular-nums;
  min-width: 16px;
}
.nav-item.active .nav-no {
  color: var(--cinnabar);
}
.nav-icon {
  font-size: 15px;
  line-height: 1;
  color: var(--ink-soft);
  min-width: 18px;
  text-align: center;
}
.nav-item.active .nav-icon {
  color: var(--cinnabar);
}
.nav-label {
  flex: 1;
  white-space: nowrap;
}
.sidebar-foot {
  padding: 14px 16px;
  font-size: 11px;
  color: var(--ink-faint);
  border-top: 1px solid var(--line);
}
.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.admin-topbar {
  height: 56px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: var(--paper-card);
  border-bottom: 1px solid var(--line);
}
.topbar-title {
  font-family: var(--font-serif);
  font-size: 16px;
}
.topbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 12px;
  color: var(--ink-soft);
}
.live-tag {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--cinnabar);
  font-weight: 500;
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
.user-chip {
  padding: 3px 10px;
  border: 1px solid var(--line-strong);
  border-radius: 2px;
  color: var(--ink);
}
.logout-btn {
  font-size: 12px;
  font-family: inherit;
  color: var(--cinnabar);
  background: transparent;
  border: 1px solid var(--line-strong);
  border-radius: 2px;
  padding: 4px 10px;
  cursor: pointer;
}
.logout-btn:hover {
  border-color: var(--cinnabar);
}
.admin-content {
  padding: 24px;
  flex: 1;
}
</style>
