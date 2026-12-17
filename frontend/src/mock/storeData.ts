import type {
  CurrentShift,
  MemberLog,
  ShiftRecord,
  StoreDevice,
  StoreMember,
  StoreOrder,
  StoreProduct,
  StoreStaff,
  StoreStateSnapshot,
} from '@/types/store'

const pad = (n: number) => String(n).padStart(2, '0')

function dateStr(offsetDays = 0): string {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function timeStr(hours = 0, minutes = 0): string {
  const d = new Date()
  d.setHours(d.getHours() - hours, d.getMinutes() - minutes)
  return `${dateStr()} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

export const storeProducts: StoreProduct[] = [
  { id: 'p1', name: '茉莉奶绿', price: 1800, color: '#cfe0c3' },
  { id: 'p2', name: '乌龙拿铁', price: 2200, color: '#e2cfb8' },
  { id: 'p3', name: '杨枝甘露', price: 2600, color: '#f2d9a8' },
  { id: 'p4', name: '柠檬红茶', price: 1600, color: '#e8dda6' },
  { id: 'p5', name: '桂花乌龙', price: 2000, color: '#d8d2b0' },
  { id: 'p6', name: '生椰拿铁', price: 2400, color: '#e6dcc8' },
]

let seq = 100
export function nextOrderNo(): string {
  seq += 1
  return `QH${dateStr().replace(/-/g, '')}${seq}`
}

export function newId(prefix: string): string {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`
}

const t = timeStr

const seedOrders: StoreOrder[] = [
  {
    id: 'o1', orderNo: 'QH202612150001',
    items: [{ name: '茉莉奶绿', price: 1800, qty: 2 }],
    subtotal: 3600, discount: 0, amount: 3600, method: 'scan',
    status: 'paid', cashierId: 'st2', cashierName: '小李', createdAt: t(0, 8),
  },
  {
    id: 'o2', orderNo: 'QH202612150002',
    items: [{ name: '杨枝甘露', price: 2600, qty: 1 }, { name: '柠檬红茶', price: 1600, qty: 1 }],
    subtotal: 4200, discount: 210, amount: 3990, method: 'balance',
    memberId: 'm1', memberName: '陈女士',
    status: 'paid', cashierId: 'st2', cashierName: '小李', createdAt: t(0, 21),
  },
  {
    id: 'o3', orderNo: 'QH202612150003',
    items: [{ name: '乌龙拿铁', price: 2200, qty: 1 }],
    subtotal: 2200, discount: 0, amount: 2200, method: 'card',
    status: 'paid', cashierId: 'st1', cashierName: '王店长', createdAt: t(0, 35),
  },
  {
    id: 'o4', orderNo: 'QH202612150004',
    items: [{ name: '生椰拿铁', price: 2400, qty: 2 }],
    subtotal: 4800, discount: 480, amount: 4320, method: 'scan',
    memberId: 'm2', memberName: '林先生',
    status: 'refunded', cashierId: 'st2', cashierName: '小李', createdAt: t(1, 5),
    refundAt: t(0, 48), refundBy: '王店长',
  },
  {
    id: 'o5', orderNo: 'QH202612150005',
    items: [{ name: '桂花乌龙', price: 2000, qty: 1 }, { name: '茉莉奶绿', price: 1800, qty: 1 }],
    subtotal: 3800, discount: 0, amount: 3800, method: 'scan',
    status: 'paid', cashierId: 'st2', cashierName: '小李', createdAt: t(1, 22),
  },
  {
    id: 'o6', orderNo: 'QH202612150006',
    items: [{ name: '杨枝甘露', price: 2600, qty: 1 }],
    subtotal: 2600, discount: 260, amount: 2340, method: 'balance',
    memberId: 'm3', memberName: '周小姐',
    status: 'paid', cashierId: 'st1', cashierName: '王店长', createdAt: t(2, 3),
  },
  {
    id: 'o7', orderNo: 'QH202612140009',
    items: [{ name: '柠檬红茶', price: 1600, qty: 2 }],
    subtotal: 3200, discount: 0, amount: 3200, method: 'card',
    status: 'paid', cashierId: 'st3', cashierName: '小赵', createdAt: `${dateStr(-1)} 17:42:10`,
  },
  {
    id: 'o8', orderNo: 'QH202612140010',
    items: [{ name: '生椰拿铁', price: 2400, qty: 1 }],
    subtotal: 2400, discount: 120, amount: 2280, method: 'scan',
    memberId: 'm1', memberName: '陈女士',
    status: 'paid', cashierId: 'st2', cashierName: '小李', createdAt: `${dateStr(-1)} 16:05:33`,
  },
]

const seedMembers: StoreMember[] = [
  { id: 'm1', name: '陈女士', phone: '13800001001', level: '银卡', balance: 15800, createdAt: `${dateStr(-120)} 10:12:00` },
  { id: 'm2', name: '林先生', phone: '13800001002', level: '金卡', balance: 32600, createdAt: `${dateStr(-96)} 14:30:00` },
  { id: 'm3', name: '周小姐', phone: '13800001003', level: '普通', balance: 4200, createdAt: `${dateStr(-42)} 09:18:00` },
  { id: 'm4', name: '吴女士', phone: '13800001004', level: '银卡', balance: 8900, createdAt: `${dateStr(-30)} 11:05:00` },
  { id: 'm5', name: '郑先生', phone: '13800001005', level: '普通', balance: 0, createdAt: `${dateStr(-8)} 15:48:00` },
]

const seedLogs: MemberLog[] = [
  { id: 'l1', memberId: 'm1', type: 'recharge', amount: 20000, note: '门店充值 · 扫码', createdAt: t(3, 20) },
  { id: 'l2', memberId: 'm1', type: 'consume', amount: 3990, note: '消费 · QH202612150002', createdAt: t(0, 21) },
  { id: 'l3', memberId: 'm2', type: 'recharge', amount: 50000, note: '门店充值 · 扫码', createdAt: `${dateStr(-10)} 13:22:00` },
  { id: 'l4', memberId: 'm3', type: 'consume', amount: 2340, note: '消费 · QH202612150006', createdAt: t(2, 3) },
  { id: 'l5', memberId: 'm3', type: 'recharge', amount: 10000, note: '门店充值 · 扫码', createdAt: `${dateStr(-14)} 10:08:00` },
  { id: 'l6', memberId: 'm4', type: 'recharge', amount: 10000, note: '门店充值 · 扫码', createdAt: `${dateStr(-20)} 16:40:00` },
]

const seedStaff: StoreStaff[] = [
  { id: 'st1', name: '王店长', phone: '13900001001', level: 'manager', status: 'active', onDuty: false, shift: '早班', createdAt: dateStr(-300) },
  { id: 'st2', name: '小李', phone: '13900001002', level: 'clerk', status: 'active', onDuty: true, shift: '早班', createdAt: dateStr(-180) },
  { id: 'st3', name: '小赵', phone: '13900001003', level: 'clerk', status: 'active', onDuty: false, shift: '晚班', createdAt: dateStr(-90) },
  { id: 'st4', name: '小孙', phone: '13900001004', level: 'clerk', status: 'disabled', onDuty: false, shift: '晚班', createdAt: dateStr(-220) },
]

export const seedDevices: StoreDevice[] = [
  { id: 'd1', name: 'POS 一体机 #1', type: 'POS', code: 'POS-GM-001', online: true, lastActive: t(0, 1) },
  { id: 'd2', name: 'POS 一体机 #2', type: 'POS', code: 'POS-GM-002', online: true, lastActive: t(0, 2) },
  { id: 'd3', name: '吧台扫码盒', type: '收款码', code: 'SCAN-GM-001', online: true, lastActive: t(0, 5) },
  { id: 'd4', name: '小票打印机', type: '打印机', code: 'PRT-GM-001', online: true, lastActive: t(0, 3) },
  { id: 'd5', name: '门口收款立牌', type: '收款码', code: 'QR-GM-002', online: true, lastActive: t(0, 6) },
  { id: 'd6', name: '备用 POS', type: 'POS', code: 'POS-GM-003', online: false, lastActive: t(8, 30) },
]

const seedShifts: ShiftRecord[] = [
  {
    id: 'sh1', date: dateStr(-1), cashierName: '小赵', orders: 42,
    received: 128600, refund: 2200, counted: 126400, difference: 0,
    confirmedBy: '王店长', confirmedAt: `${dateStr(-1)} 22:06:00`,
  },
  {
    id: 'sh2', date: dateStr(-2), cashierName: '小李', orders: 38,
    received: 113200, refund: 0, counted: 113000, difference: -200,
    confirmedBy: '王店长', confirmedAt: `${dateStr(-2)} 21:48:00`,
  },
  {
    id: 'sh3', date: dateStr(-3), cashierName: '王店长', orders: 51,
    received: 154800, refund: 3600, counted: 151200, difference: 0,
    confirmedBy: '王店长', confirmedAt: `${dateStr(-3)} 22:15:00`,
  },
]

const seedShift: CurrentShift = {
  cashierId: 'st2',
  cashierName: '小李',
  startedAt: t(3, 0),
  orderCount: 0,
}

export function createSeedState(): StoreStateSnapshot {
  return {
    orders: structuredClone(seedOrders),
    members: structuredClone(seedMembers),
    memberLogs: structuredClone(seedLogs),
    staff: structuredClone(seedStaff),
    devices: structuredClone(seedDevices),
    shifts: structuredClone(seedShifts),
    currentShift: structuredClone(seedShift),
    soldOut: false,
  }
}
