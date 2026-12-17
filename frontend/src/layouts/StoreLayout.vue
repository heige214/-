<template>
  <div class="store-layout">
    <aside class="store-side">
      <RouterLink to="/site" class="store-brand">
        <img class="store-logo" src="/logo.svg" alt="青禾支付云标志" />
        <div class="brand-text">
          <strong>门店终端</strong>
          <small>STORE TERMINAL</small>
        </div>
      </RouterLink>

      <div class="current-store">
        <div class="store-label">当前门店</div>
        <div class="store-name-row">
          <span class="shop-icon">⌂</span>
          <span class="store-name">{{ session?.storeName || '未绑定门店' }}</span>
        </div>
        <div class="store-code">{{ session?.storeCode || '' }}</div>
      </div>

      <div class="shift-box">
        <div class="shift-label">当班收银员</div>
        <div class="shift-name">{{ terminal.currentShift.cashierName }}</div>
        <div class="shift-meta">
          {{ terminal.isManager ? '店长' : '店员' }} · {{ session?.name }} 在岗
          <span v-if="terminal.soldOut" class="soldout-flag">今日售罄</span>
        </div>
      </div>

      <nav class="store-menu">
        <RouterLink
          v-for="(tab, idx) in visiblePages"
          :key="tab.key"
          :to="tab.key === 'cashier' ? '/store' : `/store/${tab.key}`"
          class="menu-item"
          :class="{ active: activeKey === tab.key }"
        >
          <span class="menu-no">{{ String(idx + 1).padStart(2, '0') }}</span>
          <span class="menu-icon">{{ tab.icon }}</span>
          <span class="menu-label">{{ tab.menuLabel }}</span>
        </RouterLink>
      </nav>

      <div class="store-foot">
        <span class="status-dot" />营业中 · {{ session ? session.name : '未登录' }}
        <button class="logout-btn" @click="onLogout">退出</button>
      </div>
    </aside>

    <section class="store-content">
      <RouterView />
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { storePages } from '@/router'
import { useStoreTerminal } from '@/stores/storeTerminal'
import { getSession, logout } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const terminal = useStoreTerminal()
const activeKey = computed(() => (route.meta.tabKey as string) ?? 'cashier')
const session = computed(() => getSession())
/** 按身份过滤菜单：managerOnly 的模块店员不显示 */
const visiblePages = computed(() => storePages.filter((p) => !p.managerOnly || terminal.isManager))

function loadData() {
  if (!getSession()?.token) return
  void terminal.refreshAll().catch(() => undefined)
}

onMounted(() => {
  // 新会话进入门店终端前先清空上一个账号残留的当班/列表状态，再从接口拉取最新数据
  terminal.reset()
  loadData()
})
watch(() => route.meta.tabKey, loadData)

function onLogout() {
  logout()
  terminal.reset()
  router.push('/site')
}
</script>

<style scoped>
.store-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--paper-card);
}
.store-side {
  width: 272px;
  flex-shrink: 0;
  height: 100vh;
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  background: var(--paper-card);
  border-right: 1px solid var(--line);
}
.store-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 24px 22px;
  border-bottom: 1px solid var(--line);
}
.store-logo {
  width: 36px;
  height: 36px;
}
.shift-box {
  padding: 11px 22px;
  border-bottom: 1px solid var(--line);
  background: rgba(236, 229, 214, 0.35);
}
.shift-label { font-size: 11px; color: var(--ink-faint); }
.shift-name {
  font-family: var(--font-serif);
  font-size: 16px;
  color: var(--ink);
  margin-top: 3px;
}
.shift-meta { font-size: 10px; color: var(--ink-soft); margin-top: 4px; }
.soldout-flag {
  color: var(--cinnabar);
  border: 1px solid var(--cinnabar);
  border-radius: 2px;
  padding: 0 4px;
  margin-left: 4px;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}
.brand-text strong {
  font-family: var(--font-serif);
  font-size: 18px;
  color: var(--ink);
}
.brand-text small {
  font-size: 10px;
  letter-spacing: 1.2px;
  color: var(--ink-soft);
}
.current-store {
  padding: 20px 22px;
  border-bottom: 1px solid var(--line);
}
.store-label {
  font-size: 12px;
  color: var(--ink-faint);
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.store-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--cinnabar);
}
.shop-icon {
  font-size: 20px;
  line-height: 1;
  flex-shrink: 0;
}
.store-name {
  font-size: 15px;
  font-family: var(--font-serif);
  font-weight: 700;
  color: var(--cinnabar);
  line-height: 1.4;
  word-break: break-all;
}
.store-code {
  margin-top: 6px;
  font-size: 12px;
  color: var(--ink-soft);
  letter-spacing: 0.5px;
}
.store-menu {
  padding: 10px 0;
  flex: 1;
  overflow-y: auto;
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 22px;
  color: var(--ink-soft);
  border-left: 3px solid transparent;
}
.menu-item:hover {
  background: rgba(17, 94, 89, 0.04);
}
.menu-item.active {
  background: rgba(17, 94, 89, 0.08);
  border-left-color: #115e59;
  color: var(--ink);
}
.menu-no {
  font-family: var(--font-serif);
  font-size: 13px;
  color: var(--ink-faint);
  width: 20px;
}
.menu-item.active .menu-no {
  color: var(--cinnabar);
}
.menu-icon {
  font-size: 18px;
  width: 22px;
  text-align: center;
}
.menu-label {
  font-size: 14px;
}
.store-foot {
  padding: 16px 22px;
  border-top: 1px solid var(--line);
  font-size: 11px;
  color: var(--ink-soft);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.logout-btn {
  font-size: 11px;
  font-family: inherit;
  color: var(--cinnabar);
  background: transparent;
  border: 1px solid var(--line-strong);
  border-radius: 2px;
  padding: 3px 9px;
  cursor: pointer;
}
.logout-btn:hover {
  border-color: var(--cinnabar);
}
.status-dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--success);
  margin-right: 6px;
}
.store-content {
  flex: 1;
  min-width: 0;
  height: 100vh;
  overflow-y: auto;
  padding: 24px;
}
@media (max-width: 720px) {
  .store-layout {
    flex-direction: column;
    height: auto;
    overflow: visible;
  }
  .store-side {
    width: 100%;
    height: auto;
    position: static;
  }
  .store-content {
    height: auto;
    overflow-y: visible;
  }
  .store-menu {
    display: grid;
    grid-template-columns: 1fr 1fr;
  }
}
</style>
