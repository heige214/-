/**
 * 门店终端登录数据层（对接真实后端）
 *
 * - 登录：POST /api/v1/auth/login 换取 JWT → GET /api/v1/auth/me 取员工信息 → 登录态存 localStorage
 * - 注册：门店终端无自助注册，由店长在「本店店员」页开通店员账号（见 src/api/staff.ts）
 * - 登录态是响应式的（src/api/session.ts），退出或切换账号后 isManager 等权限判断立即生效
 */

import { ApiError, http } from './http'
import { getSession, getToken, sessionRef, setSession, type LoginRole, type Session } from './session'
import type { StaffLevel } from '@/types/store'

export type { LoginRole, Session }
export { getSession, getToken }

export interface LoginResult {
  ok: boolean
  message: string
  session?: Session
}

interface TokenResponse {
  accessToken: string
  expiresIn: number
}

interface MeResponse {
  id: string
  username: string
  name: string
  phone: string
  role: StaffLevel
  storeId: string
  storeName?: string
  storeCode?: string
  title: string
}

/** 登录：账号为手机号，密码由后端 BCrypt 校验 */
export async function login(username: string, password: string, expectRole?: LoginRole): Promise<LoginResult> {
  if (!username.trim()) return { ok: false, message: '请输入账号' }
  if (!password) return { ok: false, message: '请输入密码' }
  if (expectRole === 'admin') {
    return { ok: false, message: '企业后台暂未接入，请使用门店终端账号登录' }
  }

  try {
    const tokenRes = await http<TokenResponse>('/auth/login', {
      method: 'POST',
      body: { username: username.trim(), password },
    })
    const me = await http<MeResponse>('/auth/me', { token: tokenRes.accessToken })
    const session: Session = {
      token: tokenRes.accessToken,
      username: me.username,
      role: 'store',
      name: me.name,
      title: me.title,
      staffLevel: me.role,
      staffId: me.id,
      storeId: me.storeId,
      storeName: me.storeName,
      storeCode: me.storeCode,
      loginAt: new Date().toISOString(),
    }
    setSession(session)
    return { ok: true, message: '登录成功', session }
  } catch (e) {
    return { ok: false, message: e instanceof ApiError ? e.message : '登录失败，请稍后重试' }
  }
}

/** 校验登录态并匹配角色，供路由守卫使用 */
export function hasAccess(role: LoginRole): boolean {
  const session = sessionRef.value
  return !!session && session.role === role && !!session.token
}

/** 门店终端是否为店长身份（响应式，可在 computed 中安全使用） */
export function isManager(): boolean {
  return sessionRef.value?.staffLevel === 'manager'
}

/** 退出登录：清本地登录态并通知后端（JWT 无状态，后端仅留痕） */
export function logout(): void {
  const token = getToken()
  setSession(null)
  if (token) {
    void http('/auth/logout', { method: 'POST', token }).catch(() => undefined)
  }
}
