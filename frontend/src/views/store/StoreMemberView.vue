<template>
  <div>
    <div class="sv-head">
      <div>
        <h2 class="sv-title">本店会员</h2>
        <p class="sv-sub">搜索会员、查看等级与储值余额、新建会员、充值并查看充值与消费记录</p>
      </div>
      <div class="sv-actions">
        <button class="sv-btn primary" @click="openAdd">＋ 快速新建会员</button>
      </div>
    </div>

    <div v-if="!terminal.isManager" class="sv-notice">
      <span class="nt-tag">店员</span>
      可搜索、新建会员并充值、查看记录；不可修改会员等级与折扣，也不可删除会员。
    </div>

    <div class="sv-filters">
      <label class="sv-field">
        <span>姓名 / 手机号</span>
        <input v-model="keyword" class="sv-input" placeholder="输入关键词" />
      </label>
      <label class="sv-field">
        <span>会员等级</span>
        <select v-model="level" class="sv-select">
          <option value="">全部</option>
          <option v-for="lv in levels" :key="lv" :value="lv">{{ lv }}（{{ memberLevelConfig[lv].label }}）</option>
        </select>
      </label>
      <button class="sv-btn ghost" @click="keyword = ''; level = ''">重置</button>
    </div>

    <div class="paper-card sv-panel">
      <div class="sv-table-wrap">
        <table class="sv-table">
          <thead>
            <tr><th>会员</th><th>手机号</th><th>等级</th><th>折扣</th><th>储值余额</th><th>入会时间</th><th>操作</th></tr>
          </thead>
          <tbody>
            <tr v-for="m in filtered" :key="m.id">
              <td class="strong">{{ m.name }}</td>
              <td class="num">{{ m.phone }}</td>
              <td><span class="sv-tag" :class="m.level === '金卡' ? 'warn' : 'info'">{{ m.level }}</span></td>
              <td>{{ memberLevelConfig[m.level].label }}</td>
              <td class="num em strong">¥{{ fen(m.balance) }}</td>
              <td class="muted">{{ m.createdAt.slice(0, 10) }}</td>
              <td>
                <div class="row-actions">
                  <button class="sv-btn sm" @click="openDetail(m)">记录</button>
                  <button class="sv-btn sm primary" @click="openRecharge(m)">充值</button>
                  <button class="sv-btn sm" :disabled="!terminal.isManager" :title="terminal.isManager ? '修改等级' : '仅店长可修改'" @click="openLevel(m)">等级</button>
                  <button class="sv-btn sm danger" :disabled="!terminal.isManager" :title="terminal.isManager ? '删除会员' : '仅店长可删除'" @click="onDelete(m)">删除</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="!filtered.length" class="sv-empty">没有符合条件的会员</div>
    </div>

    <!-- 新建会员 -->
    <StoreModal v-model="addVisible" title="快速新建会员">
      <div class="sv-form-row">
        <label>会员姓名</label>
        <input v-model="addForm.name" class="sv-input" placeholder="请输入姓名" />
      </div>
      <div class="sv-form-row">
        <label>手机号</label>
        <input v-model="addForm.phone" class="sv-input" placeholder="请输入手机号" />
      </div>
      <div class="sv-form-row">
        <label>初始等级（决定折扣）</label>
        <select v-model="addForm.level" class="sv-select">
          <option v-for="lv in levels" :key="lv" :value="lv">{{ lv }} · {{ memberLevelConfig[lv].label }}</option>
        </select>
      </div>
      <p v-if="formError" class="sv-error">{{ formError }}</p>
      <p class="sv-hint">新建会员初始储值余额为 ¥0.00，可在列表中充值。</p>
      <template #footer>
        <button class="sv-btn" @click="addVisible = false">取消</button>
        <button class="sv-btn primary" @click="onAdd">确认新建</button>
      </template>
    </StoreModal>

    <!-- 充值 -->
    <StoreModal v-model="rechargeVisible" title="会员充值">
      <template v-if="target">
        <dl class="sv-detail">
          <dt>会员</dt><dd>{{ target.name }} · {{ target.phone }}</dd>
          <dt>当前余额</dt><dd>¥{{ fen(target.balance) }}</dd>
        </dl>
        <div class="sv-form-row">
          <label>充值金额（元）</label>
          <input v-model.number="rechargeYuan" class="sv-input" type="number" min="1" placeholder="例如 100" />
        </div>
        <div class="sv-filters" style="margin-bottom: 0">
          <button v-for="v in [50, 100, 200, 500]" :key="v" class="sv-btn sm" @click="rechargeYuan = v">¥{{ v }}</button>
        </div>
        <p v-if="formError" class="sv-error" style="margin-top: 12px">{{ formError }}</p>
        <p class="sv-hint">充值后即时到账，并写入会员充值记录。</p>
      </template>
      <template #footer>
        <button class="sv-btn" @click="rechargeVisible = false">取消</button>
        <button class="sv-btn primary" @click="onRecharge">确认充值</button>
      </template>
    </StoreModal>

    <!-- 等级调整 -->
    <StoreModal v-model="levelVisible" title="调整会员等级">
      <template v-if="target">
        <p class="sv-hint" style="margin-top: 0">调整后立即影响收银台的自动折扣计算。</p>
        <div class="sv-form-row">
          <label>{{ target.name }} 的新等级</label>
          <select v-model="newLevel" class="sv-select">
            <option v-for="lv in levels" :key="lv" :value="lv">{{ lv }} · {{ memberLevelConfig[lv].label }}</option>
          </select>
        </div>
      </template>
      <template #footer>
        <button class="sv-btn" @click="levelVisible = false">取消</button>
        <button class="sv-btn primary" @click="onLevel">保存</button>
      </template>
    </StoreModal>

    <!-- 会员记录 -->
    <StoreModal v-model="logVisible" :title="`${target?.name ?? ''} · 充值与消费记录`" wide>
      <template v-if="target">
        <div class="sv-kpis" style="grid-template-columns: repeat(3, 1fr)">
          <div class="paper-card sv-kpi">
            <div class="sv-kpi-label">当前余额</div><div class="sv-kpi-value">¥{{ fen(target.balance) }}</div>
          </div>
          <div class="paper-card sv-kpi">
            <div class="sv-kpi-label">累计充值</div><div class="sv-kpi-value ok">¥{{ fen(totalBy('recharge')) }}</div>
          </div>
          <div class="paper-card sv-kpi">
            <div class="sv-kpi-label">累计消费</div><div class="sv-kpi-value em">¥{{ fen(totalBy('consume')) }}</div>
          </div>
        </div>
        <table class="sv-table">
          <thead><tr><th>时间</th><th>类型</th><th>金额</th><th>说明</th></tr></thead>
          <tbody>
            <tr v-for="l in logs" :key="l.id">
              <td class="muted num">{{ l.createdAt.slice(5) }}</td>
              <td>
                <span class="sv-tag" :class="l.type === 'consume' ? 'info' : 'ok'">
                  {{ l.type === 'recharge' ? '充值' : l.type === 'refund' ? '退款退回' : '消费' }}
                </span>
              </td>
              <td class="num strong" :class="{ em: l.type === 'consume' }">{{ l.type === 'consume' ? '−' : '+' }}¥{{ fen(l.amount) }}</td>
              <td class="muted">{{ l.note }}</td>
            </tr>
          </tbody>
        </table>
        <div v-if="!logs.length" class="sv-empty">该会员暂无充值与消费记录</div>
      </template>
      <template #footer><button class="sv-btn" @click="logVisible = false">关闭</button></template>
    </StoreModal>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import StoreModal from '@/components/store/StoreModal.vue'
import { toast } from '@/composables/useToast'
import { useStoreTerminal } from '@/stores/storeTerminal'
import { memberLevelConfig, type MemberLevel, type StoreMember } from '@/types/store'

const terminal = useStoreTerminal()
const fen = (v: number) => (v / 100).toFixed(2)
const levels: MemberLevel[] = ['普通', '银卡', '金卡']

const keyword = ref('')
const level = ref<MemberLevel | ''>('')
const filtered = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  return terminal.members.filter((m) =>
    (!k || m.name.includes(k) || m.phone.includes(k)) && (!level.value || m.level === level.value),
  )
})

const addVisible = ref(false)
const rechargeVisible = ref(false)
const levelVisible = ref(false)
const logVisible = ref(false)
const target = ref<StoreMember | null>(null)
const formError = ref('')
const addForm = ref<{ name: string; phone: string; level: MemberLevel }>({ name: '', phone: '', level: '普通' })
const rechargeYuan = ref<number>(100)
const newLevel = ref<MemberLevel>('普通')

const logs = computed(() => target.value ? terminal.memberLogs.filter((l) => l.memberId === target.value!.id) : [])
const totalBy = (type: 'recharge' | 'consume') =>
  logs.value.filter((l) => l.type === type).reduce((s, l) => s + l.amount, 0)

function openAdd() {
  addForm.value = { name: '', phone: '', level: '普通' }
  formError.value = ''
  addVisible.value = true
}
async function onAdd() {
  const r = await terminal.addMember(addForm.value)
  if (!r.ok) { formError.value = r.message; return }
  addVisible.value = false
  toast(r.message)
}
function openRecharge(m: StoreMember) {
  target.value = m; rechargeYuan.value = 100; formError.value = ''; rechargeVisible.value = true
}
async function onRecharge() {
  if (!target.value) return
  const r = await terminal.rechargeMember(target.value.id, Math.round(Number(rechargeYuan.value) * 100))
  if (!r.ok) { formError.value = r.message; return }
  rechargeVisible.value = false
  toast(r.message)
}
function openLevel(m: StoreMember) {
  if (!terminal.isManager) { toast('仅店长可修改会员等级与折扣', true); return }
  target.value = m; newLevel.value = m.level; levelVisible.value = true
}
async function onLevel() {
  if (!target.value) return
  const r = await terminal.updateMemberLevel(target.value.id, newLevel.value)
  toast(r.message, !r.ok)
  if (r.ok) levelVisible.value = false
}
async function onDelete(m: StoreMember) {
  if (!terminal.isManager) { toast('仅店长可删除会员', true); return }
  const r = await terminal.deleteMember(m.id)
  toast(r.message, !r.ok)
}
function openDetail(m: StoreMember) {
  target.value = m
  logVisible.value = true
  void terminal.loadMemberLogs(m.id)
}
</script>
