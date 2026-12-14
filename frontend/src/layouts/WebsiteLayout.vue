<template>
  <div class="site-layout">
    <header class="site-header">
      <RouterLink to="/site" class="site-brand">
        <img class="site-logo" src="/logo.svg" alt="青禾支付云标志" />
        <strong>青禾支付云</strong>
      </RouterLink>
      <nav class="site-nav">
        <a
          v-for="item in navItems"
          :key="item.key"
          href="javascript:void(0)"
          class="nav-item"
          :class="{ active: activeSection === item.key }"
          @click="goSection(item.key)"
        >{{ item.label }}</a>
      </nav>
      <div class="site-actions">
        <RouterLink :to="{ path: '/login', query: { role: 'store', redirect: '/store' } }" class="store-link">门店终端 <span class="arrow">→</span></RouterLink>
        <RouterLink :to="{ path: '/login', query: { role: 'admin', redirect: '/admin' } }" class="site-cta">进入管理后台</RouterLink>
      </div>
    </header>
    <main class="site-main">
      <RouterView />
    </main>
    <footer class="site-footer">青禾支付云 · 宣纸账本美学支付与收银云平台</footer>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const navItems = [
  { key: 'capability', label: '核心能力' },
  { key: 'scene', label: '行业场景' },
  { key: 'flow', label: '业务流程' },
  { key: 'value', label: '产品价值' },
  { key: 'case', label: '客户案例' },
]

const activeSection = computed(() => (route.query.section as string) ?? 'capability')

async function goSection(key: string) {
  if (route.path !== '/site') {
    await router.push({ path: '/site', query: { section: key } })
  } else {
    await router.replace({ query: { section: key } })
  }
  await nextTick()
  document.getElementById(key)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
</script>

<style scoped>
.site-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}
.site-header {
  height: 68px;
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 0 40px;
  background: var(--paper-card);
  border-bottom: 1px solid var(--line);
  position: sticky;
  top: 0;
  z-index: 20;
}
.site-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-serif);
  font-size: 17px;
  color: var(--ink);
  white-space: nowrap;
}
.site-logo {
  width: 38px;
  height: 38px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid var(--cinnabar);
  background: var(--paper-card);
}
.site-nav {
  display: flex;
  align-items: center;
  gap: 26px;
  flex: 1;
  font-size: 13px;
}
.nav-item {
  color: var(--ink-soft);
  white-space: nowrap;
  padding: 6px 0;
  border-bottom: 2px solid transparent;
  cursor: pointer;
}
.nav-item:hover,
.nav-item.active {
  color: var(--ink);
  border-bottom-color: var(--cinnabar);
}
.site-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}
.store-link {
  padding: 9px 14px;
  border: 1px solid var(--line-strong);
  border-radius: 3px;
  color: var(--ink);
  font-size: 13px;
  white-space: nowrap;
}
.store-link:hover {
  border-color: #115e59;
  color: #115e59;
}
.store-link .arrow {
  color: var(--cinnabar);
  margin-left: 2px;
}
.site-cta {
  padding: 10px 16px;
  background: #115e59;
  color: #fff;
  border-radius: 3px;
  font-size: 13px;
  white-space: nowrap;
}
.site-cta:hover {
  background: #0d4f4a;
}
.site-main {
  flex: 1;
}
.site-footer {
  padding: 20px 48px;
  text-align: center;
  font-size: 12px;
  color: var(--ink-faint);
  border-top: 1px solid var(--line);
}
@media (max-width: 900px) {
  .site-header {
    padding: 0 16px;
    gap: 12px;
    overflow-x: auto;
  }
  .site-nav {
    gap: 14px;
  }
}
</style>
