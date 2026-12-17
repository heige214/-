import type { Component } from 'vue'
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { hasAccess, isManager } from '@/api/auth'
import DashboardView from '@/views/admin/DashboardView.vue'
import ModuleView from '@/views/admin/ModuleView.vue'
import CashierView from '@/views/store/CashierView.vue'
import StoreFlowView from '@/views/store/StoreFlowView.vue'
import StoreMemberView from '@/views/store/StoreMemberView.vue'
import StoreSettleView from '@/views/store/StoreSettleView.vue'
import StoreStaffView from '@/views/store/StoreStaffView.vue'
import StoreDeviceView from '@/views/store/StoreDeviceView.vue'

const adminModules = [
  { key: 'dashboard', label: '工作台' },
  { key: 'transaction', label: '交易' },
  { key: 'channel', label: '渠道' },
  { key: 'split', label: '分账' },
  { key: 'settlement', label: '清结算' },
  { key: 'transfer', label: '转账' },
  { key: 'store', label: '门店' },
  { key: 'member', label: '会员' },
  { key: 'report', label: '报表' },
  { key: 'risk', label: '风控' },
  { key: 'open', label: '开放平台' },
  { key: 'system', label: '系统' },
  { key: 'flow', label: '业务流程' },
]

export interface StorePage {
  key: string
  label: string
  menuLabel: string
  no: number
  icon: string
  component: Component
  /** 仅店长可见/可进（如本店流水） */
  managerOnly?: boolean
}

/** 门店终端六大模块：path / 标题 / 侧栏编号与图标 */
const storePages: StorePage[] = [
  { key: 'cashier', label: '工作台', menuLabel: '工作台', no: 1, icon: '▣', component: CashierView },
  { key: 'flow', label: '本店流水', menuLabel: '本店流水', no: 2, icon: '▤', component: StoreFlowView, managerOnly: true },
  { key: 'member', label: '本店会员', menuLabel: '本店会员', no: 3, icon: '☺', component: StoreMemberView },
  { key: 'settle', label: '交接班与交班记录', menuLabel: '交接班 · 交班记录', no: 4, icon: '♙', component: StoreSettleView },
  { key: 'staff', label: '本店店员', menuLabel: '本店店员', no: 5, icon: '☷', component: StoreStaffView },
  { key: 'device', label: '终端设备', menuLabel: '终端设备', no: 6, icon: '⛶', component: StoreDeviceView },
]

const adminChildren: RouteRecordRaw[] = adminModules.map((m, i) => ({
  path: i === 0 ? '' : m.key,
  name: `admin-${m.key}`,
  component: i === 0 ? DashboardView : ModuleView,
  meta: { title: m.label, menuKey: m.key },
}))

const storeChildren: RouteRecordRaw[] = storePages.map((p, i) => ({
  path: i === 0 ? '' : p.key,
  name: `store-${p.key}`,
  component: p.component,
  meta: { title: p.label, tabKey: p.key },
}))

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/site' },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/website/LoginView.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/site',
    component: () => import('@/layouts/WebsiteLayout.vue'),
    children: [
      {
        path: '',
        name: 'site-home',
        component: () => import('@/views/website/HomeView.vue'),
        meta: { title: '官网首页' },
      },
    ],
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    children: adminChildren,
  },
  {
    path: '/store',
    component: () => import('@/layouts/StoreLayout.vue'),
    children: storeChildren,
  },
  { path: '/:pathMatch(.*)*', redirect: '/site' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 登录守卫：后台与门店需对应角色登录态，否则跳登录页并携带回跳地址
router.beforeEach((to) => {
  if (to.path.startsWith('/admin') && !hasAccess('admin')) {
    return { path: '/login', query: { role: 'admin', redirect: to.fullPath } }
  }
  if (to.path.startsWith('/store') && !hasAccess('store')) {
    return { path: '/login', query: { role: 'store', redirect: to.fullPath } }
  }
  // 本店流水仅店长可访问，店员直接输地址也回到工作台
  if (to.path.startsWith('/store/flow') && !isManager()) {
    return { path: '/store' }
  }
  return true
})

router.afterEach((to) => {
  const title = (to.meta.title as string) || ''
  document.title = title ? `${title} · 青禾支付云` : '青禾支付云'
})

export { adminModules, storePages }
export default router
