import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { hasAccess } from '@/api/auth'
import DashboardView from '@/views/admin/DashboardView.vue'
import ModuleView from '@/views/admin/ModuleView.vue'
import CashierView from '@/views/store/CashierView.vue'
import StoreSubView from '@/views/store/StoreSubView.vue'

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

const storePages = [
  { key: 'cashier', label: '收银工作台', menuLabel: '工作台', no: 1, icon: '▣' },
  { key: 'flow', label: '本店流水', menuLabel: '本店流水', no: 2, icon: '▤' },
  { key: 'settle', label: '交接班日结', menuLabel: '交接班 · 日结', no: 3, icon: '♙' },
  { key: 'device', label: '终端设备', menuLabel: '终端设备', no: 4, icon: '⛶' },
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
  component: i === 0 ? CashierView : StoreSubView,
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
  return true
})

router.afterEach((to) => {
  const title = (to.meta.title as string) || ''
  document.title = title ? `${title} · 青禾支付云` : '青禾支付云'
})

export { adminModules, storePages }
export default router
