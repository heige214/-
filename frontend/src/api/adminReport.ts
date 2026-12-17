/**
 * 报表分析（后台只读）接口封装 —— 组员B / 模块09。
 * 对应后端 AdminReportController：/api/v1/admin/reports/overview|export。
 * 金额单位：分；日期：yyyy-MM-dd。
 */
import { http } from './http'
import { getToken } from './session'

export interface ReportSummary {
  successOrderCount: number
  paidAmount: number
  refundOrderCount: number
  refundAmount: number
  netAmount: number
}

export interface ReportDaily {
  date: string
  orderCount: number
  paidAmount: number
  refundCount: number
  refundAmount: number
  netAmount: number
}

export interface ReportMethod {
  method: string
  orderCount: number
  amount: number
}

export interface ReportOverview {
  summary: ReportSummary
  daily: ReportDaily[]
  methods: ReportMethod[]
  startDate: string
  endDate: string
}

/** 概览（默认近7天） */
export function getReportOverview(startDate?: string, endDate?: string): Promise<ReportOverview> {
  const params = new URLSearchParams()
  if (startDate) params.append('startDate', startDate)
  if (endDate) params.append('endDate', endDate)
  const qs = params.toString()
  return http<ReportOverview>(`/admin/reports/overview${qs ? '?' + qs : ''}`)
}

/** 导出按天明细 CSV（需要 report:export 权限） */
export async function exportReportCsv(startDate?: string, endDate?: string): Promise<string> {
  const params = new URLSearchParams()
  if (startDate) params.append('startDate', startDate)
  if (endDate) params.append('endDate', endDate)
  const qs = params.toString()
  const token = getToken() || ''
  const res = await fetch(`/api/v1/admin/reports/export${qs ? '?' + qs : ''}`, {
    headers: { Authorization: `Bearer ${token}`, 'X-Portal': 'ADMIN' },
  })
  const text = await res.text()
  if (!res.ok) {
    let msg = text
    try { msg = (JSON.parse(text).message) || text } catch { /* keep raw */ }
    throw new Error(msg || '导出失败')
  }
  return text
}

/** 金额格式化：分 → 元 */
export function yuan(fen: number): string {
  return (fen / 100).toFixed(2)
}

/** 格式化日期为 yyyy-MM-dd */
export function ymd(d: Date): string {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}
