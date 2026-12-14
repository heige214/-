<template>
  <!-- 首屏 -->
  <section class="hero">
    <div class="hero-wrap">
      <div class="hero-inner">
        <span class="hero-seal seal">青禾</span>
        <h1>让每一笔交易，<br />都清清楚楚</h1>
        <p class="hero-lead">从门店收银到分账结算，以宣纸账本美学呈现完整的支付与经营闭环。</p>
        <p class="hero-desc">青禾支付云为连锁零售、平台型企业与集团财务打造统一的支付中台。聚合全渠道收款、可视化编排分账链路、自动化清结算与对账，让每一笔资金流转，都有迹可循、可审可信。</p>
        <div class="hero-actions">
          <RouterLink :to="{ path: '/login', query: { role: 'admin', redirect: '/admin' } }" class="primary">进入企业后台</RouterLink>
          <RouterLink :to="{ path: '/login', query: { role: 'store', redirect: '/store' } }" class="ghost">进入门店终端</RouterLink>
        </div>
      </div>
    </div>
    <div class="hero-note">青禾支付云 · 企业后台与门店终端协同</div>
  </section>

  <!-- 核心能力 -->
  <section id="capability" class="section">
    <div class="section-head">
      <span class="section-seal seal">能</span>
      <h2>核心能力</h2>
      <p>一套平台，打通收款到日结</p>
    </div>
    <div class="feature-grid">
      <div v-for="f in features" :key="f.title" class="feature paper-card">
        <span class="feature-mark">{{ f.mark }}</span>
        <h3>{{ f.title }}</h3>
        <p>{{ f.desc }}</p>
      </div>
    </div>
  </section>

  <!-- 行业场景 -->
  <section id="scene" class="section section-alt">
    <div class="section-head">
      <span class="section-seal seal">景</span>
      <h2>行业场景</h2>
      <p>三类业务主线，适配不同的资金流转模式</p>
    </div>
    <div class="scene-grid">
      <div v-for="s in scenarios" :key="s.name" class="scene-card paper-card">
        <span class="scene-index">{{ s.index }}</span>
        <h3>{{ s.name }}</h3>
        <p class="scene-desc">{{ s.desc }}</p>
        <ul>
          <li v-for="point in s.points" :key="point">{{ point }}</li>
        </ul>
      </div>
    </div>
  </section>

  <!-- 业务流程 -->
  <section id="flow" class="section">
    <div class="section-head">
      <span class="section-seal seal">流</span>
      <h2>业务流程</h2>
      <p>从收款到日结，四步完成资金闭环</p>
    </div>
    <div class="flow-track">
      <div v-for="(step, i) in flowSteps" :key="step.title" class="flow-step">
        <div class="flow-node">{{ i + 1 }}</div>
        <h3>{{ step.title }}</h3>
        <p>{{ step.desc }}</p>
        <span v-if="i < flowSteps.length - 1" class="flow-arrow">→</span>
      </div>
    </div>
  </section>

  <!-- 产品价值 -->
  <section id="value" class="section section-alt">
    <div class="section-head">
      <span class="section-seal seal">值</span>
      <h2>产品价值</h2>
      <p>让资金流转看得见、管得住、对得清</p>
    </div>
    <div class="value-grid">
      <div v-for="v in values" :key="v.title" class="value-card paper-card">
        <span class="value-mark">{{ v.mark }}</span>
        <h3>{{ v.title }}</h3>
        <p>{{ v.desc }}</p>
      </div>
    </div>
  </section>

  <!-- 客户案例 -->
  <section id="case" class="section">
    <div class="section-head">
      <span class="section-seal seal">例</span>
      <h2>客户案例</h2>
      <p>三套内置演示数据，覆盖典型经营场景</p>
    </div>
    <div class="case-grid">
      <div v-for="c in cases" :key="c.name" class="case-card paper-card">
        <span class="case-tag">{{ c.tag }}</span>
        <h3>{{ c.name }}</h3>
        <p>{{ c.desc }}</p>
        <div class="case-stat"><strong>{{ c.stat }}</strong><span>{{ c.statLabel }}</span></div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'

const features = [
  { mark: '收', title: '门店收银闭环', desc: '点单、扫码、支付、小票，完整还原门店操作' },
  { mark: '分', title: '分账规则编排', desc: '拖拽与滑块联动，实时刷新分账金额' },
  { mark: '审', title: '多级审批流', desc: '大额转账多级通过或驳回，流程清晰可控' },
  { mark: '结', title: '一键日结交接', desc: '数据归集、印章盖下、班次小票一站式完成' },
]

const scenarios = [
  {
    index: '01',
    name: '连锁零售',
    desc: '多门店统一收银，总部实时掌握经营数据',
    points: ['门店独立收银与交接班', '总部实时汇总与排行榜', '一键日结与资金归集'],
  },
  {
    index: '02',
    name: '平台型企业',
    desc: '撮合交易多方分账，手续费自动结算',
    points: ['可视化编排分账链路', '多分账方比例实时试算', '自动清结算与对账'],
  },
  {
    index: '03',
    name: '集团财务',
    desc: '跨区域资金统一管理，合规可审计',
    points: ['大额转账多级审批', '分区域经营报表', '全流程留痕可追溯'],
  },
]

const flowSteps = [
  { title: '全渠道收款', desc: '微信、支付宝、银行卡统一接入' },
  { title: '分账编排', desc: '按比例实时试算，规则可视化配置' },
  { title: '清结算', desc: '自动化归集，账目清晰可核' },
  { title: '对账日结', desc: '一键日结，班次小票留痕' },
]

const values = [
  { mark: '通', title: '全渠道聚合', desc: '一个平台接入所有收款渠道' },
  { mark: '清', title: '分账看得见', desc: '资金去向清晰，规则一目了然' },
  { mark: '稳', title: '审批管得住', desc: '多级审批与权限控制合规可控' },
  { mark: '真', title: '流转可追溯', desc: '每笔资金有迹可循、可审可信' },
]

const cases = [
  { tag: '连锁茶饮', name: '青禾茶饮', desc: '24 家门店统一收银，总部实时查看经营态势', stat: '24 店', statLabel: '统一收银' },
  { tag: '撮合平台', name: '服务撮合平台', desc: '多方分账自动结算，手续费规则灵活配置', stat: '3 方', statLabel: '自动分账' },
  { tag: '集团总部', name: '集团财务中心', desc: '跨区域资金归集，多级审批与报表汇总', stat: '68 店', statLabel: '资金归集' },
]
</script>

<style scoped>
:global(html) {
  scroll-behavior: smooth;
}

.hero {
  position: relative;
  padding: 80px 48px 100px;
  background: linear-gradient(180deg, var(--paper-card), var(--paper));
}
.hero-wrap {
  max-width: 1120px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 48px;
}
.hero-inner {
  flex: 1;
  min-width: 0;
  max-width: 760px;
}
.hero-seal {
  width: 44px;
  height: 44px;
  font-size: 15px;
  margin-bottom: 24px;
}
h1 {
  font-family: var(--font-serif);
  font-size: 44px;
  line-height: 1.35;
  margin: 0 0 20px;
  font-weight: 500;
}
.hero-lead {
  font-size: 15px;
  color: var(--ink-soft);
  line-height: 1.8;
  margin: 0 0 10px;
}
.hero-desc {
  font-size: 13px;
  color: var(--ink-soft);
  line-height: 1.9;
  margin: 0 0 32px;
  max-width: 660px;
}
.hero-actions {
  display: flex;
  gap: 12px;
}
.primary,
.ghost {
  padding: 11px 26px;
  font-size: 14px;
  border-radius: 4px;
  cursor: pointer;
  font-family: inherit;
  display: inline-flex;
  align-items: center;
}
.primary {
  background: #115e59;
  color: #fff;
  border: 1px solid #115e59;
}
.primary:hover {
  background: #0d4f4a;
}
.ghost {
  background: transparent;
  color: var(--ink);
  border: 1px solid var(--line-strong);
}
.ghost:hover {
  border-color: var(--cinnabar);
  color: var(--cinnabar);
}
.hero-note {
  position: absolute;
  right: 48px;
  bottom: 28px;
  font-size: 11px;
  color: var(--ink-faint);
}

.section {
  padding: 72px 48px 88px;
  scroll-margin-top: 68px;
}
.section-alt {
  background: var(--paper);
}
.section-head {
  text-align: center;
  margin-bottom: 36px;
}
.section-seal {
  width: 38px;
  height: 38px;
  font-size: 13px;
  margin: 0 auto 16px;
}
.section-head h2 {
  font-family: var(--font-serif);
  font-size: 28px;
  margin: 0 0 8px;
  font-weight: 500;
}
.section-head p {
  font-size: 13px;
  margin: 0;
  color: var(--ink-soft);
}

.feature-grid,
.scene-grid,
.value-grid,
.case-grid {
  display: grid;
  gap: 16px;
  max-width: 1120px;
  margin: 0 auto;
}
.feature-grid,
.value-grid { grid-template-columns: repeat(4, 1fr); }
.scene-grid,
.case-grid { grid-template-columns: repeat(3, 1fr); }

.feature,
.scene-card,
.value-card,
.case-card {
  padding: 24px 20px;
}
.feature-mark,
.value-mark {
  display: inline-flex;
  width: 34px;
  height: 34px;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--cinnabar);
  color: var(--cinnabar);
  border-radius: 3px;
  font-family: var(--font-serif);
  margin-bottom: 14px;
}
.feature h3,
.scene-card h3,
.value-card h3,
.case-card h3,
.flow-step h3 {
  font-family: var(--font-serif);
  font-size: 16px;
  margin: 0 0 8px;
  font-weight: 500;
}
.feature p,
.scene-card p,
.value-card p,
.case-card p,
.flow-step p {
  font-size: 12px;
  margin: 0;
  line-height: 1.7;
  color: var(--ink-soft);
}

.scene-index {
  font-family: var(--font-serif);
  font-size: 22px;
  color: var(--cinnabar);
  opacity: 0.55;
}
.scene-card h3 { margin-top: 10px; }
.scene-desc { margin-bottom: 12px !important; }
.scene-card ul {
  margin: 0;
  padding-left: 16px;
  font-size: 12px;
  line-height: 1.9;
  color: var(--ink-soft);
}

.flow-track {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  max-width: 1120px;
  margin: 0 auto;
}
.flow-step {
  position: relative;
  text-align: center;
  padding: 0 12px;
}
.flow-node {
  width: 48px;
  height: 48px;
  margin: 0 auto 14px;
  border: 1.5px solid #115e59;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-serif);
  font-size: 18px;
  color: #115e59;
  background: var(--paper-card);
}
.flow-arrow {
  position: absolute;
  right: -14px;
  top: 14px;
  color: var(--cinnabar);
  font-size: 18px;
}

.case-tag {
  display: inline-block;
  font-size: 11px;
  color: var(--cinnabar);
  border: 1px solid var(--cinnabar);
  border-radius: 2px;
  padding: 2px 8px;
  margin-bottom: 12px;
}
.case-stat {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px dashed var(--line-strong);
}
.case-stat strong {
  font-family: var(--font-serif);
  font-size: 24px;
  color: #115e59;
}
.case-stat span {
  font-size: 11px;
  color: var(--ink-faint);
}

@media (max-width: 900px) {
  .feature-grid,
  .value-grid,
  .scene-grid,
  .case-grid,
  .flow-track { grid-template-columns: repeat(2, 1fr); }
  .flow-arrow { display: none; }
  .hero-wrap { flex-direction: column; gap: 24px; }
}
</style>
