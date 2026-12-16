import { http } from './http'
import type { StoreStaff } from '@/types/store'

export interface StaffRegisterInput {
  name: string
  phone: string
}

/** 店长开通店员账号（门店终端的「注册」入口，需店长令牌） */
export function registerStaff(input: StaffRegisterInput): Promise<StoreStaff> {
  return http<StoreStaff>('/staff/register', { method: 'POST', body: input })
}
