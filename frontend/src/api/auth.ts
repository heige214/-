/**
 * 静态登录数据层
 *
 * 当前阶段：账号与校验逻辑写死在前端，登录态存 localStorage，供演示流程使用。
 * 后期接数据库：将 login() / getSession() 内部改为调用 /api/v1/auth/login 等真实接口，
 * 上层组件与路由守卫无需改动（保持同样的函数签名与返回结构）。
 */

export type LoginRole = 'admin' | 'store'

export interface Account {
  username: string
  password: string
  role: LoginRole
  name: string
  title: string
}

export interface Session {
  username: string
  role: LoginRole
  name: string
  title: string
  loginAt: string
}

export interface LoginResult {
  ok: boolean
  message: string
  session?: Session
}

/** 静态账号表（后期替换为数据库查询） */
const DEMO_ACCOUNTS: Account[] = [
  { username: 'admin', password: '123456', role: 'admin', name: '管理员', title: '企业后台 · 系统管理员' },
  { username: 'shop', password: '123456', role: 'store', name: '收银员小李', title: '门店终端 · 早班收银员' },
]

const SESSION_KEY = 'qinghe-session'

/** 登录校验：静态匹配，返回统一结果结构 */
export function login(username: string, password: string, expectRole?: LoginRole): LoginResult {
  const account = DEMO_ACCOUNTS.find(
    (a) => a.username === username.trim() && a.password === password && (!expectRole || a.role === expectRole),
  )
  if (!account) {
    return { ok: false, message: expectRole ? '账号或密码错误，或该账号无权登录此端' : '账号或密码错误' }
  }
  const session: Session = {
    username: account.username,
    role: account.role,
    name: account.name,
    title: account.title,
    loginAt: new Date().toISOString(),
  }
  localStorage.setItem(SESSION_KEY, JSON.stringify(session))
  return { ok: true, message: '登录成功', session }
}

/** 读取当前登录态 */
export function getSession(): Session | null {
  try {
    const raw = localStorage.getItem(SESSION_KEY)
    return raw ? (JSON.parse(raw) as Session) : null
  } catch {
    return null
  }
}

/** 校验登录态并匹配角色，供路由守卫使用 */
export function hasAccess(role: LoginRole): boolean {
  const session = getSession()
  return !!session && session.role === role
}

/** 退出登录 */
export function logout(): void {
  localStorage.removeItem(SESSION_KEY)
}

/** 演示账号提示（登录页展示用） */
export function demoAccounts(role: LoginRole): Account[] {
  return DEMO_ACCOUNTS.filter((a) => a.role === role)
}
