<template>
  <div class="flow-view">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <span class="eyebrow">Business Flows · 13</span>
        <h2>业务流程说明</h2>
        <p>收款 · 分账 · 大额转账 · 对账 — 四条核心闭环</p>
      </div>
      <span class="badge">只读</span>
    </div>

    <!-- 四条核心流程 -->
    <section
      v-for="flow in flows"
      :key="flow.name"
      class="flow-card paper-card"
    >
      <div class="flow-head">
        <span class="flow-index">{{ flow.index }}</span>
        <div class="flow-heading">
          <span class="flow-tag">业务流程</span>
          <h3>{{ flow.name }}</h3>
          <p>{{ flow.subtitle }}</p>
        </div>
      </div>

      <!-- 账本网格步骤区（窄屏横向滑动） -->
      <div class="steps-scroll">
        <div class="steps-grid">
          <template v-for="(step, si) in flow.steps" :key="step.no">
            <div class="step" :class="`tone-${step.tone}`">
              <div class="step-corner">
                <span class="step-no">{{ step.no }}</span>
                <span class="step-icon">{{ step.icon }}</span>
              </div>
              <div class="step-name">{{ step.title }}</div>
              <div class="step-desc">{{ step.desc }}</div>
            </div>
            <div v-if="si < flow.steps.length - 1" class="step-arrow" aria-hidden="true">→</div>
          </template>
        </div>
      </div>
    </section>

    <!-- 闭环关系说明卡 -->
    <section class="loop-card paper-card">
      <div class="loop-head">
        <span class="flow-tag">闭环关系</span>
        <h3>四条流程，一条资金闭环</h3>
      </div>
      <div class="loop-chain">
        <span class="loop-node">企业收款</span><i>→</i>
        <span class="loop-node">平台分账</span><i>→</i>
        <span class="loop-node">每日对账</span><i>→</i>
        <span class="loop-node">大额转账</span><i class="loop-back">↺</i>
      </div>
      <p class="loop-desc">
        收款生成订单，分账实时拆分资金，对账每天核验，大额转账负责对外付款。
        所有记录都保存在<strong>交易中心</strong>、<strong>清结算中心</strong>和<strong>风控预警</strong>中，可以追溯、审计和导出。
      </p>
      <p class="loop-note">正式版将确保文案与系统实际行为一致。</p>
    </section>
  </div>
</template>

<script setup lang="ts">
/** 业务流程说明：只读的流程地图，无数据写入、无接口调用。 */
type StepTone = 'normal' | 'jade' | 'cinnabar'

interface FlowStep {
  no: string
  icon: string
  title: string
  desc: string
  tone: StepTone
}

interface Flow {
  index: string
  name: string
  subtitle: string
  steps: FlowStep[]
}

const flows: Flow[] = [
  {
    index: '①',
    name: '企业收款',
    subtitle: '商户发起收款 → 智能选通道 → 用户付款 → 进入清算队列',
    steps: [
      { no: '01', icon: '▣', title: '门店发起收款', desc: '门店通过 POS 机或扫码生成支付订单', tone: 'normal' },
      { no: '02', icon: '▤', title: '生成订单', desc: '平台分配统一的订单号和流水号', tone: 'normal' },
      { no: '03', icon: '⌁', title: '智能选通道', desc: '根据渠道策略挑出最合适的支付通道', tone: 'normal' },
      { no: '04', icon: '¥', title: '用户付款', desc: '微信、支付宝、云闪付、银行卡等完成支付', tone: 'normal' },
      { no: '05', icon: '✉', title: '接收支付通知', desc: '支付结果异步回传到平台', tone: 'normal' },
      { no: '06', icon: '✓', title: '更新订单状态', desc: '标记已付款，进入分账或结算队列', tone: 'jade' },
    ],
  },
  {
    index: '②',
    name: '平台分账',
    subtitle: '支付成功后按规则拆分资金，失败自动重试，超上限转人工',
    steps: [
      { no: '01', icon: '✓', title: '支付成功', desc: '订单支付完成，触发分账流程', tone: 'normal' },
      { no: '02', icon: '⚖', title: '匹配分账规则', desc: '按业务类型匹配对应的分账规则', tone: 'normal' },
      { no: '03', icon: '▤', title: '生成分账任务', desc: '创建本次分账任务并锁定待分金额', tone: 'normal' },
      { no: '04', icon: '◈', title: '执行资金拆分', desc: '资金分别到达门店、总部和平台佣金账户', tone: 'jade' },
      { no: '05', icon: '↻', title: '失败自动重试', desc: '分账失败时按策略自动重试', tone: 'cinnabar' },
      { no: '06', icon: '☷', title: '转人工处理', desc: '重试超过上限后转由人工处理', tone: 'cinnabar' },
    ],
  },
  {
    index: '③',
    name: '大额转账',
    subtitle: '多级审批 → 银行执行 → 回执归档 → 财务复核',
    steps: [
      { no: '01', icon: '✎', title: '发起付款申请', desc: '提交对外付款申请与用途说明', tone: 'normal' },
      { no: '02', icon: '☰', title: '主管审批', desc: '部门主管一级审批', tone: 'normal' },
      { no: '03', icon: '⚖', title: '财务总监审批', desc: '财务总监复核资金合规', tone: 'normal' },
      { no: '04', icon: '◆', title: 'CFO 审批', desc: 'CFO 最终审批授权', tone: 'normal' },
      { no: '05', icon: '▣', title: '银行执行转账', desc: '审批通过后由银行执行转账', tone: 'jade' },
      { no: '06', icon: '▤', title: '回执归档', desc: '银行返回结果，回执自动归档', tone: 'normal' },
      { no: '07', icon: '✓', title: '财务复核', desc: '财务人员最终复核确认', tone: 'normal' },
    ],
  },
  {
    index: '④',
    name: '对账',
    subtitle: '渠道账单与平台账单逐笔核对，差异标记后人工核销',
    steps: [
      { no: '01', icon: '▦', title: '获取渠道账单', desc: 'T+1 拉取渠道对账账单', tone: 'normal' },
      { no: '02', icon: '▤', title: '获取平台账单', desc: '导出平台侧交易账单', tone: 'normal' },
      { no: '03', icon: '⚖', title: '自动比对', desc: '按订单号、金额和状态逐笔核对', tone: 'normal' },
      { no: '04', icon: '!', title: '标记差异', desc: '长款、短款或手续费不一致被标出', tone: 'cinnabar' },
      { no: '05', icon: '☷', title: '人工核销', desc: '人工核实并处理差异记录', tone: 'cinnabar' },
      { no: '06', icon: '✓', title: '对账完成', desc: '核销完成并生成对账报告', tone: 'jade' },
    ],
  },
]
</script>

<style scoped>
.flow-view {
  --jade: #3f8f78;
  --jade-soft: #e2f0e9;
  --cinnabar-soft: #f7e6e2;
  --teal-soft: #e4eee8;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 页头 */
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
}
.eyebrow {
  display: inline-block;
  font-size: 11px;
  letter-spacing: 1px;
  color: var(--ink-faint);
  margin-bottom: 6px;
}
h2 {
  font-family: var(--font-serif);
  font-size: 22px;
  margin: 0 0 4px;
  font-weight: 500;
}
.page-head p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-soft);
}
.badge {
  font-size: 11px;
  color: var(--cinnabar);
  border: 1px solid var(--line);
  padding: 4px 10px;
  border-radius: 3px;
}

/* 流程卡片 */
.flow-card {
  padding: 20px 22px 24px;
}
.flow-head {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  margin-bottom: 18px;
}
.flow-index {
  font-family: var(--font-serif);
  font-size: 26px;
  line-height: 1;
  color: var(--cinnabar);
  flex: none;
  margin-top: 2px;
}
.flow-tag {
  display: inline-block;
  font-size: 10px;
  letter-spacing: 1px;
  color: var(--ink-faint);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 2px 7px;
  margin-bottom: 6px;
}
.flow-heading h3 {
  font-family: var(--font-serif);
  font-size: 17px;
  font-weight: 500;
  margin: 0 0 3px;
}
.flow-heading p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-soft);
}

/* 账本网格步骤区 */
.steps-scroll {
  overflow-x: auto;
  padding-bottom: 6px;
}
.steps-grid {
  display: flex;
  align-items: stretch;
  gap: 0;
  min-width: max-content;
  padding: 16px 14px;
  border: 1px solid var(--line);
  border-radius: 4px;
  background-color: var(--paper);
  /* 账本网格底纹 */
  background-image:
    repeating-linear-gradient(0deg, transparent 0, transparent 23px, rgba(185, 173, 151, 0.16) 23px, rgba(185, 173, 151, 0.16) 24px),
    repeating-linear-gradient(90deg, transparent 0, transparent 23px, rgba(185, 173, 151, 0.16) 23px, rgba(185, 173, 151, 0.16) 24px);
}
.step {
  position: relative;
  width: 158px;
  flex: none;
  min-height: 116px;
  background: var(--paper-card);
  border: 1px solid var(--line);
  border-top: 3px solid var(--success);
  border-radius: 3px;
  padding: 12px 11px 10px;
  box-shadow: 0 1px 2px rgba(43, 38, 32, 0.05);
}
.step.tone-jade {
  border-top-color: var(--jade);
  background: var(--jade-soft);
}
.step.tone-cinnabar {
  border-top-color: var(--cinnabar);
  background: var(--cinnabar-soft);
}
.step-corner {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 10px;
}
.step-no {
  font-family: var(--font-serif);
  font-size: 12px;
  color: var(--ink-faint);
}
.step-icon {
  font-size: 16px;
  line-height: 1;
  color: var(--success);
}
.tone-jade .step-icon { color: var(--jade); }
.tone-cinnabar .step-icon { color: var(--cinnabar); }
.step-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
  margin-bottom: 5px;
}
.step-desc {
  font-size: 11px;
  line-height: 1.5;
  color: var(--ink-soft);
}
.step-arrow {
  flex: none;
  align-self: center;
  padding: 0 8px;
  font-size: 16px;
  color: var(--line-strong);
}

/* 闭环关系卡 */
.loop-card {
  padding: 22px 24px;
}
.loop-head h3 {
  font-family: var(--font-serif);
  font-size: 17px;
  font-weight: 500;
  margin: 0 0 16px;
}
.loop-chain {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 14px 16px;
  border: 1px dashed var(--line-strong);
  border-radius: 4px;
  background: var(--paper);
  margin-bottom: 14px;
}
.loop-node {
  font-size: 12px;
  font-weight: 600;
  color: var(--jade);
  border: 1px solid var(--jade);
  border-radius: 20px;
  padding: 5px 12px;
  background: var(--paper-card);
}
.loop-chain i {
  font-style: normal;
  color: var(--line-strong);
  font-size: 14px;
}
.loop-chain i.loop-back {
  color: var(--cinnabar);
  font-size: 18px;
}
.loop-desc {
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink-soft);
  margin: 0 0 8px;
}
.loop-desc strong {
  color: var(--ink);
  font-weight: 600;
}
.loop-note {
  font-size: 11px;
  color: var(--ink-faint);
  margin: 0;
}

@media (max-width: 640px) {
  .flow-card { padding: 16px 14px 18px; }
  .step { width: 146px; }
}
</style>
