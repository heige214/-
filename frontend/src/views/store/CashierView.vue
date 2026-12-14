<template>
  <div class="cashier">
    <div class="cashier-head">
      <h2>收银台</h2>
      <span class="table-no">桌台 A08</span>
    </div>

    <div class="products">
      <div v-for="p in products" :key="p.name" class="product paper-card" @click="add(p)">
        <div class="drink" :style="{ background: p.color }">
          <span class="cup" />
          <span class="straw" />
        </div>
        <span class="product-name">{{ p.name }}</span>
        <span class="product-price">¥{{ (p.price / 100).toFixed(2) }}</span>
        <span v-if="countOf(p.name)" class="badge">{{ countOf(p.name) }}</span>
      </div>
    </div>

    <div class="cart paper-card">
      <div class="cart-title">已选商品</div>
      <div v-if="cart.length" class="cart-list">
        <div v-for="line in cart" :key="line.name" class="cart-line">
          <span class="cart-name">{{ line.name }}</span>
          <div class="stepper">
            <button @click="minus(line.name)">−</button>
            <span>{{ line.qty }}</span>
            <button @click="add(line.product)">+</button>
          </div>
          <span class="cart-amount">¥{{ ((line.product.price * line.qty) / 100).toFixed(2) }}</span>
        </div>
      </div>
      <div v-else class="cart-empty">点击上方商品加入订单</div>
      <div class="cart-row">
        <span>合计</span>
        <strong class="total">¥{{ (total / 100).toFixed(2) }}</strong>
      </div>
      <button class="pay-btn" :disabled="!cart.length" @click="openPay">扫码收款</button>
    </div>

    <el-dialog v-model="payVisible" title="收款成功" width="86%" align-center>
      <div class="receipt">
        <span class="receipt-seal seal" :class="{ stamped: stamped }">收讫</span>
        <p class="receipt-shop">青禾支付云 · 西湖路店</p>
        <p class="receipt-amount">¥{{ (total / 100).toFixed(2) }}</p>
        <div class="receipt-divider">· · · · · · · ·</div>
        <p v-for="line in cart" :key="line.name" class="receipt-line">
          <span>{{ line.name }} ×{{ line.qty }}</span>
          <span>¥{{ ((line.product.price * line.qty) / 100).toFixed(2) }}</span>
        </p>
        <small>演示数据 · 模拟支付</small>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'

interface Product {
  name: string
  price: number
  color: string
}
interface CartLine {
  name: string
  product: Product
  qty: number
}

const products: Product[] = [
  { name: '茉莉奶绿', price: 1800, color: '#cfe0c3' },
  { name: '乌龙拿铁', price: 2200, color: '#e2cfb8' },
  { name: '杨枝甘露', price: 2600, color: '#f2d9a8' },
  { name: '柠檬红茶', price: 1600, color: '#e8dda6' },
]

const cart = ref<CartLine[]>([])
const payVisible = ref(false)
const stamped = ref(false)

function add(product: Product) {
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

function countOf(name: string) {
  return cart.value.find((l) => l.name === name)?.qty ?? 0
}

const total = computed(() => cart.value.reduce((sum, l) => sum + l.product.price * l.qty, 0))

async function openPay() {
  stamped.value = false
  payVisible.value = true
  await nextTick()
  setTimeout(() => {
    stamped.value = true
  }, 260)
}
</script>

<style scoped>
.cashier-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}
h2 {
  font-family: var(--font-serif);
  font-size: 18px;
  margin: 0;
  font-weight: 500;
}
.table-no {
  font-size: 12px;
  color: var(--ink-soft);
}
.products {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}
.product {
  padding: 14px;
  position: relative;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  transition: transform 0.15s;
}
.product:active {
  transform: scale(0.97);
}
.drink {
  width: 46px;
  height: 56px;
  border-radius: 6px 6px 12px 12px;
  position: relative;
  border: 1px solid rgba(0, 0, 0, 0.08);
}
.cup {
  position: absolute;
  left: 6px;
  right: 6px;
  top: 6px;
  bottom: 6px;
  border-radius: 4px 4px 9px 9px;
  background: rgba(255, 255, 255, 0.35);
}
.straw {
  position: absolute;
  width: 5px;
  height: 22px;
  background: var(--cinnabar);
  top: -12px;
  left: 28px;
  transform: rotate(12deg);
  border-radius: 2px;
}
.product-name {
  font-size: 13px;
}
.product-price {
  color: var(--cinnabar);
  font-weight: 600;
}
.badge {
  position: absolute;
  top: 6px;
  right: 6px;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  border-radius: 9px;
  background: var(--cinnabar);
  color: #fff;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.cart {
  padding: 16px;
}
.cart-title {
  font-family: var(--font-serif);
  font-size: 14px;
  margin-bottom: 10px;
}
.cart-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.cart-line {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}
.cart-name {
  flex: 1;
}
.stepper {
  display: flex;
  align-items: center;
  gap: 8px;
}
.stepper button {
  width: 22px;
  height: 22px;
  border: 1px solid var(--line);
  background: var(--paper-card);
  border-radius: 3px;
  cursor: pointer;
  color: var(--ink);
  font-size: 14px;
  line-height: 1;
}
.cart-amount {
  width: 60px;
  text-align: right;
}
.cart-empty {
  padding: 16px 0;
  text-align: center;
  font-size: 12px;
  color: var(--ink-faint);
}
.cart-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
  font-size: 13px;
}
.total {
  font-size: 20px;
  color: var(--cinnabar);
  font-variant-numeric: tabular-nums;
}
.pay-btn {
  width: 100%;
  padding: 12px;
  margin-top: 12px;
  background: var(--cinnabar);
  color: #fff;
  border: none;
  border-radius: 4px;
  font-size: 14px;
  cursor: pointer;
  font-family: inherit;
}
.pay-btn:disabled {
  background: var(--line-strong);
  cursor: not-allowed;
}
.receipt {
  text-align: center;
  padding: 8px 0;
  font-family: var(--font-serif);
}
.receipt-seal {
  width: 56px;
  height: 56px;
  font-size: 15px;
  margin: 0 auto 14px;
  border-radius: 50%;
  opacity: 0;
  transform: scale(2) rotate(-20deg);
  transition: opacity 0.25s, transform 0.25s cubic-bezier(0.2, 1.4, 0.4, 1);
}
.receipt-seal.stamped {
  opacity: 1;
  transform: scale(1) rotate(-8deg);
}
.receipt-shop {
  font-size: 13px;
  color: var(--ink-soft);
  margin: 4px 0;
}
.receipt-amount {
  font-size: 30px;
  color: var(--cinnabar);
  margin: 8px 0;
}
.receipt-divider {
  color: var(--ink-faint);
  font-size: 11px;
  letter-spacing: 2px;
  margin: 10px 0;
}
.receipt-line {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin: 4px 0;
  padding: 0 12px;
}
.receipt small {
  display: block;
  margin-top: 14px;
  color: var(--ink-faint);
  font-family: var(--font-sans);
}
</style>
