<template>
  <div>
    <div class="sv-head">
      <div>
        <h2 class="sv-title">本店流水</h2>
        <p class="sv-sub">查看本店订单、按条件筛选、订单详情与退款处理</p>
      </div>
      <div class="sv-actions">
        <span class="sv-tag info">共 {{ filtered.length }} 笔</span>
      </div>
    </div>

    <div class="sv-kpis">
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">筛选订单数</div>
        <div class="sv-kpi-value">{{ filtered.length }}</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">实收合计</div>
        <div class="sv-kpi-value ok">¥{{ fen(paidTotal) }}</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">退款合计</div>
        <div class="sv-kpi-value em">¥{{ fen(refundTotal) }}</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">净收</div>
        <div class="sv-kpi-value">¥{{ fen(paidTotal - refundTotal) }}</div>
      </div>
    </div>

    <div class="sv-filters">
      <label class="sv-field">
        <span>订单号 / 会员</span>
        <input v-model="keyword" class="sv-input" placeholder="输入关键词" />
      </label>
      <label class="sv-field">
        <span>订单状态</span>
        <select v-model="status" class="sv-select">
          <option value="">全部</option>
          <option value="paid">已支付</option>
          <option value="refunded">已退款</option>
        </select>
      </label>
      <label class="sv-field">
        <span>支付方式</span>
        <select v-model="method" class="sv-select">
          <option value="">全部</option>
          <option value="scan">扫码支付</option>
          <option value="card">银行卡</option>
          <option value="balance">会员储值</option>
        </select>
      </label>
      <label class="sv-field">
        <span>收银员</span>
        <select v-model="cashier" class="sv-select">
          <option value="">全部</option>
          <option v-for="name in cashierNames" :key="name" :value="name">{{ name }}</option>
        </select>
      </label>
      <button class="sv-btn ghost" @click="resetFilters">重置</button>
    </div>

    <div class="paper-card sv-panel">
      <div class="sv-table-wrap">
        <table class="sv-table">
          <thead>
            <tr>
              <th>订单号</th><th>时间</th><th>商品</th><th>会员</th>
              <th>支付方式</th><th>优惠</th><th>实收</th><th>状态</th><th>收银员</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="o in filtered" :key="o.id">
              <td class="mono">{{ o.orderNo }}</td>
              <td class="muted num">{{ o.createdAt.slice(5) }}</td>
              <td>{{ o.items.map(i => `${i.name}×${i.qty}`).join('、') }}</td>
              <td>{{ o.memberName ?? '—' }}</td>
              <td>{{ payMethodNames[o.method] }}</td>
              <td class="num">{{ o.discount ? `−¥${fen(o.discount)}` : '—' }}</td>
              <td class="num strong">¥{{ fen(o.amount) }}</td>
              <td><span class="sv-tag" :class="statusClass(o)">{{ statusText(o) }}</span></td>
              <td>{{ o.cashierName }}</td>
              <td>
                <div class="row-actions">
                  <button class="sv-btn sm" @click="openDetail(o)">详情</button>
                  <button
                    v-if="o.status === 'paid' && o.refundStatus !== 'PENDING'"
                    class="sv-btn sm danger"
                    :disabled="!terminal.isManager"
                    :title="terminal.isManager ? '退款' : '仅店长可退款'"
                    @click="onRefund(o)"
                  >退款</button>
                  <span v-else-if="o.refundStatus === 'PENDING'" class="sv-tag info">待复核</span>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="!filtered.length" class="sv-empty">没有符合条件的订单</div>
    </div>

    <StoreModal v-model="detailVisible" title="订单详情" wide>
      <template v-if="detail">
        <dl class="sv-detail">
          <dt>订单号</dt><dd class="mono">{{ detail.orderNo }}</dd>
          <dt>下单时间</dt><dd>{{ detail.createdAt }}</dd>
          <dt>状态</dt><dd><span class="sv-tag" :class="statusClass(detail)">{{ statusText(detail) }}</span></dd>
          <dt>支付方式</dt><dd>{{ payMethodNames[detail.method] }}</dd>
          <dt>会员</dt><dd>{{ detail.memberName ?? '散客' }}</dd>
          <dt>收银员</dt><dd>{{ detail.cashierName }}</dd>
          <dt v-if="detail.refundStatus === 'PENDING'">退款</dt><dd v-if="detail.refundStatus === 'PENDING'">已提交复核，尚未退款</dd>
          <dt v-if="detail.refundAt">退款时间</dt><dd v-if="detail.refundAt">{{ detail.refundAt }} · {{ detail.refundBy }}</dd>
        </dl>
        <div class="sv-divider" />
        <div class="sv-panel-title">商品明细</div>
        <table class="sv-table">
          <thead><tr><th>商品</th><th>单价</th><th>数量</th><th>小计</th></tr></thead>
          <tbody>
            <tr v-for="i in detail.items" :key="i.name">
              <td>{{ i.name }}</td><td class="num">¥{{ fen(i.price) }}</td>
              <td class="num">{{ i.qty }}</td><td class="num">¥{{ fen(i.price * i.qty) }}</td>
            </tr>
          </tbody>
        </table>
        <div class="sv-divider" />
        <dl class="sv-detail">
          <dt>原价合计</dt><dd>¥{{ fen(detail.subtotal) }}</dd>
          <dt>会员优惠</dt><dd>− ¥{{ fen(detail.discount) }}</dd>
          <dt>实收金额</dt><dd class="em strong">¥{{ fen(detail.amount) }}</dd>
        </dl>
      </template>
      <template #footer>
        <button class="sv-btn" @click="detailVisible = false">关闭</button>
        <button
          v-if="detail && detail.status === 'paid' && detail.refundStatus !== 'PENDING'"
          class="sv-btn danger"
          :disabled="!terminal.isManager"
          @click="onRefund(detail)"
        >确认退款</button>
      </template>
    </StoreModal>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import StoreModal from '@/components/store/StoreModal.vue'
import { toast } from '@/composables/useToast'
import { useStoreTerminal } from '@/stores/storeTerminal'
import { payMethodNames, type PayMethod, type StoreOrder } from '@/types/store'

const terminal = useStoreTerminal()
const fen = (v: number) => (v / 100).toFixed(2)

const keyword = ref('')
const status = ref('')
const method = ref<PayMethod | ''>('')
const cashier = ref('')
const detailVisible = ref(false)
const detail = ref<StoreOrder | null>(null)

const cashierNames = computed(() => [...new Set(terminal.orders.map((o) => o.cashierName))])

const filtered = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  return terminal.orders.filter((o) =>
    (!k || o.orderNo.toLowerCase().includes(k) || (o.memberName ?? '').includes(k)) &&
    (!status.value || o.status === status.value) &&
    (!method.value || o.method === method.value) &&
    (!cashier.value || o.cashierName === cashier.value),
  )
})
const paidTotal = computed(() => filtered.value.filter((o) => o.status === 'paid').reduce((s, o) => s + o.amount, 0))
const refundTotal = computed(() => filtered.value.filter((o) => o.status === 'refunded').reduce((s, o) => s + o.amount, 0))

function resetFilters() {
  keyword.value = ''; status.value = ''; method.value = ''; cashier.value = ''
}
function openDetail(o: StoreOrder) { detail.value = o; detailVisible.value = true }
function statusText(o: StoreOrder) {
  if (o.refundStatus === 'PENDING') return '待复核'
  return o.status === 'paid' ? '已支付' : '已退款'
}
function statusClass(o: StoreOrder) {
  if (o.refundStatus === 'PENDING') return 'info'
  return o.status === 'paid' ? 'ok' : 'danger'
}

async function onRefund(o: StoreOrder) {
  const r = await terminal.refundOrder(o.id)
  toast(r.message, !r.ok)
  if (r.ok) detailVisible.value = false
}
</script>
