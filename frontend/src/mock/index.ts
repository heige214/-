import type { DashboardData, ScenarioKey, Result, Store, Transaction } from '@/types'

export const scenarioNames: Record<ScenarioKey, string> = {
  'chain-tea': '连锁茶饮',
  platform: '撮合平台',
  group: '集团总部',
}

export function ok<T>(data: T): Result<T> {
  return {
    code: 0,
    message: 'success',
    data,
    traceId: `mock-${Date.now()}`,
  }
}

const transactions: Transaction[] = [
  { id: 't1', orderNo: 'QH202612140001', store: '西湖路店', amount: 3600, status: 'paid', channel: 'wechat', createdAt: '14:32:05' },
  { id: 't2', orderNo: 'QH202612140002', store: '武林路店', amount: 2200, status: 'paid', channel: 'alipay', createdAt: '14:28:41' },
  { id: 't3', orderNo: 'QH202612140003', store: '滨江店', amount: 2600, status: 'paid', channel: 'wechat', createdAt: '14:21:18' },
  { id: 't4', orderNo: 'QH202612140004', store: '西湖路店', amount: 1800, status: 'refunded', channel: 'card', createdAt: '14:15:09' },
  { id: 't5', orderNo: 'QH202612140005', store: '湖滨店', amount: 4800, status: 'paid', channel: 'alipay', createdAt: '14:08:33' },
]

const baseData: Record<ScenarioKey, Omit<DashboardData, 'transactions' | 'ranking'>> = {
  'chain-tea': { todayAmount: 12864000, orders: 1286, stores: 24, pendingSettlement: 4218000 },
  platform: { todayAmount: 35620000, orders: 842, stores: 1, pendingSettlement: 12800000 },
  group: { todayAmount: 98750000, orders: 3260, stores: 68, pendingSettlement: 33500000 },
}

const rankings: Record<ScenarioKey, DashboardData['ranking']> = {
  'chain-tea': [
    { name: '西湖路店', amount: 3286000 },
    { name: '武林路店', amount: 2740000 },
    { name: '滨江店', amount: 2118000 },
  ],
  platform: [
    { name: '撮合交易中心', amount: 22600000 },
    { name: '服务市场', amount: 13020000 },
  ],
  group: [
    { name: '华东大区', amount: 42100000 },
    { name: '华南大区', amount: 31500000 },
    { name: '华北大区', amount: 25150000 },
  ],
}

export const stores: Store[] = [
  { id: 's1', code: 'STORE_BJ_GM_001', name: '青禾茶饮 · 国贸店', status: 'open', todayAmount: 3286000 },
  { id: 's2', code: 'STORE_HZ_XH_002', name: '青禾茶饮 · 西湖路店', status: 'open', todayAmount: 2740000 },
  { id: 's3', code: 'STORE_HZ_WL_003', name: '青禾茶饮 · 武林路店', status: 'open', todayAmount: 2118000 },
  { id: 's4', code: 'STORE_HZ_BJ_004', name: '青禾茶饮 · 滨江店', status: 'open', todayAmount: 1862000 },
  { id: 's5', code: 'STORE_HZ_HB_005', name: '青禾茶饮 · 湖滨店', status: 'open', todayAmount: 1524000 },
]

export function getStoresMock(): Result<Store[]> {
  return ok(stores)
}

export function getDashboardMock(scenario: ScenarioKey): Result<DashboardData> {
  return ok({
    ...baseData[scenario],
    transactions,
    ranking: rankings[scenario],
  })
}
