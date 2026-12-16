import { defineStore } from 'pinia'
import { computed, ref, watch } from 'vue'
import { getSession } from '@/api/auth'
import { createSeedState, newId, nextOrderNo, storeProducts, timeStr } from '@/mock/storeData'
import {
  memberLevelConfig,
  type MemberLevel,
  type MemberLog,
  type OrderItem,
  type PayMethod,
  type ShiftRecord,
  type StoreDevice,
  type StoreMember,
  type StoreOrder,
  type StoreStaff,
  type StoreStateSnapshot,
} from '@/types/store'

const STATE_KEY = 'qinghe-store-terminal'

function loadState(): StoreStateSnapshot {
  try {
    const raw = localStorage.getItem(STATE_KEY)
    if (raw) return JSON.parse(raw) as StoreStateSnapshot
  } catch {
    // 数据损坏时回退到种子数据
  }
  return createSeedState()
}

export const useStoreTerminal = defineStore('storeTerminal', () => {
  const state = ref<StoreStateSnapshot>(loadState())

  // 持久化（后期接数据库后移除）
  watch(
    state,
    (v) => localStorage.setItem(STATE_KEY, JSON.stringify(v)),
    { deep: true },
  )

  const products = storeProducts
  const orders = computed(() => state.value.orders)
  const members = computed(() => state.value.members)
  const memberLogs = computed(() => state.value.memberLogs)
  const staff = computed(() => state.value.staff)
  const devices = computed(() => state.value.devices)
  const shifts = computed(() => state.value.shifts)
  const currentShift = computed(() => state.value.currentShift)
  const soldOut = computed(() => state.value.soldOut)

  /** 当前登录店员的业务身份，默认按店员处理（最小权限） */
  const level = computed(() => getSession()?.staffLevel ?? 'clerk')
  const isManager = computed(() => level.value === 'manager')
  const currentStaff = computed(() =>
    state.value.staff.find((s) => s.id === getSession()?.staffId) ?? state.value.staff[0],
  )

  function requireManager(): boolean {
    return isManager.value
  }

  // ---------- 收银台 ----------
  interface PayInput {
    items: OrderItem[]
    method: PayMethod
    memberId?: string
  }
  interface PayOutput {
    ok: boolean
    message: string
    order?: StoreOrder
  }

  function createOrder(input: PayInput): PayOutput {
    const subtotal = input.items.reduce((s, i) => s + i.price * i.qty, 0)
    const member = input.memberId
      ? state.value.members.find((m) => m.id === input.memberId)
      : undefined
    const discount = member
      ? Math.round(subtotal * (1 - memberLevelConfig[member.level].discount))
      : 0
    const amount = subtotal - discount

    if (state.value.soldOut) return { ok: false, message: '本店今日已标记售罄，暂不可开单' }
    if (!input.items.length) return { ok: false, message: '请先选择商品' }
    if (input.method === 'balance') {
      if (!member) return { ok: false, message: '会员储值支付需先识别会员' }
      if (member.balance < amount) return { ok: false, message: '会员储值余额不足' }
      member.balance -= amount
      state.value.memberLogs.unshift({
        id: newId('l'), memberId: member.id, type: 'consume',
        amount, note: `消费 · ${nextOrderNo()}`, createdAt: timeStr(),
      })
    }

    const cashier = currentStaff.value
    const order: StoreOrder = {
      id: newId('o'),
      orderNo: nextOrderNo(),
      items: input.items,
      subtotal,
      discount,
      amount,
      method: input.method,
      memberId: member?.id,
      memberName: member?.name,
      status: 'paid',
      cashierId: cashier?.id ?? 'unknown',
      cashierName: cashier?.name ?? getSession()?.name ?? '未知',
      createdAt: timeStr(),
    }
    state.value.orders.unshift(order)
    state.value.currentShift.orderCount += 1
    return { ok: true, message: '收款成功', order }
  }

  function toggleSoldOut(): boolean {
    if (!requireManager()) return false
    state.value.soldOut = !state.value.soldOut
    return true
  }

  // ---------- 本店流水 ----------
  function refundOrder(id: string): { ok: boolean; message: string } {
    if (!requireManager()) return { ok: false, message: '仅店长可操作退款' }
    const order = state.value.orders.find((o) => o.id === id)
    if (!order) return { ok: false, message: '订单不存在' }
    if (order.status !== 'paid') return { ok: false, message: '该订单已退款' }
    order.status = 'refunded'
    order.refundAt = timeStr()
    order.refundBy = getSession()?.name ?? '店长'
    if (order.method === 'balance' && order.memberId) {
      const member = state.value.members.find((m) => m.id === order.memberId)
      if (member) member.balance += order.amount
    }
    return { ok: true, message: '退款成功' }
  }

  // ---------- 本店会员 ----------
  function addMember(input: { name: string; phone: string; level: MemberLevel }): { ok: boolean; message: string } {
    if (!input.name.trim() || !input.phone.trim()) return { ok: false, message: '请填写姓名与手机号' }
    if (state.value.members.some((m) => m.phone === input.phone.trim()))
      return { ok: false, message: '该手机号已是会员' }
    state.value.members.unshift({
      id: newId('m'), name: input.name.trim(), phone: input.phone.trim(),
      level: input.level, balance: 0, createdAt: timeStr(),
    })
    return { ok: true, message: '会员新建成功' }
  }

  function rechargeMember(memberId: string, amountFen: number): { ok: boolean; message: string } {
    if (amountFen <= 0) return { ok: false, message: '充值金额需大于 0' }
    const member = state.value.members.find((m) => m.id === memberId)
    if (!member) return { ok: false, message: '会员不存在' }
    member.balance += amountFen
    state.value.memberLogs.unshift({
      id: newId('l'), memberId, type: 'recharge',
      amount: amountFen, note: '门店充值 · 扫码', createdAt: timeStr(),
    })
    return { ok: true, message: '充值成功' }
  }

  function updateMemberLevel(memberId: string, level: MemberLevel): { ok: boolean; message: string } {
    if (!requireManager()) return { ok: false, message: '仅店长可修改会员等级与折扣' }
    const member = state.value.members.find((m) => m.id === memberId)
    if (!member) return { ok: false, message: '会员不存在' }
    member.level = level
    return { ok: true, message: '等级已更新' }
  }

  function deleteMember(memberId: string): { ok: boolean; message: string } {
    if (!requireManager()) return { ok: false, message: '仅店长可删除会员' }
    if (state.value.orders.some((o) => o.memberId === memberId))
      return { ok: false, message: '该会员有历史订单，不可删除' }
    state.value.members = state.value.members.filter((m) => m.id !== memberId)
    state.value.memberLogs = state.value.memberLogs.filter((l) => l.memberId !== memberId)
    return { ok: true, message: '会员已删除' }
  }

  // ---------- 交接班与日结 ----------
  const shiftOrders = computed(() =>
    state.value.orders.filter((o) => o.createdAt >= state.value.currentShift.startedAt),
  )
  const shiftSummary = computed(() => {
    const paid = shiftOrders.value.filter((o) => o.status === 'paid')
    const refunded = shiftOrders.value.filter((o) => o.status === 'refunded')
    return {
      orders: shiftOrders.value.length,
      received: paid.reduce((s, o) => s + o.amount, 0),
      refund: refunded.reduce((s, o) => s + o.amount, 0),
    }
  })

  function confirmShift(countedFen: number): { ok: boolean; message: string } {
    if (!requireManager()) return { ok: false, message: '仅店长可确认交班' }
    const net = shiftSummary.value.received - shiftSummary.value.refund
    const record: ShiftRecord = {
      id: newId('sh'), date: state.value.currentShift.startedAt.slice(0, 10),
      cashierName: state.value.currentShift.cashierName,
      orders: shiftSummary.value.orders,
      received: shiftSummary.value.received,
      refund: shiftSummary.value.refund,
      counted: countedFen,
      difference: countedFen - net,
      confirmedBy: getSession()?.name ?? '店长',
      confirmedAt: timeStr(),
    }
    state.value.shifts.unshift(record)
    // 交班后开启新班次，当班收银员沿用当前店员
    state.value.currentShift = {
      cashierId: currentStaff.value?.id ?? '',
      cashierName: currentStaff.value?.name ?? record.cashierName,
      startedAt: timeStr(),
      orderCount: 0,
    }
    return { ok: true, message: '交班已确认，日结记录已归档' }
  }

  // ---------- 本店店员 ----------
  function addStaff(input: { name: string; phone: string }): { ok: boolean; message: string } {
    if (!requireManager()) return { ok: false, message: '仅店长可新增店员账号' }
    if (!input.name.trim() || !input.phone.trim()) return { ok: false, message: '请填写姓名与手机号' }
    if (state.value.staff.some((s) => s.phone === input.phone.trim()))
      return { ok: false, message: '该手机号已存在' }
    state.value.staff.push({
      id: newId('st'), name: input.name.trim(), phone: input.phone.trim(),
      level: 'clerk', status: 'active', onDuty: false, shift: '早班', createdAt: timeStr(),
    })
    return { ok: true, message: '店员账号已开通（初始密码 123456）' }
  }

  function toggleStaff(id: string): { ok: boolean; message: string } {
    if (!requireManager()) return { ok: false, message: '仅店长可启用或停用店员' }
    const target = state.value.staff.find((s) => s.id === id)
    if (!target) return { ok: false, message: '店员不存在' }
    if (target.level === 'manager') return { ok: false, message: '店长账号由组织与系统管理' }
    target.status = target.status === 'active' ? 'disabled' : 'active'
    if (target.status === 'disabled') target.onDuty = false
    return { ok: true, message: target.status === 'active' ? '已启用' : '已停用' }
  }

  function setOnDuty(id: string): { ok: boolean; message: string } {
    if (!requireManager()) return { ok: false, message: '仅店长可设置当班收银员' }
    const target = state.value.staff.find((s) => s.id === id)
    if (!target || target.status !== 'active') return { ok: false, message: '该店员不可当班' }
    state.value.staff.forEach((s) => { s.onDuty = false })
    target.onDuty = true
    state.value.currentShift.cashierId = target.id
    state.value.currentShift.cashierName = target.name
    return { ok: true, message: `已设 ${target.name} 为当班收银员` }
  }

  // ---------- 终端设备 ----------
  function toggleDeviceOnline(id: string): void {
    const d = state.value.devices.find((x) => x.id === id)
    if (d) {
      d.online = !d.online
      d.lastActive = timeStr()
    }
  }

  function resetAll(): void {
    state.value = createSeedState()
  }

  return {
    state, products, orders, members, memberLogs, staff, devices, shifts,
    currentShift, soldOut, level, isManager, currentStaff,
    shiftOrders, shiftSummary,
    createOrder, toggleSoldOut, refundOrder,
    addMember, rechargeMember, updateMemberLevel, deleteMember,
    confirmShift,
    addStaff, toggleStaff, setOnDuty,
    toggleDeviceOnline, resetAll,
  }
})

export type { StoreOrder, StoreMember, StoreStaff, StoreDevice, MemberLog, ShiftRecord }
