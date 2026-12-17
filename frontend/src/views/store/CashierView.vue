<template>
  <div class="cashier">
    <div class="sv-head">
      <div>
        <h2 class="sv-title">工作台 · 收银台</h2>
        <p class="sv-sub">点单、识别会员自动打折、选择支付方式并开具收款凭证</p>
      </div>
      <div class="sv-actions">
        <span v-if="terminal.soldOut" class="sv-tag danger">本店今日售罄</span>
        <button
          v-if="terminal.isManager"
          class="sv-btn"
          :class="{ danger: terminal.soldOut }"
          @click="onToggleSoldOut"
        >{{ terminal.soldOut ? '取消售罄标记' : '标记本店今日售罄' }}</button>
      </div>
    </div>

    <div v-if="!terminal.isManager" class="sv-notice">
      <span class="nt-tag">店员</span>
      可正常点单收银；「本店今日售罄」仅店长可标记。
    </div>
    <div v-if="!terminal.currentShift.cashierId" class="sv-notice">
      <span class="nt-tag">未开班</span>
      当前未开班，请店长在「本店店员」中指定当班收银员后再收款。
    </div>
    <div v-else-if="!terminal.isOnDuty" class="sv-notice">
      <span class="nt-tag">非当班</span>
      当前当班收银员为 {{ terminal.currentShift.cashierName }}，仅本人可开单收款。
    </div>

    <div class="cashier-grid">
      <!-- 商品区 -->
      <section class="paper-card sv-panel product-panel">
        <div class="sv-panel-title">
          <span>选择商品 <small>点击加入订单</small></span>
          <button v-if="terminal.isManager" class="sv-btn sm" @click="openAddProduct">＋ 添加商品</button>
        </div>
        <div class="products">
          <div
            v-for="p in terminal.products"
            :key="p.name"
            class="product"
            @click="add(p)"
          >
            <div class="drink" :style="{ background: p.color }">
              <span class="cup" /><span class="straw" />
            </div>
            <span class="product-name">{{ p.name }}</span>
            <span class="product-price">¥{{ fen(p.price) }}</span>
            <span v-if="countOf(p.name)" class="badge">{{ countOf(p.name) }}</span>
          </div>
        </div>
      </section>

      <!-- 订单区 -->
      <section class="paper-card sv-panel order-panel">
        <div class="sv-panel-title">当前订单 <small>{{ terminal.currentShift.cashierId ? `${terminal.currentShift.cashierName} 当班` : '未开班' }}</small></div>

        <div v-if="cart.length" class="cart-list">
          <div v-for="line in cart" :key="line.name" class="cart-line">
            <span class="cart-name">{{ line.name }}</span>
            <div class="stepper">
              <button aria-label="减少" @click="minus(line.name)">−</button>
              <span>{{ line.qty }}</span>
              <button aria-label="增加" @click="add(line.product)">+</button>
            </div>
            <span class="cart-amount">¥{{ fen(line.product.price * line.qty) }}</span>
          </div>
        </div>
        <div v-else class="cart-empty">点击左侧商品加入订单</div>

        <!-- 会员识别 -->
        <div class="member-box">
          <div class="box-label">识别会员 <small>自动按等级打折</small></div>
          <div class="member-search">
            <input
              v-model="memberPhone"
              class="sv-input"
              placeholder="输入手机号搜索会员"
              @keyup.enter="searchMember"
            />
            <button class="sv-btn" @click="searchMember">识别</button>
          </div>
          <div v-if="memberHint" class="sv-error" style="margin: 8px 0 0">{{ memberHint }}</div>
          <div v-if="member" class="member-card">
            <div class="member-info">
              <strong>{{ member.name }}</strong>
              <span class="sv-tag info">{{ member.level }} · {{ memberLevelConfig[member.level].label }}</span>
            </div>
            <div class="member-meta">
              储值余额 ¥{{ fen(member.balance) }} · {{ member.phone }}
            </div>
            <button class="sv-btn sm ghost" @click="clearMember">取消识别</button>
          </div>
        </div>

        <!-- 支付方式 -->
        <div class="pay-methods">
          <div class="box-label">支付方式</div>
          <div class="method-row">
            <button
              v-for="m in methods"
              :key="m.key"
              class="method"
              :class="{ active: payMethod === m.key }"
              :disabled="m.key === 'balance' && !member"
              @click="payMethod = m.key"
            >
              <span class="method-icon">{{ m.icon }}</span>{{ m.label }}
            </button>
          </div>
        </div>

        <!-- 金额汇总 -->
        <div class="amount-box">
          <div class="amount-line"><span>原价合计</span><span>¥{{ fen(subtotal) }}</span></div>
          <div v-if="discount > 0" class="amount-line off">
            <span>会员优惠（{{ memberLevelConfig[member!.level].label }}）</span>
            <span>− ¥{{ fen(discount) }}</span>
          </div>
          <div class="amount-total"><span>应收</span><strong>¥{{ fen(total) }}</strong></div>
        </div>

        <button class="pay-btn" :disabled="!cart.length || terminal.soldOut || !terminal.isOnDuty" @click="submitOrder">
          {{ !terminal.currentShift.cashierId ? '未开班，暂不可收款' : !terminal.isOnDuty ? '仅当班收银员可收款' : terminal.soldOut ? '本店今日已售罄' : '确认收款' }}
        </button>
      </section>
    </div>

    <!-- 模拟支付（不接真实渠道，结果落库） -->
    <StoreModal v-model="payVisible" title="模拟支付">
      <template v-if="lastOrder">
        <div class="pay-sim">
          <div class="pay-sim-qr" aria-hidden="true"><span>禾</span></div>
          <div class="pay-sim-info">
            <div class="pay-sim-label">应收金额</div>
            <div class="pay-sim-amount">¥{{ fen(lastOrder.amount) }}</div>
            <dl class="sv-detail" style="grid-template-columns: 72px 1fr; margin: 10px 0 0">
              <dt>订单号</dt><dd class="mono">{{ lastOrder.orderNo }}</dd>
              <dt>支付方式</dt><dd>{{ payMethodNames[lastOrder.method] }}</dd>
              <dt>会员</dt><dd>{{ lastOrder.memberName ?? '散客' }}</dd>
            </dl>
          </div>
        </div>
        <p class="sv-hint">
          演示环境不接真实支付渠道：订单已先生成待支付单（payments.PENDING），点击下方按钮模拟渠道回调结果；
          成功会更新订单为已支付并记入本店流水，失败则关闭订单（可重新发起收款）。
        </p>
      </template>
      <template #footer>
        <button class="sv-btn" :disabled="paying" @click="onSimulatePay(false)">模拟支付失败</button>
        <button class="sv-btn primary" :disabled="paying" @click="onSimulatePay(true)">
          {{ paying ? '支付处理中…' : '模拟支付成功' }}
        </button>
      </template>
    </StoreModal>

    <!-- 收款凭证 -->
    <StoreModal v-model="receiptVisible" title="收款凭证">
      <div v-if="lastOrder" class="receipt">
        <span class="receipt-seal seal" :class="{ stamped }">收讫</span>
        <p class="receipt-shop">青禾支付云 · {{ getSession()?.storeName || '门店' }}</p>
        <p class="receipt-amount">¥{{ fen(lastOrder.amount) }}</p>
        <div class="receipt-divider">· · · · · · · ·</div>
        <div class="receipt-row"><span>订单号</span><span>{{ lastOrder.orderNo }}</span></div>
        <div class="receipt-row"><span>支付方式</span><span>{{ payMethodNames[lastOrder.method] }}</span></div>
        <div v-if="lastOrder.memberName" class="receipt-row"><span>会员</span><span>{{ lastOrder.memberName }}</span></div>
        <div class="receipt-row"><span>收银员</span><span>{{ lastOrder.cashierName }}</span></div>
        <div class="receipt-row"><span>时间</span><span>{{ lastOrder.createdAt }}</span></div>
        <div class="receipt-divider">· · · · · · · ·</div>
        <p v-for="line in lastOrder.items" :key="line.name" class="receipt-line">
          <span>{{ line.name }} ×{{ line.qty }}</span>
          <span>¥{{ fen(line.price * line.qty) }}</span>
        </p>
        <div v-if="lastOrder.discount > 0" class="receipt-line off">
          <span>会员优惠</span><span>− ¥{{ fen(lastOrder.discount) }}</span>
        </div>
        <small>本凭证为收款凭证 · 已记入本店流水</small>
      </div>
      <template #footer>
        <button class="sv-btn" @click="receiptVisible = false">关闭</button>
        <button class="sv-btn primary" @click="receiptVisible = false">完成</button>
      </template>
    </StoreModal>

    <!-- 添加商品（仅店长） -->
    <StoreModal v-model="productVisible" title="添加商品">
      <div class="sv-form-row">
        <label>商品名称</label>
        <input v-model="productForm.name" class="sv-input" placeholder="如 桂花酒酿" maxlength="64" />
      </div>
      <div class="sv-form-row">
        <label>单价（元）</label>
        <input v-model.number="productForm.priceYuan" class="sv-input" type="number" min="0.01" step="0.01" placeholder="例如 18" />
      </div>
      <div class="sv-form-row">
        <label>商品色块</label>
        <div class="color-row">
          <button
            v-for="c in presetColors"
            :key="c"
            type="button"
            class="color-dot"
            :class="{ active: productForm.color === c }"
            :style="{ background: c }"
            :aria-label="`色块 ${c}`"
            @click="productForm.color = c"
          />
        </div>
      </div>
      <p v-if="productError" class="sv-error">{{ productError }}</p>
      <p class="sv-hint">新商品添加后立即上架，所有店员在收银台可见；商品名称本店唯一。</p>
      <template #footer>
        <button class="sv-btn" @click="productVisible = false">取消</button>
        <button class="sv-btn primary" :disabled="productSubmitting" @click="onAddProduct">
          {{ productSubmitting ? '添加中…' : '确认添加' }}
        </button>
      </template>
    </StoreModal>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'
import StoreModal from '@/components/store/StoreModal.vue'
import { toast } from '@/composables/useToast'
import { getSession } from '@/api/auth'
import { useStoreTerminal } from '@/stores/storeTerminal'
import { memberLevelConfig, payMethodNames, type PayMethod, type StoreMember, type StoreOrder, type StoreProduct } from '@/types/store'

const terminal = useStoreTerminal()

const fen = (v: number) => (v / 100).toFixed(2)

interface CartLine { name: string; product: StoreProduct; qty: number }
const cart = ref<CartLine[]>([])
const memberPhone = ref('')
const memberHint = ref('')
const member = ref<StoreMember | null>(null)
const payMethod = ref<PayMethod>('scan')
const receiptVisible = ref(false)
const stamped = ref(false)
const lastOrder = ref<StoreOrder | null>(null)
const payVisible = ref(false)
const paying = ref(false)
const pendingPaymentId = ref('')

// 添加商品（店长）
const presetColors = ['#cfe0c3', '#e2cfb8', '#f2d9a8', '#e8dda6', '#d8d2b0', '#e6dcc8']
const productVisible = ref(false)
const productSubmitting = ref(false)
const productError = ref('')
const productForm = ref({ name: '', priceYuan: 18, color: presetColors[0] })

function openAddProduct() {
  if (!terminal.isManager) { toast('仅店长可添加商品', true); return }
  productForm.value = { name: '', priceYuan: 18, color: presetColors[0] }
  productError.value = ''
  productVisible.value = true
}

async function onAddProduct() {
  if (productSubmitting.value) return
  const name = productForm.value.name.trim()
  const price = Math.round(Number(productForm.value.priceYuan) * 100)
  if (!name) { productError.value = '请填写商品名称'; return }
  if (!Number.isFinite(price) || price <= 0) { productError.value = '请输入正确的单价'; return }
  productSubmitting.value = true
  try {
    const r = await terminal.addProduct({ name, price, color: productForm.value.color })
    if (!r.ok) { productError.value = r.message; return }
    productVisible.value = false
    toast(r.message)
  } finally {
    productSubmitting.value = false
  }
}

const methods = [
  { key: 'scan' as const, label: '扫码支付', icon: '▦' },
  { key: 'card' as const, label: '银行卡', icon: '▤' },
  { key: 'balance' as const, label: '会员储值', icon: '☺' },
]

function add(product: StoreProduct) {
  const line = cart.value.find((l) => l.name === product.name)
  if (line) line.qty += 1
  else cart.value.push({ name: product.name, product, qty: 1 })
}
function minus(name: string) {
  const line = cart.value.find((l) => l.name === name)
  if (!line) return
  line.qty -= 1
  if (line.qty <= 0) cart.value = cart.value.filter((l) => l.name !== name)
}
const countOf = (name: string) => cart.value.find((l) => l.name === name)?.qty ?? 0

const subtotal = computed(() => cart.value.reduce((s, l) => s + l.product.price * l.qty, 0))
const discount = computed(() =>
  member.value ? Math.round(subtotal.value * (1 - memberLevelConfig[member.value.level].discount)) : 0,
)
const total = computed(() => subtotal.value - discount.value)

function searchMember() {
  memberHint.value = ''
  const key = memberPhone.value.trim()
  if (!key) { memberHint.value = '请输入手机号'; return }
  const found = terminal.members.find((m) => m.phone.includes(key) || m.name.includes(key))
  if (!found) { memberHint.value = '未找到该会员'; member.value = null; return }
  member.value = found
  toast(`已识别会员 ${found.name} · ${memberLevelConfig[found.level].label}`)
}
function clearMember() {
  member.value = null
  memberPhone.value = ''
  if (payMethod.value === 'balance') payMethod.value = 'scan'
}

async function onToggleSoldOut() {
  const r = await terminal.toggleSoldOut()
  toast(r.message, !r.ok)
}

async function submitOrder() {
  if (paying.value) return
  const result = await terminal.createOrder({
    items: cart.value.map((l) => ({ productId: l.product.id, qty: l.qty })),
    method: payMethod.value,
    memberId: member.value?.id,
  })
  if (!result.ok) { toast(result.message, true); return }
  lastOrder.value = result.order ?? null
  pendingPaymentId.value = result.order?.paymentId ?? ''
  if (!pendingPaymentId.value) { toast('支付单创建失败，请重试', true); return }
  payVisible.value = true
}

async function onSimulatePay(success: boolean) {
  if (paying.value || !pendingPaymentId.value) return
  paying.value = true
  try {
    const r = await terminal.simulatePay(pendingPaymentId.value, success)
    if (!r.ok) { toast(r.message, true); return }
    payVisible.value = false
    if (r.paid) {
      if (r.order) lastOrder.value = r.order
      cart.value = []
      clearMember()
      payMethod.value = 'scan'
      stamped.value = false
      receiptVisible.value = true
      await nextTick()
      setTimeout(() => { stamped.value = true }, 260)
      toast('支付成功，已记入本店流水')
    } else {
      lastOrder.value = null
      pendingPaymentId.value = ''
      toast('模拟支付失败，订单已关闭，请重新发起收款', true)
    }
  } finally {
    paying.value = false
  }
}
</script>

<style scoped>
.cashier-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(340px, 0.9fr);
  gap: 14px;
  align-items: start;
}
.product-panel, .order-panel { margin-bottom: 0; }
.products {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}
.product {
  padding: 14px 10px;
  position: relative;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  border: 1px solid var(--line);
  border-radius: 3px;
  background: var(--paper-card);
  transition: transform 0.15s, border-color 0.15s;
}
.product:hover { border-color: var(--cinnabar); }
.product:active { transform: scale(0.97); }
.drink {
  width: 40px;
  height: 50px;
  border-radius: 6px 6px 12px 12px;
  position: relative;
  border: 1px solid rgba(0, 0, 0, 0.08);
}
.cup {
  position: absolute; left: 5px; right: 5px; top: 5px; bottom: 5px;
  border-radius: 4px 4px 9px 9px; background: rgba(255, 255, 255, 0.35);
}
.straw {
  position: absolute; width: 4px; height: 20px; background: var(--cinnabar);
  top: -11px; left: 24px; transform: rotate(12deg); border-radius: 2px;
}
.product-name { font-size: 12px; }
.product-price { color: var(--cinnabar); font-weight: 600; font-size: 13px; }
.badge {
  position: absolute; top: 5px; right: 5px; min-width: 18px; height: 18px;
  padding: 0 4px; border-radius: 9px; background: var(--cinnabar); color: #fff;
  font-size: 11px; display: flex; align-items: center; justify-content: center;
}
.cart-list { display: flex; flex-direction: column; gap: 8px; min-height: 48px; }
.cart-line { display: flex; align-items: center; gap: 8px; font-size: 12px; }
.cart-name { flex: 1; }
.stepper { display: flex; align-items: center; gap: 8px; }
.stepper button {
  width: 22px; height: 22px; border: 1px solid var(--line);
  background: var(--paper-card); border-radius: 3px; cursor: pointer;
  color: var(--ink); font-size: 14px; line-height: 1;
}
.cart-amount { width: 64px; text-align: right; font-variant-numeric: tabular-nums; }
.cart-empty {
  padding: 16px 0; text-align: center; font-size: 12px; color: var(--ink-faint);
  border: 1px dashed var(--line); border-radius: 3px;
}
.box-label {
  font-size: 12px; color: var(--ink-soft); margin: 16px 0 8px;
  display: flex; justify-content: space-between; align-items: center;
}
.box-label small { font-size: 10px; color: var(--ink-faint); }
.member-box, .pay-methods { border-top: 1px dashed var(--line); }
.member-search { display: flex; gap: 8px; }
.member-search .sv-input { flex: 1; min-width: 0; }
.member-card {
  margin-top: 10px; padding: 10px 12px; border: 1px solid var(--line);
  border-radius: 3px; background: rgba(17, 94, 89, 0.04);
  position: relative;
}
.member-info { display: flex; align-items: center; gap: 8px; font-size: 13px; }
.member-meta { font-size: 11px; color: var(--ink-soft); margin: 6px 0 8px; }
.method-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.method {
  display: flex; align-items: center; justify-content: center; gap: 5px;
  height: 38px; font-size: 12px; font-family: inherit; cursor: pointer;
  color: var(--ink-soft); background: var(--paper-card);
  border: 1px solid var(--line-strong); border-radius: 3px;
}
.method:hover:not(:disabled) { border-color: var(--cinnabar); }
.method.active { color: #115e59; border-color: #115e59; background: rgba(17, 94, 89, 0.07); font-weight: 600; }
.method:disabled { opacity: 0.4; cursor: not-allowed; }
.method-icon { font-size: 14px; }
.amount-box {
  margin-top: 16px; padding-top: 12px; border-top: 1px dashed var(--line-strong);
  font-size: 12px;
}
.amount-line, .amount-total { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.amount-line { color: var(--ink-soft); margin-bottom: 6px; }
.amount-line.off { color: var(--success); }
.amount-total { margin-top: 10px; padding-top: 10px; border-top: 1px solid var(--line); }
.amount-total strong { font-size: 24px; color: var(--cinnabar); font-variant-numeric: tabular-nums; }
.pay-btn {
  width: 100%; padding: 12px; margin-top: 14px; background: var(--cinnabar);
  color: #fff; border: none; border-radius: 4px; font-size: 14px;
  cursor: pointer; font-family: inherit;
}
.pay-btn:disabled { background: var(--line-strong); cursor: not-allowed; }
.pay-sim { display: flex; gap: 18px; align-items: center; }
.pay-sim-qr {
  width: 108px; height: 108px; flex-shrink: 0; display: flex; align-items: center; justify-content: center;
  border: 1px dashed var(--cinnabar); border-radius: 4px; background:
    repeating-linear-gradient(45deg, rgba(168, 56, 48, 0.06) 0 6px, transparent 6px 12px);
}
.pay-sim-qr span {
  width: 34px; height: 34px; display: flex; align-items: center; justify-content: center;
  font-family: var(--font-serif); font-size: 16px; color: #fff; background: var(--cinnabar); border-radius: 3px;
}
.pay-sim-info { min-width: 0; }
.pay-sim-label { font-size: 12px; color: var(--ink-soft); }
.pay-sim-amount { font-family: var(--font-serif); font-size: 30px; color: var(--cinnabar); line-height: 1.25; }
.pay-sim-info .mono { word-break: break-all; }
.color-row { display: flex; gap: 8px; flex-wrap: wrap; }
.color-dot {
  width: 28px; height: 28px; border-radius: 50%;
  border: 2px solid transparent; cursor: pointer; padding: 0;
  box-shadow: inset 0 0 0 1px var(--line-strong);
}
.color-dot.active { border-color: var(--cinnabar); }
.receipt { text-align: center; padding: 6px 0; font-family: var(--font-serif); }
.receipt-seal {
  width: 54px; height: 54px; font-size: 15px; margin: 0 auto 14px;
  border-radius: 50%; opacity: 0; transform: scale(2) rotate(-20deg);
  transition: opacity 0.25s, transform 0.25s cubic-bezier(0.2, 1.4, 0.4, 1);
}
.receipt-seal.stamped { opacity: 1; transform: scale(1) rotate(-8deg); }
.receipt-shop { font-size: 13px; color: var(--ink-soft); margin: 4px 0; }
.receipt-amount { font-size: 30px; color: var(--cinnabar); margin: 8px 0; }
.receipt-divider { color: var(--ink-faint); font-size: 11px; letter-spacing: 2px; margin: 10px 0; }
.receipt-row, .receipt-line {
  display: flex; justify-content: space-between; font-size: 12px; margin: 5px 0;
}
.receipt-row span:first-child { color: var(--ink-soft); }
.receipt-line.off { color: var(--success); }
.receipt small { display: block; margin-top: 14px; color: var(--ink-faint); font-family: var(--font-sans); }
@media (max-width: 1100px) {
  .cashier-grid { grid-template-columns: 1fr; }
  .products { grid-template-columns: repeat(4, 1fr); }
}
</style>
