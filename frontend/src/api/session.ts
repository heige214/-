import { ref } from 'vue'
import type { StaffLevel } from '@/types/store'

export type LoginRole = 'admin' | 'store'

export interface Session {
  token: string
  username: string
  role: LoginRole
  name: string
  title: string
  /** 门店终端业务身份：店长 / 店员 */
  staffLevel?: StaffLevel
  /** 对应本店店员档案 id */
  staffId?: string
  storeId?: string
  storeName?: string
  storeCode?: string
  portal?: 'ADMIN' | 'STORE'
  roles?: string[]
  permissions?: string[]
  permVersion?: number
  scopeType?: string
  scopeIds?: string[]
  loginAt: string
}

const SESSION_KEY = 'qinghe-session'

function readStoredSession(): Session | null {
  try {
    const raw = localStorage.getItem(SESSION_KEY)
    return raw ? (JSON.parse(raw) as Session) : null
  } catch {
    return null
  }
}

/**
 * 响应式登录态：唯一数据源。
 * 用 ref 而不是每次直接读 localStorage，保证退出/切换账号后
 * isManager 等 computed 会立刻重新计算，不会残留上一个账号的权限。
 */
export const sessionRef = ref<Session | null>(readStoredSession())

export function getSession(): Session | null {
  return sessionRef.value
}

export function getToken(): string | null {
  return sessionRef.value?.token ?? null
}

export function setSession(session: Session | null): void {
  sessionRef.value = session
  if (session) {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session))
  } else {
    localStorage.removeItem(SESSION_KEY)
  }
}
