<template>
  <header class="site-header">
    <div class="topbar">
      <div class="container topbar-inner">
        <div class="topbar-left">
          <RouterLink to="/" class="topbar-link">青柠商城首页</RouterLink>
          <RouterLink to="/search" class="topbar-link">全部商品</RouterLink>
          <RouterLink to="/orders" class="topbar-link">我的订单</RouterLink>
          <RouterLink to="/member" class="topbar-link">会员中心</RouterLink>
        </div>
        <div class="topbar-right">
          <template v-if="auth.isLoggedIn">
            <RouterLink to="/member" class="topbar-user">
              <img :src="auth.avatar" alt="头像" class="topbar-avatar" />
              <span>{{ auth.displayName }}</span>
            </RouterLink>
            <button type="button" class="link-btn" @click="auth.logout()">退出登录</button>
          </template>
          <template v-else>
            <button type="button" class="link-btn topbar-login" @click="loginNow">亲，请登录</button>
            <span class="topbar-hint">登录后同步购物车与订单</span>
          </template>
        </div>
      </div>
    </div>

    <div class="header-main">
      <div class="container header-inner">
        <RouterLink to="/" class="logo">
          <img src="/images/logo.svg" alt="青柠商城" class="logo-img" />
          <span class="logo-text">青柠商城</span>
        </RouterLink>
        <form class="search-box" @submit.prevent="submitSearch">
          <input
            v-model="keyword"
            class="search-input"
            type="text"
            maxlength="60"
            placeholder="搜索宝贝、品牌、店铺"
            aria-label="搜索宝贝"
          />
          <button type="submit" class="search-btn">搜索</button>
        </form>
        <RouterLink to="/cart" class="cart-entry" aria-label="购物车">
          <span class="cart-entry-icon">🛒</span>
          <span class="cart-entry-text">购物车</span>
          <span v-if="cart.totalQuantity > 0" class="cart-badge">{{ cart.totalQuantity }}</span>
        </RouterLink>
      </div>
    </div>

    <nav class="main-nav">
      <div class="container nav-inner">
        <RouterLink to="/search" class="nav-link nav-link-all">全部商品</RouterLink>
        <RouterLink
          v-for="category in topCategories"
          :key="category.id"
          :to="{ path: '/search', query: { categoryId: category.id } }"
          class="nav-link"
        >
          <span class="nav-icon">{{ category.icon }}</span>
          <span>{{ category.name }}</span>
        </RouterLink>
      </div>
    </nav>
  </header>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchCategories } from '../api/mall'
import type { Category } from '../api/types'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

const keyword = ref(typeof route.query.keyword === 'string' ? route.query.keyword : '')
const topCategories = ref<Category[]>([])

onMounted(async () => {
  try {
    const categories = await fetchCategories()
    topCategories.value = categories.filter(category => category.parentId === 0).sort((a, b) => a.sort - b.sort)
  } catch {
    topCategories.value = []
  }
})

watch(
  () => route.query.keyword,
  value => {
    keyword.value = typeof value === 'string' ? value : ''
  }
)

function submitSearch() {
  const text = keyword.value.trim()
  router.push({ path: '/search', query: text ? { keyword: text } : {} })
}

async function loginNow() {
  await auth.login(route.fullPath)
}
</script>
