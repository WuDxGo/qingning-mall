<template>
  <div class="order-detail-page container">
    <nav class="breadcrumb">
      <RouterLink to="/orders">我的订单</RouterLink>
      <span class="breadcrumb-sep">›</span>
      <span class="breadcrumb-current">订单详情</span>
    </nav>

    <div v-if="loading" class="search-state">正在加载订单…</div>
    <div v-else-if="error" class="search-state">
      <p class="state-error">{{ error }}</p>
      <button type="button" class="btn btn-primary" @click="load">重新加载</button>
    </div>

    <template v-else-if="order">
      <div class="order-detail-head">
        <div>
          <h1 class="order-detail-title">订单号：{{ order.id }}</h1>
          <p class="order-detail-time">下单时间：{{ formatDateTime(order.createdAt) }}</p>
        </div>
        <span class="order-status order-status-lg" :class="'status-' + order.status">{{ order.statusText }}</span>
      </div>

      <div class="order-detail-grid">
        <section class="detail-card">
          <h2 class="detail-card-title">收货信息</h2>
          <p>{{ order.receiver }}　{{ order.phone }}</p>
          <p>{{ order.address }}</p>
          <p v-if="order.remark" class="order-remark">备注：{{ order.remark }}</p>
        </section>
        <section class="detail-card">
          <h2 class="detail-card-title">订单进度</h2>
          <ul class="timeline">
            <li><span>创建订单</span><span>{{ formatDateTime(order.createdAt) }}</span></li>
            <li v-if="order.paidAt"><span>支付成功</span><span>{{ formatDateTime(order.paidAt) }}</span></li>
            <li v-if="order.shippedAt"><span>商家发货</span><span>{{ formatDateTime(order.shippedAt) }}</span></li>
            <li v-if="order.finishedAt"><span>确认收货</span><span>{{ formatDateTime(order.finishedAt) }}</span></li>
            <li v-if="order.canceledAt"><span>订单取消</span><span>{{ formatDateTime(order.canceledAt) }}</span></li>
          </ul>
        </section>
      </div>

      <section class="detail-card">
        <h2 class="detail-card-title">商品清单</h2>
        <div class="checkout-items">
          <div v-for="item in order.items" :key="item.id" class="checkout-item">
            <img :src="item.image" :alt="item.title" class="checkout-item-img" />
            <div class="checkout-item-info">
              <RouterLink :to="'/item/' + item.productId" class="checkout-item-title">{{ item.title }}</RouterLink>
              <div class="checkout-item-spec">{{ item.spec }}</div>
            </div>
            <span class="checkout-item-price">¥{{ formatPrice(item.price) }} × {{ item.quantity }}</span>
            <span class="checkout-item-subtotal price">¥{{ formatPrice(item.subtotal) }}</span>
          </div>
        </div>
        <div class="order-amounts">
          <div class="summary-row"><span>商品总额</span><span>¥{{ formatPrice(order.totalAmount) }}</span></div>
          <div class="summary-row">
            <span>运费</span>
            <span>{{ order.freight === 0 ? '免运费' : '¥' + formatPrice(order.freight) }}</span>
          </div>
          <div class="summary-row summary-total">
            <span>实付款</span>
            <span class="price price-xl"><i>¥</i>{{ formatPrice(order.payAmount) }}</span>
          </div>
        </div>
      </section>

      <div class="order-detail-actions">
        <RouterLink to="/orders" class="btn btn-ghost">返回订单列表</RouterLink>
        <button
          v-if="order.status === 'PENDING_PAYMENT'"
          type="button"
          class="btn btn-primary btn-lg"
          :disabled="busy"
          @click="act('pay')"
        >
          立即支付
        </button>
        <button
          v-if="order.status === 'PENDING_PAYMENT'"
          type="button"
          class="btn btn-ghost btn-lg"
          :disabled="busy"
          @click="act('cancel')"
        >
          取消订单
        </button>
        <button
          v-if="order.status === 'PENDING_SHIPMENT'"
          type="button"
          class="btn btn-outline btn-lg"
          :disabled="busy"
          @click="act('ship')"
        >
          模拟发货（演示）
        </button>
        <button
          v-if="order.status === 'PENDING_RECEIPT'"
          type="button"
          class="btn btn-primary btn-lg"
          :disabled="busy"
          @click="act('confirm')"
        >
          确认收货
        </button>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { AuthRequiredError, errorMessage } from '../api/http'
import { cancelOrder, confirmOrder, fetchOrder, payOrder, shipOrder } from '../api/mall'
import type { OrderDetail } from '../api/types'
import { toastError, toastSuccess } from '../composables/toast'
import { useAuthStore } from '../stores/auth'
import { formatDateTime, formatPrice } from '../utils/format'

type OrderAction = 'pay' | 'ship' | 'confirm' | 'cancel'

const route = useRoute()
const auth = useAuthStore()
const order = ref<OrderDetail | null>(null)
const loading = ref(true)
const error = ref('')
const busy = ref(false)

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
    order.value = await fetchOrder(String(route.params.id))
  } catch (err) {
    if (await handleAuthError(err)) return
    error.value = errorMessage(err)
    order.value = null
  } finally {
    loading.value = false
  }
}

async function act(action: OrderAction) {
  const current = order.value
  if (!current) return
  busy.value = true
  try {
    if (action === 'pay') {
      order.value = await payOrder(current.id)
      toastSuccess('支付成功')
    } else if (action === 'ship') {
      order.value = await shipOrder(current.id)
      toastSuccess('已发货（演示）')
    } else if (action === 'confirm') {
      order.value = await confirmOrder(current.id)
      toastSuccess('确认收货成功')
    } else {
      order.value = await cancelOrder(current.id)
      toastSuccess('订单已取消')
    }
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  } finally {
    busy.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    if (route.name === 'order-detail') load()
  },
  { immediate: true }
)
</script>
