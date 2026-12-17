/**
 * 门店终端状态：全部来自后端真实接口（MySQL），不再使用 localStorage 模拟数据。
 * 页面通过 refreshAll() 拉取；写操作调用接口后刷新对应数据。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getSession } from '@/api/auth'
import { ApiError } from '@/api/http'
import { storeApi } from '@/api/store'
import type {
  CurrentShift,
  DailySummary,
  DeviceType,
  MemberLevel,
  MemberLog,
  PayMethod,
  ShiftRecord,
  StoreDevice,
  StoreMember,
  StoreOrder,
  StoreProduct,
  StoreStaff,
} from '@/types/store'

function errMsg(e: unknown, fallback = '操作失败，请稍后重试'): string {
  if (e instanceof ApiError) return e.message
  if (e instanceof Error && e.message) return e.message
  return fallback
}

export const useStoreTerminal = defineStore('storeTerminal', () => {
  const products = ref<StoreProduct[]>([])
  const soldOut = ref(false)
  const orders = ref<StoreOrder[]>([])
  const members = ref<StoreMember[]>([])
  const memberLogs = ref<MemberLog[]>([])
  const staff = ref<StoreStaff[]>([])
  const devices = ref<StoreDevice[]>([])
  const shifts = ref<ShiftRecord[]>([])
  const currentShift = ref<CurrentShift>({ cashierId: '', cashierName: '未开班', startedAt: '', orderCount: 0 })
  const activeShiftId = ref('')
  const shiftOrders = ref<StoreOrder[]>([])
  const shiftSummary = ref({ orders: 0, received: 0, refund: 0 })
  const dailySummaries = ref<DailySummary[]>([])
  const loading = ref(false)
  /**
   * 登录代次。reset() 递增后，已经发出的 refreshAll / refreshShift 在写回前发现代次变化就丢弃结果，
   * 避免上一个账号的响应在退出或下一次登录之后覆盖当前门店数据。
   */
  let dataEpoch = 0

  /** 当前登录店员的业务身份，默认按店员处理（最小权限） */
  const level = computed(() => getSession()?.staffLevel ?? 'clerk')
  const isManager = computed(() => level.value === 'manager')
  /** 当前登录人是否就是当班收银员（仅本人可开单、可确认交班） */
  const isOnDuty = computed(
    () => !!currentShift.value.cashierId && getSession()?.staffId === currentShift.value.cashierId,
  )
  const currentStaff = computed(() => staff.value.find((s) => s.id === getSession()?.staffId))

  /** 清空门店数据：退出登录/切换账号时调用，避免上一个账号的当班、权限、列表状态残留 */
  function reset(): void {
    dataEpoch += 1
    products.value = []
    soldOut.value = false
    orders.value = []
    members.value = []
    memberLogs.value = []
    staff.value = []
    devices.value = []
    shifts.value = []
    currentShift.value = { cashierId: '', cashierName: '未开班', startedAt: '', orderCount: 0 }
    activeShiftId.value = ''
    shiftOrders.value = []
    shiftSummary.value = { orders: 0, received: 0, refund: 0 }
    dailySummaries.value = []
    loading.value = false
  }

  async function refreshShift(): Promise<void> {
    const epoch = dataEpoch
    const [cur, hist, daily] = await Promise.all([
      storeApi.currentShift(),
      storeApi.shifts(),
      storeApi.dailySummary(),
    ])
    if (epoch !== dataEpoch) return
    if (cur.shift) {
      currentShift.value = { ...cur.shift, orderCount: cur.summary.orders }
      activeShiftId.value = cur.shift.id ?? ''
      shiftOrders.value = cur.orders
      shiftSummary.value = cur.summary
    } else {
      currentShift.value = { cashierId: '', cashierName: '未开班', startedAt: '', orderCount: 0 }
      activeShiftId.value = ''
      shiftOrders.value = []
      shiftSummary.value = { orders: 0, received: 0, refund: 0 }
    }
    shifts.value = hist
    dailySummaries.value = daily
  }

  /** 拉取门店终端全部真实数据（门店流水仅店长可拉取） */
  async function refreshAll(): Promise<void> {
    const epoch = dataEpoch
    loading.value = true
    try {
      const [prodRes, mem, stf, dev] = await Promise.all([
        storeApi.products(),
        storeApi.members(),
        storeApi.staff(),
        storeApi.devices(),
      ])
      if (epoch !== dataEpoch) return
      products.value = prodRes.products
      soldOut.value = prodRes.soldOut
      members.value = mem
      staff.value = stf
      devices.value = dev
      await refreshShift()
      if (epoch !== dataEpoch) return
      const nextOrders = isManager.value ? await storeApi.orders() : []
      if (epoch !== dataEpoch) return
      orders.value = nextOrders
    } finally {
      if (epoch === dataEpoch) loading.value = false
    }
  }

  async function loadMemberLogs(memberId: string): Promise<void> {
    try {
      const logs = await storeApi.memberLogs(memberId)
      memberLogs.value = [...memberLogs.value.filter((l) => l.memberId !== memberId), ...logs]
    } catch {
      // 日志加载失败不影响主流程
    }
  }

  // ---------- 收银台 ----------
  interface PayInput {
    items: { productId: string; qty: number }[]
    method: PayMethod
    memberId?: string
  }
  interface PayOutput {
    ok: boolean
    message: string
    order?: StoreOrder
  }

  async function createOrder(input: PayInput): Promise<PayOutput> {
    try {
      const order = await storeApi.createOrder(input)
      const [mem, prod] = await Promise.all([storeApi.members(), storeApi.products()])
      members.value = mem
      products.value = prod.products
      soldOut.value = prod.soldOut
      await refreshShift()
      if (isManager.value) orders.value = await storeApi.orders()
      return { ok: true, message: '收款成功', order }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  /** 店长添加新商品（默认上架，名称本店唯一） */
  async function addProduct(input: { name: string; price: number; color: string }): Promise<{ ok: boolean; message: string }> {
    try {
      await storeApi.createProduct(input)
      products.value = (await storeApi.products()).products
      return { ok: true, message: '商品已添加并上架' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  /** 模拟支付回调：成功→订单已支付入流水；失败→订单关闭 */
  async function simulatePay(paymentId: string, success: boolean): Promise<{ ok: boolean; message: string; paid?: boolean; order?: StoreOrder }> {
    try {
      const order = await storeApi.simulatePayment(paymentId, success)
      const paid = order.paymentStatus === 'SUCCESS'
      const [mem, prod] = await Promise.all([storeApi.members(), storeApi.products()])
      members.value = mem
      products.value = prod.products
      soldOut.value = prod.soldOut
      await refreshShift()
      if (isManager.value) orders.value = await storeApi.orders()
      return { ok: true, message: paid ? '支付成功' : '支付失败', paid, order }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  async function toggleSoldOut(): Promise<{ ok: boolean; message: string }> {
    try {
      const r = await storeApi.toggleSoldOut()
      soldOut.value = r.soldOut
      return { ok: true, message: r.soldOut ? '已标记本店今日售罄' : '已取消售罄标记' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  // ---------- 本店流水（仅店长） ----------
  async function refundOrder(id: string): Promise<{ ok: boolean; message: string }> {
    try {
      const result = await storeApi.refundOrder(id)
      await refreshAll()
      return { ok: true, message: result.pendingApproval ? '单笔超过 500 元，已提交退款复核' : '退款成功' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  // ---------- 本店会员 ----------
  async function addMember(input: { name: string; phone: string; level: MemberLevel }): Promise<{ ok: boolean; message: string }> {
    try {
      await storeApi.createMember(input)
      members.value = await storeApi.members()
      return { ok: true, message: '会员新建成功' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  async function rechargeMember(memberId: string, amountFen: number): Promise<{ ok: boolean; message: string }> {
    try {
      await storeApi.recharge(memberId, amountFen)
      members.value = await storeApi.members()
      await loadMemberLogs(memberId)
      return { ok: true, message: '充值成功' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  async function updateMemberLevel(memberId: string, newLevel: MemberLevel): Promise<{ ok: boolean; message: string }> {
    try {
      await storeApi.updateMemberLevel(memberId, newLevel)
      members.value = await storeApi.members()
      return { ok: true, message: '等级已更新' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  async function deleteMember(memberId: string): Promise<{ ok: boolean; message: string }> {
    try {
      await storeApi.deleteMember(memberId)
      members.value = await storeApi.members()
      memberLogs.value = memberLogs.value.filter((l) => l.memberId !== memberId)
      return { ok: true, message: '会员已删除' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  // ---------- 交接班与交班记录 ----------
  async function confirmShift(countedFen: number): Promise<{ ok: boolean; message: string }> {
    if (!activeShiftId.value) return { ok: false, message: '当前没有进行中的班次' }
    try {
      await storeApi.confirmShift(activeShiftId.value, countedFen)
      await refreshAll()
      return { ok: true, message: '交班已确认并归档为交班记录，请店长重新指定当班收银员' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  // ---------- 本店店员 ----------
  async function toggleStaff(id: string): Promise<{ ok: boolean; message: string }> {
    const target = staff.value.find((s) => s.id === id)
    if (!target) return { ok: false, message: '店员不存在' }
    try {
      await storeApi.updateStaffStatus(id, target.status !== 'active')
      await refreshAll()
      return { ok: true, message: target.status === 'active' ? '已停用' : '已启用' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  async function setOnDuty(id: string): Promise<{ ok: boolean; message: string }> {
    const target = staff.value.find((s) => s.id === id)
    try {
      await storeApi.setOnDuty(id)
      await refreshAll()
      return { ok: true, message: `已设 ${target?.name ?? ''} 为当班收银员，新班次已开始` }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  // ---------- 终端设备（店长可登记/维护本店设备，店员只读） ----------
  async function addDevice(input: { name: string; type: DeviceType; code: string }): Promise<{ ok: boolean; message: string }> {
    try {
      await storeApi.createDevice(input)
      devices.value = await storeApi.devices()
      return { ok: true, message: '设备已登记并置为在线' }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  async function toggleDeviceOnline(id: string): Promise<{ ok: boolean; message: string }> {
    try {
      const updated = await storeApi.toggleDevice(id)
      devices.value = await storeApi.devices()
      await refreshAll()
      return { ok: true, message: updated.online ? `「${updated.name}」已设为在线` : `「${updated.name}」已设为离线` }
    } catch (e) {
      return { ok: false, message: errMsg(e) }
    }
  }

  return {
    products, soldOut, orders, members, memberLogs, staff, devices, shifts,
    currentShift, shiftOrders, shiftSummary, dailySummaries, loading,
    level, isManager, isOnDuty, currentStaff,
    refreshAll, refreshShift, loadMemberLogs, reset,
    createOrder, simulatePay, addProduct, toggleSoldOut, refundOrder,
    addMember, rechargeMember, updateMemberLevel, deleteMember,
    confirmShift,
    toggleStaff, setOnDuty,
    addDevice, toggleDeviceOnline,
  }
})
