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
        <div class="store-label">当前门店 <span class="switch-hint">点击切换</span></div>
        <div class="store-select-wrap">
          <span class="shop-icon">⌂</span>
          <select
            class="store-select"
            :value="store.currentStoreId"
            @change="onStoreChange"
          >
            <option v-for="s in store.storeList" :key="s.id" :value="s.id">
              {{ s.name }}
            </option>
          </select>
          <span class="select-arrow">▾</span>
        </div>
        <div class="store-code">{{ store.currentStore.code }}</div>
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
          v-for="tab in storePages"
          :key="tab.key"
          :to="tab.key === 'cashier' ? '/store' : `/store/${tab.key}`"
          class="menu-item"
          :class="{ active: activeKey === tab.key }"
        >
          <span class="menu-no">{{ String(tab.no).padStart(2, '0') }}</span>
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
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { storePages } from '@/router'
import { useDemoStore } from '@/stores/demo'
import { useStoreTerminal } from '@/stores/storeTerminal'
import { getSession, logout } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const store = useDemoStore()
const terminal = useStoreTerminal()
const activeKey = computed(() => (route.meta.tabKey as string) ?? 'cashier')
const session = computed(() => getSession())

function onLogout() {
  logout()
  router.push('/site')
}

function onStoreChange(e: Event) {
  store.setCurrentStore((e.target as HTMLSelectElement).value)
}
</script>

<style scoped>
.store-layout {
  display: flex;
  min-height: 100vh;
  background: var(--paper-card);
}
.store-side {
  width: 272px;
  flex-shrink: 0;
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
.switch-hint {
  font-size: 10px;
  color: var(--cinnabar);
  opacity: 0.8;
}
.store-select-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--cinnabar);
  position: relative;
}
.shop-icon {
  font-size: 20px;
  line-height: 1;
  flex-shrink: 0;
}
.store-select {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  font-family: var(--font-serif);
  font-weight: 700;
  color: var(--cinnabar);
  background: transparent;
  border: none;
  border-bottom: 1px dashed rgba(168, 56, 48, 0.4);
  padding: 4px 18px 4px 0;
  cursor: pointer;
  appearance: none;
  outline: none;
}
.store-select:hover {
  border-bottom-color: var(--cinnabar);
}
.select-arrow {
  position: absolute;
  right: 0;
  pointer-events: none;
  font-size: 12px;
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
  padding: 24px;
}
@media (max-width: 720px) {
  .store-layout {
    flex-direction: column;
  }
  .store-side {
    width: 100%;
  }
  .store-menu {
    display: grid;
    grid-template-columns: 1fr 1fr;
  }
}
</style>
