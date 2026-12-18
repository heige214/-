import { http } from './http'

/** 管理后台 · 01 工作台接口（独立文件，不与其它模块共用） */

export interface AdminDashboardUser {
  id: string
  username: string
  name: string
  phone?: string
  portal?: 'ADMIN' | 'STORE'
  roles: string[]
  tenantId?: string
  storeId?: string
  storeName?: string
  lastLoginAt?: string
}

export interface AdminDashboardKpi {
  /** 今日成功订单数 */
  todayOrderCount: number
  /** 今日实收金额，单位分 */
  todayPaidAmount: number
  /** 今日退款单数 */
  todayRefundCount: number
  /** 今日退款金额，单位分 */
  todayRefundAmount: number
  storeCount: number
  productCount: number
  memberCount: number
  terminalCount: number
}

export interface AdminDashboardTodo {
  pendingTransferApprovals: number
  pendingRefundReviews: number
  activeRiskAlerts: number
}

export interface AdminDashboardOverview {
  today: string
  generatedAt: string
  user: AdminDashboardUser
  kpi: AdminDashboardKpi
  todo: AdminDashboardTodo
}

/** 已有 /auth/me/permissions 返回的当前会话上下文（只取工作台所需字段） */
export interface AdminAuthContext {
  user: {
    id: string
    username: string
    name: string
    phone?: string
    role?: string
    storeId?: string
    storeName?: string
    storeCode?: string
    title?: string
    status?: number
  }
  portal: 'ADMIN' | 'STORE'
  roles: string[]
  permissions: string[]
  permVersion: number
  scopeType?: string
  scopeIds?: string[]
  tenantId?: string
  storeId?: string
}

export function fetchAdminDashboard(): Promise<AdminDashboardOverview> {
  return http<AdminDashboardOverview>('/admin/dashboard')
}

export function fetchAdminAuthContext(): Promise<AdminAuthContext> {
  return http<AdminAuthContext>('/auth/me/permissions')
}
