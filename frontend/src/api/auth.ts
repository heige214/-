/**
 * 登录数据层（v1.2 RBAC）
 * - POST /auth/login 带 X-Portal → JWT
 * - GET /auth/me + /auth/me/permissions 拉取角色与权限点
 * - 权限点仅作前端体验层，服务端每次读写重复完整校验
 */
import { ApiError, http } from './http'
import { getSession, getToken, sessionRef, setSession, type LoginRole, type Session } from './session'

export type { LoginRole, Session }
export { getSession, getToken }

export interface LoginResult { ok: boolean; message: string; session?: Session }

interface TokenResponse { accessToken: string; expiresIn: number }
interface MeResponse {
  id: string; username: string; name: string; phone: string; role: string
  storeId?: string; storeName?: string; storeCode?: string; title: string; status: number
}
interface PermResponse {
  user: MeResponse
  portal: 'ADMIN' | 'STORE'
  roles: string[]
  permissions: string[]
  permVersion: number
  scopeType?: string
  scopeIds?: string[]
  tenantId?: string
  storeId?: string
}

export async function login(username: string, password: string, expectRole?: LoginRole): Promise<LoginResult> {
  if (!username.trim()) return { ok: false, message: '请输入账号' }
  if (!password) return { ok: false, message: '请输入密码' }
  const portal: 'ADMIN' | 'STORE' = expectRole === 'admin' ? 'ADMIN' : 'STORE'
  try {
    const tokenRes = await http<TokenResponse>('/auth/login', {
      method: 'POST', body: { username: username.trim(), password }, portal,
    })
    const token = tokenRes.accessToken
    const ctx = await http<PermResponse>('/auth/me/permissions', { token, portal })
    const session: Session = {
      token,
      username: ctx.user.username,
      role: portal === 'ADMIN' ? 'admin' : 'store',
      name: ctx.user.name,
      title: ctx.user.title,
      staffLevel: ctx.user.role === 'manager' ? 'manager' : 'clerk',
      staffId: ctx.user.id,
      storeId: ctx.user.storeId,
      storeName: ctx.user.storeName,
      storeCode: ctx.user.storeCode,
      portal: ctx.portal,
      roles: ctx.roles,
      permissions: ctx.permissions,
      permVersion: ctx.permVersion,
      scopeType: ctx.scopeType,
      scopeIds: ctx.scopeIds,
      loginAt: new Date().toISOString(),
    }
    setSession(session)
    return { ok: true, message: '登录成功', session }
  } catch (e) {
    return { ok: false, message: e instanceof ApiError ? e.message : '登录失败，请稍后重试' }
  }
}

/** 是否拥有权限点（体验层；服务端会重复校验） */
export function can(permission: string): boolean {
  return sessionRef.value?.permissions?.includes(permission) ?? false
}

/** 是否拥有角色 */
export function hasRole(role: string): boolean {
  return sessionRef.value?.roles?.includes(role) ?? false
}

export function hasAccess(role: LoginRole): boolean {
  const s = sessionRef.value
  return !!s && s.role === role && !!s.token
}

export function isManager(): boolean {
  return sessionRef.value?.staffLevel === 'manager'
}

export function logout(): void {
  const token = getToken()
  setSession(null)
  if (token) void http('/auth/logout', { method: 'POST', token }).catch(() => undefined)
}
