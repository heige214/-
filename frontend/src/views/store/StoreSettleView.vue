<template>
  <div>
    <div class="sv-head">
      <div>
        <h2 class="sv-title">交接班与日结</h2>
        <p class="sv-sub">汇总当班实收、退款与差异，由店长确认交班并保留日结历史</p>
      </div>
      <div class="sv-actions">
        <button class="sv-btn primary" :disabled="!terminal.isManager" :title="terminal.isManager ? '' : '仅店长可确认交班'" @click="openConfirm">确认交班</button>
      </div>
    </div>

    <div v-if="!terminal.isManager" class="sv-notice">
      <span class="nt-tag">店员</span>
      可查看当班汇总与日结历史，确认交班仅店长可操作。
    </div>

    <div class="sv-notice" style="background: rgba(17, 94, 89, 0.06)">
      <span class="nt-tag" style="color: #115e59; border-color: #115e59">当班</span>
      收银员 {{ terminal.currentShift.cashierName }} · 开班时间 {{ terminal.currentShift.startedAt }}
    </div>

    <div class="sv-kpis">
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">当班订单数</div>
        <div class="sv-kpi-value">{{ terminal.shiftSummary.orders }}</div>
        <div class="sv-kpi-hint">含已退款订单</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">当班实收</div>
        <div class="sv-kpi-value ok">¥{{ fen(terminal.shiftSummary.received) }}</div>
        <div class="sv-kpi-hint">已支付订单金额合计</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">当班退款</div>
        <div class="sv-kpi-value em">¥{{ fen(terminal.shiftSummary.refund) }}</div>
        <div class="sv-kpi-hint">已退款订单金额合计</div>
      </div>
      <div class="paper-card sv-kpi">
        <div class="sv-kpi-label">系统净额</div>
        <div class="sv-kpi-value">¥{{ fen(net) }}</div>
        <div class="sv-kpi-hint">实收 − 退款，交班实点比对基准</div>
      </div>
    </div>

    <div class="paper-card sv-panel">
      <div class="sv-panel-title">当班订单明细 <small>共 {{ terminal.shiftOrders.length }} 笔</small></div>
      <div class="sv-table-wrap">
        <table class="sv-table">
          <thead><tr><th>订单号</th><th>时间</th><th>支付方式</th><th>实收</th><th>状态</th><th>收银员</th></tr></thead>
          <tbody>
            <tr v-for="o in terminal.shiftOrders" :key="o.id">
              <td class="mono">{{ o.orderNo }}</td>
              <td class="muted num">{{ o.createdAt.slice(5) }}</td>
              <td>{{ payMethodNames[o.method] }}</td>
              <td class="num strong">¥{{ fen(o.amount) }}</td>
              <td><span class="sv-tag" :class="o.status === 'paid' ? 'ok' : 'danger'">{{ o.status === 'paid' ? '已支付' : '已退款' }}</span></td>
              <td>{{ o.cashierName }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="!terminal.shiftOrders.length" class="sv-empty">本班暂无订单</div>
    </div>

    <div class="paper-card sv-panel">
      <div class="sv-panel-title">日结历史 <small>最近 {{ terminal.shifts.length }} 次交班</small></div>
      <div class="sv-table-wrap">
        <table class="sv-table">
          <thead>
            <tr><th>日期</th><th>当班收银员</th><th>订单数</th><th>实收</th><th>退款</th><th>实点金额</th><th>差异</th><th>确认人</th><th>确认时间</th></tr>
          </thead>
          <tbody>
            <tr v-for="s in terminal.shifts" :key="s.id">
              <td class="num">{{ s.date }}</td>
              <td>{{ s.cashierName }}</td>
              <td class="num">{{ s.orders }}</td>
              <td class="num">¥{{ fen(s.received) }}</td>
              <td class="num">¥{{ fen(s.refund) }}</td>
              <td class="num">¥{{ fen(s.counted) }}</td>
              <td class="num" :class="s.difference === 0 ? '' : 'em strong'">
                {{ s.difference === 0 ? '平' : `${s.difference > 0 ? '+' : '−'}¥${fen(Math.abs(s.difference))}` }}
              </td>
              <td>{{ s.confirmedBy }}</td>
              <td class="muted num">{{ s.confirmedAt.slice(5) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="!terminal.shifts.length" class="sv-empty">暂无日结记录</div>
    </div>

    <StoreModal v-model="confirmVisible" title="确认交班 · 日结">
      <dl class="sv-detail">
        <dt>当班收银员</dt><dd>{{ terminal.currentShift.cashierName }}</dd>
        <dt>当班订单数</dt><dd>{{ terminal.shiftSummary.orders }} 笔</dd>
        <dt>当班实收</dt><dd>¥{{ fen(terminal.shiftSummary.received) }}</dd>
        <dt>当班退款</dt><dd>¥{{ fen(terminal.shiftSummary.refund) }}</dd>
        <dt>系统净额</dt><dd class="strong">¥{{ fen(net) }}</dd>
      </dl>
      <div class="sv-form-row">
        <label>实点金额（元）</label>
        <input v-model.number="countedYuan" class="sv-input" type="number" step="0.01" />
      </div>
      <p class="sv-hint">
        差异 = 实点金额 − 系统净额，当前为
        <strong :style="{ color: diff === 0 ? 'var(--success)' : 'var(--cinnabar)' }">
          {{ diff === 0 ? '平账' : `${diff > 0 ? '+' : '−'}¥${fen(Math.abs(diff))}` }}
        </strong>
        。确认后归档为日结记录并开启新班次。
      </p>
      <p v-if="formError" class="sv-error">{{ formError }}</p>
      <template #footer>
        <button class="sv-btn" @click="confirmVisible = false">取消</button>
        <button class="sv-btn primary" @click="onConfirm">确认交班</button>
      </template>
    </StoreModal>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import StoreModal from '@/components/store/StoreModal.vue'
import { toast } from '@/composables/useToast'
import { useStoreTerminal } from '@/stores/storeTerminal'
import { payMethodNames } from '@/types/store'

const terminal = useStoreTerminal()
const fen = (v: number) => (v / 100).toFixed(2)
const net = computed(() => terminal.shiftSummary.received - terminal.shiftSummary.refund)

const confirmVisible = ref(false)
const countedYuan = ref(0)
const formError = ref('')
const countedFen = computed(() => Math.round(Number(countedYuan.value) * 100))
const diff = computed(() => countedFen.value - net.value)

function openConfirm() {
  if (!terminal.isManager) { toast('仅店长可确认交班', true); return }
  countedYuan.value = net.value / 100
  formError.value = ''
  confirmVisible.value = true
}
function onConfirm() {
  const r = terminal.confirmShift(countedFen.value)
  if (!r.ok) { formError.value = r.message; return }
  confirmVisible.value = false
  toast(r.message)
}
</script>
