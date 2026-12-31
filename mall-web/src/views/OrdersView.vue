<template>
  <div class="orders-page container">
    <h1 class="page-title">我的订单</h1>

    <div class="order-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        type="button"
        class="order-tab"
        :class="{ active: status === tab.key }"
        @click="changeStatus(tab.key)"
      >
        {{ tab.label }}
        <span v-if="tabCount(tab.key) > 0" class="order-tab-count">{{ tabCount(tab.key) }}</span>
      </button>
    </div>

    <div v-if="loading" class="search-state">正在加载订单…</div>
    <div v-else-if="error" class="search-state">
      <p class="state-error">{{ error }}</p>
      <button type="button" class="btn btn-primary" @click="load">重新加载</button>
    </div>
    <div v-else-if="orders.length === 0" class="cart-empty">
      <div class="cart-empty-icon">📦</div>
      <p class="cart-empty-title">暂无相关订单</p>
      <p class="cart-empty-text">快去挑选心仪的宝贝吧</p>
      <RouterLink to="/search" class="btn btn-primary">去逛逛</RouterLink>
    </div>

    <template v-else>
      <div class="order-list">
        <article v-for="order in orders" :key="order.id" class="order-card">
          <header class="order-card-head">
            <span class="order-no">订单号：{{ order.id }}</span>
            <span class="order-time">{{ formatDateTime(order.createdAt) }}</span>
            <span class="order-status" :class="'status-' + order.status">{{ order.statusText }}</span>
          </header>
          <div class="order-card-body">
            <RouterLink :to="'/orders/' + order.id" class="order-thumb">
              <img :src="order.firstImage" :alt="order.firstTitle" />
            </RouterLink>
            <div class="order-info">
              <RouterLink :to="'/orders/' + order.id" class="order-title">{{ order.firstTitle }}</RouterLink>
              <span class="order-count">共 {{ order.itemCount }} 件商品</span>
            </div>
            <div class="order-amount">
              <span class="order-amount-label">实付款</span>
              <span class="price price-lg"><i>¥</i>{{ formatPrice(order.payAmount) }}</span>
            </div>
            <div class="order-actions">
              <RouterLink :to="'/orders/' + order.id" class="btn btn-outline btn-sm">查看详情</RouterLink>
              <button
                v-if="order.status === 'PENDING_PAYMENT'"
                type="button"
                class="btn btn-primary btn-sm"
                :disabled="busyId === order.id"
                @click="act(order, 'pay')"
              >
                去支付
              </button>
              <button
                v-if="order.status === 'PENDING_PAYMENT'"
                type="button"
                class="btn btn-ghost btn-sm"
                :disabled="busyId === order.id"
                @click="act(order, 'cancel')"
              >
                取消订单
              </button>
              <button
                v-if="order.status === 'PENDING_SHIPMENT'"
                type="button"
                class="btn btn-outline btn-sm"
                :disabled="busyId === order.id"
                @click="act(order, 'ship')"
              >
                模拟发货
              </button>
              <button
                v-if="order.status === 'PENDING_RECEIPT'"
                type="button"
                class="btn btn-primary btn-sm"
                :disabled="busyId === order.id"
                @click="act(order, 'confirm')"
              >
                确认收货
              </button>
            </div>
          </div>
        </article>
      </div>
      <Pagination :page="page" :total-pages="totalPages" @change="changePage" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import Pagination from '../components/Pagination.vue'
import { AuthRequiredError, errorMessage } from '../api/http'
import { cancelOrder, confirmOrder, fetchOrderCounts, listOrders, payOrder, shipOrder } from '../api/mall'
import type { OrderCounts, OrderSummary } from '../api/types'
import { toastError, toastSuccess } from '../composables/toast'
import { useAuthStore } from '../stores/auth'
import { formatDateTime, formatPrice } from '../utils/format'

type OrderAction = 'pay' | 'ship' | 'confirm' | 'cancel'

const PAGE_SIZE = 10

const tabs = [
  { key: 'ALL', label: '全部' },
  { key: 'PENDING_PAYMENT', label: '待付款' },
  { key: 'PENDING_SHIPMENT', label: '待发货' },
  { key: 'PENDING_RECEIPT', label: '待收货' },
  { key: 'COMPLETED', label: '已完成' },
  { key: 'CANCELED', label: '已取消' }
]

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const orders = ref<OrderSummary[]>([])
const counts = ref<OrderCounts | null>(null)
const totalPages = ref(1)
const loading = ref(true)
const error = ref('')
const busyId = ref<string | null>(null)

const status = computed(() => (typeof route.query.status === 'string' && route.query.status ? route.query.status : 'ALL'))
const page = computed(() => {
  const value = Number(route.query.page)
  return Number.isFinite(value) && value >= 1 ? Math.floor(value) : 1
})

function tabCount(key: string): number {
  const value = counts.value
  if (!value) return 0
  if (key === 'ALL') return value.all
  if (key === 'PENDING_PAYMENT') return value.pendingPayment
  if (key === 'PENDING_SHIPMENT') return value.pendingShipment
  if (key === 'PENDING_RECEIPT') return value.pendingReceipt
  if (key === 'COMPLETED') return value.completed
  if (key === 'CANCELED') return value.canceled
  return 0
}

async function handleAuthError(err: unknown): Promise<boolean> {
  if (err instanceof AuthRequiredError) {
    auth.logoutLocal()
    await auth.login(route.fullPath)
    return true
  }
  return false
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [pageResult, countResult] = await Promise.all([
      listOrders({ status: status.value === 'ALL' ? undefined : status.value, page: page.value, size: PAGE_SIZE }),
      fetchOrderCounts()
    ])
    orders.value = pageResult.items
    totalPages.value = pageResult.totalPages
    counts.value = countResult
  } catch (err) {
    if (await handleAuthError(err)) return
    error.value = errorMessage(err)
  } finally {
    loading.value = false
  }
}

function changeStatus(key: string) {
  router.push({ path: '/orders', query: key === 'ALL' ? {} : { status: key } })
}

function changePage(target: number) {
  router.push({
    path: '/orders',
    query: { ...(status.value === 'ALL' ? {} : { status: status.value }), page: String(target) }
  })
}

async function act(order: OrderSummary, action: OrderAction) {
  busyId.value = order.id
  try {
    if (action === 'pay') {
      await payOrder(order.id)
      toastSuccess('支付成功')
    } else if (action === 'ship') {
      await shipOrder(order.id)
      toastSuccess('已发货（演示）')
    } else if (action === 'confirm') {
      await confirmOrder(order.id)
      toastSuccess('确认收货成功')
    } else {
      await cancelOrder(order.id)
      toastSuccess('订单已取消')
    }
    await load()
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  } finally {
    busyId.value = null
  }
}

watch(
  () => route.query,
  () => {
    if (route.path === '/orders') load()
  },
  { immediate: true }
)
</script>
