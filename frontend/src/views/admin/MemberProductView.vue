<template>
  <div class="member-product">
    <div class="page-head">
      <div>
        <h2>会员与商品</h2>
        <p>青禾支付云 · 管理后台只读视图</p>
      </div>
      <span class="readonly-tag">只读</span>
    </div>

    <div v-if="!canMember && !canProduct" class="state-card paper-card">
      <strong>暂无访问权限</strong>
      <p>当前账号没有会员或商品的查看权限。</p>
    </div>

    <template v-else>
      <div class="tabs paper-card">
        <button
          v-if="canMember"
          type="button"
          class="tab-btn"
          :class="{ active: activeTab === 'member' }"
          @click="switchTab('member')"
        >
          会员
        </button>
        <button
          v-if="canProduct"
          type="button"
          class="tab-btn"
          :class="{ active: activeTab === 'product' }"
          @click="switchTab('product')"
        >
          商品
        </button>
      </div>

      <!-- ============ 会员 ============ -->
      <section v-if="activeTab === 'member' && canMember" class="tab-panel">
        <div class="filters paper-card">
          <label class="field grow">
            <span>关键词</span>
            <input
              v-model="memberFilters.keyword"
              class="input"
              placeholder="姓名 / 手机号 / 会员号"
              @keyup.enter="applyMemberFilters"
            />
          </label>
          <label v-if="canLevels" class="field">
            <span>会员等级</span>
            <select v-model="memberFilters.levelId" class="input" @change="applyMemberFilters">
              <option value="">全部等级</option>
              <option v-for="lv in levels" :key="lv.id" :value="lv.id">
                {{ lv.name }}{{ lv.discountRate != null ? `（折扣率 ${lv.discountRate}%）` : '' }}
              </option>
            </select>
          </label>
          <label class="field">
            <span>状态</span>
            <select v-model="memberFilters.status" class="input" @change="applyMemberFilters">
              <option value="">全部状态</option>
              <option value="1">正常</option>
              <option value="0">停用</option>
            </select>
          </label>
          <div class="filter-actions">
            <button type="button" class="btn primary" @click="applyMemberFilters">查询</button>
            <button type="button" class="btn" @click="resetMemberFilters">重置</button>
          </div>
        </div>

        <!-- 会员详情 -->
        <div v-if="selectedMember" class="detail-panel paper-card">
          <div class="detail-head">
            <div>
              <strong>{{ selectedMember.name }}</strong>
              <span class="detail-sub">{{ selectedMember.memberNo }} · {{ selectedMember.phone }}</span>
            </div>
            <button type="button" class="link-btn" @click="closeMemberDetail">收起</button>
          </div>
          <dl class="detail-grid">
            <div>
              <dt>会员等级</dt>
              <dd>
                {{ selectedMember.levelName || '—' }}
                <small v-if="selectedMember.discountRate != null">折扣率 {{ selectedMember.discountRate }}%</small>
              </dd>
            </div>
            <div>
              <dt>归属门店</dt>
              <dd>{{ selectedMember.storeName || '—' }}</dd>
            </div>
            <div>
              <dt>储值余额</dt>
              <dd class="num em">{{ fenToYuan(selectedMember.balance) }}</dd>
            </div>
            <div>
              <dt>累计消费</dt>
              <dd class="num">{{ fenToYuan(selectedMember.totalConsumed) }}</dd>
            </div>
            <div>
              <dt>状态</dt>
              <dd>{{ selectedMember.status === 1 ? '正常' : '停用' }}</dd>
            </div>
            <div>
              <dt>入会时间</dt>
              <dd>{{ selectedMember.createdAt || '—' }}</dd>
            </div>
          </dl>

          <div v-if="canWallet" class="wallet-block">
            <div class="wallet-head">
              <span>储值流水</span>
              <button
                type="button"
                class="btn sm"
                :disabled="walletLoading"
                @click="loadWallet(selectedMember.id)"
              >
                {{ walletLoading ? '加载中…' : walletLoaded ? '刷新流水' : '查看储值流水' }}
              </button>
            </div>
            <div v-if="walletError" class="inline-error">
              <span>{{ walletError }}</span>
              <button type="button" class="link-btn" @click="loadWallet(selectedMember.id)">重试</button>
            </div>
            <div v-else-if="walletLoading" class="inline-loading">
              <span class="spinner small" />
              <span>正在加载储值流水…</span>
            </div>
            <div v-else-if="walletLoaded && !walletList.length" class="inline-empty">该会员暂无储值流水</div>
            <div v-else-if="walletLoaded" class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>时间</th>
                    <th>类型</th>
                    <th class="right">变动金额</th>
                    <th class="right">变动后余额</th>
                    <th>关联订单号</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="tx in walletList" :key="tx.id">
                    <td class="muted">{{ tx.createdAt || '—' }}</td>
                    <td>{{ tx.typeLabel || tx.type }}</td>
                    <td class="right num strong" :class="tx.amount < 0 ? 'out' : 'in'">
                      {{ signedFen(tx.amount) }}
                    </td>
                    <td class="right num">{{ fenToYuan(tx.balanceAfter) }}</td>
                    <td class="mono">{{ tx.orderNo || '—' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div class="paper-card panel">
          <div v-if="memberLoading" class="state-card">
            <span class="spinner" />
            <span>正在加载会员列表…</span>
          </div>
          <div v-else-if="memberError" class="state-card error">
            <strong>会员列表加载失败</strong>
            <p>{{ memberError }}</p>
            <button type="button" class="btn primary" @click="loadMembers">重试</button>
          </div>
          <div v-else-if="!members.length" class="state-card">
            <strong>暂无会员</strong>
            <p>没有符合筛选条件的会员记录。</p>
          </div>
          <template v-else>
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>会员号</th>
                    <th>姓名</th>
                    <th>手机号</th>
                    <th>等级</th>
                    <th>归属门店</th>
                    <th class="right">储值余额</th>
                    <th>状态</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="m in members"
                    :key="m.id"
                    :class="{ selected: selectedMember?.id === m.id }"
                  >
                    <td class="mono">{{ m.memberNo }}</td>
                    <td class="strong">{{ m.name }}</td>
                    <td class="num">{{ m.phone }}</td>
                    <td>{{ m.levelName || '—' }}</td>
                    <td>{{ m.storeName || '—' }}</td>
                    <td class="right num em">{{ fenToYuan(m.balance) }}</td>
                    <td>
                      <span class="tag" :class="m.status === 1 ? 'success' : 'muted'">
                        {{ m.status === 1 ? '正常' : '停用' }}
                      </span>
                    </td>
                    <td>
                      <div class="row-actions">
                        <button type="button" class="btn sm" @click="openMemberDetail(m, false)">详情</button>
                        <button
                          v-if="canWallet"
                          type="button"
                          class="btn sm primary"
                          @click="openMemberDetail(m, true)"
                        >
                          储值流水
                        </button>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
            <div class="pager">
              <span>共 {{ memberTotal }} 条 · 第 {{ memberPage }} / {{ memberTotalPages }} 页</span>
              <div class="pager-btns">
                <button
                  type="button"
                  class="btn sm"
                  :disabled="memberPage <= 1 || memberLoading"
                  @click="goMemberPage(memberPage - 1)"
                >
                  上一页
                </button>
                <button
                  type="button"
                  class="btn sm"
                  :disabled="memberPage >= memberTotalPages || memberLoading"
                  @click="goMemberPage(memberPage + 1)"
                >
                  下一页
                </button>
              </div>
            </div>
          </template>
        </div>
      </section>

      <!-- ============ 商品 ============ -->
      <section v-if="activeTab === 'product' && canProduct" class="tab-panel">
        <div class="filters paper-card">
          <label class="field grow">
            <span>关键词</span>
            <input
              v-model="productFilters.keyword"
              class="input"
              placeholder="商品名称"
              @keyup.enter="applyProductFilters"
            />
          </label>
          <label class="field">
            <span>上下架</span>
            <select v-model="productFilters.status" class="input" @change="applyProductFilters">
              <option value="">全部</option>
              <option value="ON">上架</option>
              <option value="OFF">下架</option>
            </select>
          </label>
          <div class="filter-actions">
            <button type="button" class="btn primary" @click="applyProductFilters">查询</button>
            <button type="button" class="btn" @click="resetProductFilters">重置</button>
          </div>
        </div>

        <!-- 适用门店 -->
        <div v-if="selectedProduct" class="detail-panel paper-card">
          <div class="detail-head">
            <div>
              <strong>「{{ selectedProduct.name }}」适用门店</strong>
              <span class="detail-sub">商品编号 {{ selectedProduct.id }}</span>
            </div>
            <button type="button" class="link-btn" @click="selectedProduct = null">收起</button>
          </div>
          <div v-if="storesLoading" class="inline-loading">
            <span class="spinner small" />
            <span>正在加载适用门店…</span>
          </div>
          <div v-else-if="storesError" class="inline-error">
            <span>{{ storesError }}</span>
            <button type="button" class="link-btn" @click="openProductStores(selectedProduct, true)">重试</button>
          </div>
          <div v-else-if="!storesList.length" class="inline-empty">该商品暂无适用门店</div>
          <div v-else class="store-chips">
            <span v-for="s in storesList" :key="s.storeId" class="store-chip" :class="{ off: s.status !== 1 }">
              {{ s.storeName || s.storeId }}
              <small>{{ s.storeCode || s.storeId }} · {{ s.status === 1 ? '适用' : '停用' }}</small>
            </span>
          </div>
        </div>

        <div class="paper-card panel">
          <div v-if="productLoading" class="state-card">
            <span class="spinner" />
            <span>正在加载商品列表…</span>
          </div>
          <div v-else-if="productError" class="state-card error">
            <strong>商品列表加载失败</strong>
            <p>{{ productError }}</p>
            <button type="button" class="btn primary" @click="loadProducts">重试</button>
          </div>
          <div v-else-if="!products.length" class="state-card">
            <strong>暂无商品</strong>
            <p>没有符合筛选条件的商品记录。</p>
          </div>
          <template v-else>
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>商品名称</th>
                    <th>分类</th>
                    <th>规格</th>
                    <th class="right">售价</th>
                    <th class="right">排序</th>
                    <th>状态</th>
                    <th>创建时间</th>
                    <th v-if="canProductStores">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="p in products" :key="p.id" :class="{ selected: selectedProduct?.id === p.id }">
                    <td>
                      <span class="color-dot" :style="{ background: p.color || '#cfe0c3' }" />
                      <span class="strong">{{ p.name }}</span>
                    </td>
                    <td>{{ p.category || '—' }}</td>
                    <td>{{ p.spec || '—' }}</td>
                    <td class="right num em">{{ fenToYuan(p.price) }}</td>
                    <td class="right num">{{ p.sortNo }}</td>
                    <td>
                      <span class="tag" :class="p.status === 'ON' ? 'success' : 'muted'">
                        {{ p.status === 'ON' ? '上架' : '下架' }}
                      </span>
                    </td>
                    <td class="muted">{{ p.createdAt || '—' }}</td>
                    <td v-if="canProductStores">
                      <button type="button" class="btn sm" @click="openProductStores(p)">
                        {{ selectedProduct?.id === p.id ? '收起门店' : '适用门店' }}
                      </button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
            <div class="pager">
              <span>共 {{ productTotal }} 条 · 第 {{ productPage }} / {{ productTotalPages }} 页</span>
              <div class="pager-btns">
                <button
                  type="button"
                  class="btn sm"
                  :disabled="productPage <= 1 || productLoading"
                  @click="goProductPage(productPage - 1)"
                >
                  上一页
                </button>
                <button
                  type="button"
                  class="btn sm"
                  :disabled="productPage >= productTotalPages || productLoading"
                  @click="goProductPage(productPage + 1)"
                >
                  下一页
                </button>
              </div>
            </div>
          </template>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ApiError } from '@/api/http'
import { can } from '@/api/auth'
import {
  fetchAdminMemberLevels,
  fetchAdminMemberWalletTransactions,
  fetchAdminMembers,
  fetchAdminProductStores,
  fetchAdminProducts,
  type AdminMemberItem,
  type AdminMemberLevel,
  type AdminProductItem,
  type AdminProductStore,
  type AdminWalletTransaction,
} from '@/api/adminMemberProduct'

type TabKey = 'member' | 'product'

const PAGE_SIZE = 10

const canMember = computed(() => can('member:info:view'))
const canProduct = computed(() => can('product:info:view'))
const canLevels = computed(() => can('member:level:view'))
const canWallet = computed(() => can('member:record:view'))
const canProductStores = computed(() => can('product:store:view'))

const activeTab = ref<TabKey>('member')

function errorText(e: unknown, fallback: string): string {
  return e instanceof ApiError ? e.message : fallback
}

function fenToYuan(fen: number): string {
  const sign = fen < 0 ? '-' : ''
  return `${sign}¥${(Math.abs(fen) / 100).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`
}

function signedFen(fen: number): string {
  return fen > 0 ? `+${fenToYuan(fen)}` : fenToYuan(fen)
}

// ---------------- 会员列表 ----------------
const memberFilters = reactive({ keyword: '', levelId: '', status: '' })
const memberPage = ref(1)
const memberTotal = ref(0)
const members = ref<AdminMemberItem[]>([])
const memberLoading = ref(false)
const memberError = ref('')
const memberTotalPages = computed(() => Math.max(1, Math.ceil(memberTotal.value / PAGE_SIZE)))

const levels = ref<AdminMemberLevel[]>([])

async function loadLevels() {
  if (!canLevels.value) return
  try {
    levels.value = await fetchAdminMemberLevels()
  } catch {
    levels.value = []
  }
}

async function loadMembers() {
  if (!canMember.value) return
  memberLoading.value = true
  memberError.value = ''
  try {
    const res = await fetchAdminMembers({
      keyword: memberFilters.keyword,
      levelId: memberFilters.levelId,
      status: memberFilters.status === '' ? undefined : Number(memberFilters.status),
      page: memberPage.value,
      pageSize: PAGE_SIZE,
    })
    members.value = res.list ?? []
    memberTotal.value = res.total ?? 0
  } catch (e) {
    members.value = []
    memberTotal.value = 0
    memberError.value = errorText(e, '加载失败，请稍后重试')
  } finally {
    memberLoading.value = false
  }
}

function applyMemberFilters() {
  memberPage.value = 1
  selectedMember.value = null
  walletLoaded.value = false
  walletList.value = []
  walletError.value = ''
  loadMembers()
}

function resetMemberFilters() {
  memberFilters.keyword = ''
  memberFilters.levelId = ''
  memberFilters.status = ''
  applyMemberFilters()
}

function goMemberPage(page: number) {
  if (page < 1 || page > memberTotalPages.value || page === memberPage.value) return
  memberPage.value = page
  loadMembers()
}

// ---------------- 会员详情 + 储值流水 ----------------
const selectedMember = ref<AdminMemberItem | null>(null)
const walletList = ref<AdminWalletTransaction[]>([])
const walletLoading = ref(false)
const walletError = ref('')
const walletLoaded = ref(false)

function closeMemberDetail() {
  selectedMember.value = null
  walletList.value = []
  walletError.value = ''
  walletLoaded.value = false
}

async function openMemberDetail(member: AdminMemberItem, withWallet: boolean) {
  if (selectedMember.value?.id === member.id && !withWallet) {
    closeMemberDetail()
    return
  }
  const sameMember = selectedMember.value?.id === member.id
  selectedMember.value = member
  if (!sameMember) {
    walletList.value = []
    walletError.value = ''
    walletLoaded.value = false
  }
  if (withWallet && canWallet.value) {
    await loadWallet(member.id)
  }
}

async function loadWallet(memberId: string) {
  if (!canWallet.value) return
  walletLoading.value = true
  walletError.value = ''
  try {
    walletList.value = await fetchAdminMemberWalletTransactions(memberId)
    walletLoaded.value = true
  } catch (e) {
    walletList.value = []
    walletLoaded.value = false
    walletError.value = errorText(e, '储值流水加载失败')
  } finally {
    walletLoading.value = false
  }
}

// ---------------- 商品列表 ----------------
const productFilters = reactive({ keyword: '', status: '' })
const productPage = ref(1)
const productTotal = ref(0)
const products = ref<AdminProductItem[]>([])
const productLoading = ref(false)
const productError = ref('')
const productTotalPages = computed(() => Math.max(1, Math.ceil(productTotal.value / PAGE_SIZE)))
const productLoaded = ref(false)

async function loadProducts() {
  if (!canProduct.value) return
  productLoading.value = true
  productError.value = ''
  try {
    const res = await fetchAdminProducts({
      keyword: productFilters.keyword,
      status: productFilters.status,
      page: productPage.value,
      pageSize: PAGE_SIZE,
    })
    products.value = res.list ?? []
    productTotal.value = res.total ?? 0
    productLoaded.value = true
  } catch (e) {
    products.value = []
    productTotal.value = 0
    productError.value = errorText(e, '加载失败，请稍后重试')
  } finally {
    productLoading.value = false
  }
}

function applyProductFilters() {
  productPage.value = 1
  selectedProduct.value = null
  loadProducts()
}

function resetProductFilters() {
  productFilters.keyword = ''
  productFilters.status = ''
  applyProductFilters()
}

function goProductPage(page: number) {
  if (page < 1 || page > productTotalPages.value || page === productPage.value) return
  productPage.value = page
  loadProducts()
}

// ---------------- 商品适用门店 ----------------
const selectedProduct = ref<AdminProductItem | null>(null)
const storesList = ref<AdminProductStore[]>([])
const storesLoading = ref(false)
const storesError = ref('')

async function openProductStores(product: AdminProductItem, force = false) {
  if (!canProductStores.value) return
  if (!force && selectedProduct.value?.id === product.id && !storesError.value && !storesLoading.value) {
    selectedProduct.value = null
    storesList.value = []
    return
  }
  selectedProduct.value = product
  storesLoading.value = true
  storesError.value = ''
  storesList.value = []
  try {
    storesList.value = await fetchAdminProductStores(product.id)
  } catch (e) {
    storesList.value = []
    storesError.value = errorText(e, '适用门店加载失败')
  } finally {
    storesLoading.value = false
  }
}

// ---------------- 页签 ----------------
function switchTab(tab: TabKey) {
  if (tab === 'member' && !canMember.value) return
  if (tab === 'product' && !canProduct.value) return
  activeTab.value = tab
  if (tab === 'product' && !productLoaded.value && !productLoading.value) {
    loadProducts()
  }
}

onMounted(() => {
  if (canMember.value) {
    loadMembers()
    if (canLevels.value) loadLevels()
  } else if (canProduct.value) {
    activeTab.value = 'product'
    loadProducts()
  }
})
</script>

<style scoped>
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 16px;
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
.readonly-tag {
  font-size: 11px;
  color: var(--ink-soft);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 3px 10px;
}
.tabs {
  display: flex;
  gap: 4px;
  padding: 0 12px;
  margin-bottom: 14px;
}
.tab-btn {
  font-family: inherit;
  font-size: 14px;
  color: var(--ink-soft);
  background: transparent;
  border: none;
  border-bottom: 2px solid transparent;
  padding: 11px 18px;
  cursor: pointer;
  transition: color 0.15s ease, border-color 0.15s ease;
}
.tab-btn:hover {
  color: var(--ink);
}
.tab-btn.active {
  color: var(--cinnabar);
  border-bottom-color: var(--cinnabar);
  font-weight: 500;
}
.tab-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px;
  padding: 14px 16px;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 150px;
}
.field.grow {
  flex: 1;
  min-width: 220px;
}
.field span {
  font-size: 11px;
  color: var(--ink-soft);
}
.input {
  font-family: inherit;
  font-size: 13px;
  color: var(--ink);
  background: rgba(255, 255, 255, 0.55);
  border: 1px solid var(--line);
  border-radius: 3px;
  padding: 7px 10px;
  outline: none;
  height: 34px;
}
.input:focus {
  border-color: var(--cinnabar);
}
.filter-actions {
  display: flex;
  gap: 8px;
}
.btn {
  font-family: inherit;
  font-size: 12px;
  color: var(--ink);
  background: transparent;
  border: 1px solid var(--line-strong);
  border-radius: 3px;
  padding: 7px 14px;
  cursor: pointer;
  height: 34px;
  white-space: nowrap;
  transition: border-color 0.15s ease, color 0.15s ease, background 0.15s ease;
}
.btn:hover:not(:disabled) {
  border-color: var(--cinnabar);
  color: var(--cinnabar);
}
.btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
.btn.primary {
  color: var(--paper-card);
  background: var(--cinnabar);
  border-color: var(--cinnabar);
}
.btn.primary:hover:not(:disabled) {
  background: var(--cinnabar-deep);
  border-color: var(--cinnabar-deep);
  color: var(--paper-card);
}
.btn.sm {
  height: 28px;
  padding: 3px 10px;
  font-size: 11px;
}
.link-btn {
  font-family: inherit;
  font-size: 12px;
  color: var(--cinnabar);
  background: transparent;
  border: none;
  padding: 0;
  cursor: pointer;
}
.link-btn:hover {
  text-decoration: underline;
}
.panel {
  padding: 8px 16px 14px;
  min-width: 0;
}
.detail-panel {
  padding: 16px 18px;
}
.detail-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}
.detail-head strong {
  font-family: var(--font-serif);
  font-size: 16px;
  font-weight: 600;
}
.detail-sub {
  margin-left: 10px;
  font-size: 11px;
  color: var(--ink-faint);
}
.detail-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px 20px;
  margin: 0;
}
.detail-grid dt {
  font-size: 11px;
  color: var(--ink-faint);
  margin-bottom: 4px;
}
.detail-grid dd {
  margin: 0;
  font-size: 13px;
  color: var(--ink);
}
.detail-grid dd small {
  margin-left: 6px;
  font-size: 11px;
  color: var(--ink-faint);
}
.wallet-block {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}
.wallet-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-family: var(--font-serif);
  font-size: 14px;
}
.store-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.store-chip {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  font-size: 12px;
  padding: 5px 10px;
  border: 1px solid var(--line);
  border-radius: 3px;
  background: rgba(255, 255, 255, 0.4);
}
.store-chip small {
  font-size: 10px;
  color: var(--ink-faint);
}
.store-chip.off {
  opacity: 0.55;
}
.table-wrap {
  overflow-x: auto;
}
.table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
.table th {
  text-align: left;
  font-weight: 500;
  font-size: 11px;
  color: var(--ink-soft);
  padding: 10px 10px;
  border-bottom: 1px solid var(--line);
  white-space: nowrap;
}
.table td {
  padding: 10px 10px;
  border-bottom: 1px dashed var(--line);
  color: var(--ink);
  white-space: nowrap;
  vertical-align: middle;
}
.table tbody tr:last-child td {
  border-bottom: none;
}
.table tbody tr.selected {
  background: rgba(178, 58, 46, 0.04);
}
.table .right {
  text-align: right;
}
.table .num {
  font-variant-numeric: tabular-nums;
}
.table .mono {
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-size: 12px;
  color: var(--ink-soft);
}
.table .muted {
  color: var(--ink-faint);
  font-size: 12px;
}
.table .strong {
  font-weight: 600;
}
.table .em {
  color: var(--cinnabar);
  font-weight: 600;
}
.table .in {
  color: var(--success);
  font-weight: 600;
}
.table .out {
  color: var(--cinnabar);
  font-weight: 600;
}
.color-dot {
  display: inline-block;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  margin-right: 7px;
  border: 1px solid rgba(0, 0, 0, 0.12);
  vertical-align: middle;
}
.tag {
  display: inline-block;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 2px;
  border: 1px solid var(--line);
}
.tag.success {
  color: var(--success);
  border-color: rgba(74, 124, 89, 0.4);
  background: rgba(74, 124, 89, 0.07);
}
.tag.muted {
  color: var(--ink-faint);
  background: rgba(120, 105, 80, 0.06);
}
.row-actions {
  display: flex;
  gap: 6px;
}
.pager {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  margin-top: 4px;
  border-top: 1px solid var(--line);
  font-size: 12px;
  color: var(--ink-soft);
}
.pager-btns {
  display: flex;
  gap: 8px;
}
.state-card {
  padding: 42px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 13px;
  color: var(--ink-soft);
}
.state-card strong {
  font-family: var(--font-serif);
  font-size: 15px;
  font-weight: 600;
  color: var(--ink);
}
.state-card.error strong {
  color: var(--cinnabar);
}
.state-card p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-soft);
}
.inline-loading,
.inline-empty,
.inline-error {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 4px;
  font-size: 12px;
  color: var(--ink-soft);
}
.inline-error {
  color: var(--cinnabar);
  justify-content: space-between;
}
.spinner {
  width: 20px;
  height: 20px;
  border: 2px solid var(--line);
  border-top-color: var(--cinnabar);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
.spinner.small {
  width: 14px;
  height: 14px;
  border-width: 2px;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
@media (max-width: 1000px) {
  .detail-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
