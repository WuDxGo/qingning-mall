<template>
  <div class="member-page container">
    <h1 class="page-title">会员中心</h1>
    <div class="member-grid">
      <section class="detail-card member-profile">
        <div class="member-avatar-wrap">
          <img :src="auth.avatar" alt="头像" class="member-avatar" />
        </div>
        <h2 class="member-name">{{ auth.displayName }}</h2>
        <p class="member-username">@{{ auth.profile?.preferred_username ?? auth.profile?.sub ?? '-' }}</p>
        <dl class="member-info">
          <div><dt>用户名</dt><dd>{{ auth.profile?.sub ?? '—' }}</dd></div>
          <div><dt>昵称</dt><dd>{{ auth.profile?.nickname ?? '—' }}</dd></div>
          <div><dt>邮箱</dt><dd>{{ auth.profile?.email ?? '—' }}</dd></div>
          <div><dt>手机号</dt><dd>{{ auth.profile?.phone_number ?? '—' }}</dd></div>
          <div><dt>性别</dt><dd>{{ auth.profile?.gender ?? '—' }}</dd></div>
        </dl>
        <div class="member-actions">
          <button
            type="button"
            class="btn btn-outline btn-sm"
            :disabled="auth.loadingProfile"
            @click="refreshProfile"
          >
            {{ auth.loadingProfile ? '刷新中…' : '刷新资料' }}
          </button>
          <button type="button" class="btn btn-ghost btn-sm" @click="auth.logout()">退出登录</button>
        </div>
      </section>

      <div class="member-main">
        <section class="detail-card">
          <h2 class="detail-card-title">我的订单</h2>
          <div class="member-order-grid">
            <RouterLink
              v-for="entry in orderEntries"
              :key="entry.key"
              :to="{ path: '/orders', query: entry.query }"
              class="member-order-entry"
            >
              <span class="member-order-count">{{ entry.count }}</span>
              <span class="member-order-label">{{ entry.label }}</span>
            </RouterLink>
          </div>
        </section>
        <section class="detail-card">
          <h2 class="detail-card-title">快捷入口</h2>
          <div class="member-links">
            <RouterLink to="/cart" class="btn btn-outline">我的购物车（{{ cart.totalQuantity }}）</RouterLink>
            <RouterLink to="/orders" class="btn btn-outline">全部订单</RouterLink>
            <RouterLink to="/search" class="btn btn-outline">继续逛逛</RouterLink>
          </div>
        </section>
        <section class="detail-card">
          <h2 class="detail-card-title">登录方式</h2>
          <p class="member-note">
            当前账号通过 oauth2-sso 统一认证中心登录（OAuth2 授权码 + PKCE 公共客户端 qingning-mall-spa）。
            令牌有效期约 2 小时，过期后会自动跳转认证中心重新授权。
          </p>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchOrderCounts } from '../api/mall'
import type { OrderCounts } from '../api/types'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'

const auth = useAuthStore()
const cart = useCartStore()
const counts = ref<OrderCounts | null>(null)

const orderEntries = computed(() => [
  { key: 'PENDING_PAYMENT', label: '待付款', count: counts.value?.pendingPayment ?? 0, query: { status: 'PENDING_PAYMENT' } },
  { key: 'PENDING_SHIPMENT', label: '待发货', count: counts.value?.pendingShipment ?? 0, query: { status: 'PENDING_SHIPMENT' } },
  { key: 'PENDING_RECEIPT', label: '待收货', count: counts.value?.pendingReceipt ?? 0, query: { status: 'PENDING_RECEIPT' } },
  { key: 'COMPLETED', label: '已完成', count: counts.value?.completed ?? 0, query: { status: 'COMPLETED' } },
  { key: 'CANCELED', label: '已取消', count: counts.value?.canceled ?? 0, query: { status: 'CANCELED' } },
  { key: 'ALL', label: '全部订单', count: counts.value?.all ?? 0, query: {} }
])

async function refreshProfile() {
  await auth.loadProfile()
}

onMounted(async () => {
  try {
    counts.value = await fetchOrderCounts()
  } catch {
    counts.value = null
  }
  if (auth.isLoggedIn) await auth.loadProfile()
})
</script>
