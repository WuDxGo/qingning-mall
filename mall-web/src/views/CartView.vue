<template>
  <div class="cart-page container">
    <h1 class="page-title">我的购物车</h1>

    <div v-if="cart.loading && cart.items.length === 0" class="search-state">正在加载购物车…</div>
    <div v-else-if="cart.items.length === 0" class="cart-empty">
      <div class="cart-empty-icon">🛒</div>
      <p class="cart-empty-title">购物车还是空的</p>
      <p class="cart-empty-text">快去挑选心仪的宝贝吧</p>
      <RouterLink to="/search" class="btn btn-primary">去逛逛</RouterLink>
    </div>

    <template v-else>
      <div class="cart-table">
        <div class="cart-head">
          <label class="cart-check">
            <input type="checkbox" :checked="cart.allSelected" :disabled="busyAll" @change="onToggleAll($event)" />
            全选
          </label>
          <span class="cart-col-info">商品信息</span>
          <span class="cart-col-price">单价</span>
          <span class="cart-col-qty">数量</span>
          <span class="cart-col-subtotal">小计</span>
          <span class="cart-col-op">操作</span>
        </div>

        <div
          v-for="item in cart.items"
          :key="item.id"
          class="cart-row"
          :class="{ 'cart-row-busy': busyId === item.id }"
        >
          <label class="cart-check">
            <input
              type="checkbox"
              :checked="item.selected"
              :disabled="busyId === item.id"
              @change="onToggleItem(item, $event)"
            />
          </label>
          <div class="cart-info">
            <RouterLink :to="'/item/' + item.productId" class="cart-thumb">
              <img :src="item.image" :alt="item.title" />
            </RouterLink>
            <div class="cart-info-text">
              <RouterLink :to="'/item/' + item.productId" class="cart-title">{{ item.title }}</RouterLink>
              <span class="cart-spec">{{ item.spec }}</span>
            </div>
          </div>
          <span class="cart-col-price">¥{{ formatPrice(item.price) }}</span>
          <div class="cart-col-qty">
            <div class="qty-stepper qty-stepper-sm">
              <button type="button" class="qty-btn" :disabled="busyId === item.id || item.quantity <= 1" @click="changeQuantity(item, item.quantity - 1)">−</button>
              <span class="qty-value">{{ item.quantity }}</span>
              <button type="button" class="qty-btn" :disabled="busyId === item.id || item.quantity >= 999" @click="changeQuantity(item, item.quantity + 1)">+</button>
            </div>
          </div>
          <span class="cart-col-subtotal price"><i>¥</i>{{ formatPrice(item.subtotal) }}</span>
          <span class="cart-col-op">
            <button type="button" class="link-btn cart-remove" :disabled="busyId === item.id" @click="removeItem(item)">删除</button>
          </span>
        </div>
      </div>

      <div class="cart-footer">
        <div class="cart-footer-left">
          <button
            type="button"
            class="link-btn cart-remove"
            :disabled="busyAll || cart.selectedItems.length === 0"
            @click="removeSelected"
          >
            删除选中
          </button>
        </div>
        <div class="cart-footer-right">
          <span class="cart-total-label">已选 <b>{{ cart.selectedItems.length }}</b> 件商品，合计：</span>
          <span class="price price-xl"><i>¥</i>{{ formatPrice(cart.selectedAmount) }}</span>
          <button
            type="button"
            class="btn btn-primary btn-lg cart-checkout"
            :disabled="cart.selectedItems.length === 0"
            @click="goCheckout"
          >
            去结算
          </button>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { AuthRequiredError, errorMessage } from '../api/http'
import type { CartItem } from '../api/types'
import { toastError, toastSuccess } from '../composables/toast'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import { formatPrice } from '../utils/format'

const cart = useCartStore()
const auth = useAuthStore()
const router = useRouter()
const busyId = ref<number | null>(null)
const busyAll = ref(false)

async function handleError(err: unknown) {
  if (err instanceof AuthRequiredError) {
    auth.logoutLocal()
    await auth.login('/cart')
    return
  }
  toastError(errorMessage(err))
}

onMounted(async () => {
  try {
    await cart.refresh()
  } catch (err) {
    await handleError(err)
  }
})

async function runItemAction(id: number, action: () => Promise<void>) {
  busyId.value = id
  try {
    await action()
  } catch (err) {
    await handleError(err)
  } finally {
    busyId.value = null
  }
}

function checkedOf(event: Event): boolean {
  return (event.target as HTMLInputElement).checked
}

function onToggleItem(item: CartItem, event: Event) {
  const checked = checkedOf(event)
  runItemAction(item.id, () => cart.setSelected(item.id, checked))
}

async function onToggleAll(event: Event) {
  const checked = checkedOf(event)
  busyAll.value = true
  try {
    await cart.selectAll(checked)
  } catch (err) {
    await handleError(err)
  } finally {
    busyAll.value = false
  }
}

function changeQuantity(item: CartItem, quantity: number) {
  runItemAction(item.id, () => cart.updateQuantity(item.id, quantity))
}

async function removeItem(item: CartItem) {
  await runItemAction(item.id, () => cart.remove(item.id))
  if (busyId.value === null) toastSuccess('已删除商品')
}

async function removeSelected() {
  busyAll.value = true
  try {
    await cart.removeSelected()
    toastSuccess('已删除选中商品')
  } catch (err) {
    await handleError(err)
  } finally {
    busyAll.value = false
  }
}

function goCheckout() {
  router.push({ path: '/checkout', query: { mode: 'cart' } })
}
</script>
