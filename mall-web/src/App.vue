<template>
  <div class="app-shell">
    <SiteHeader />
    <main class="app-main">
      <RouterView />
    </main>
    <SiteFooter />
    <ToastHost />
  </div>
</template>

<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { RouterView } from 'vue-router'
import SiteHeader from './components/SiteHeader.vue'
import SiteFooter from './components/SiteFooter.vue'
import ToastHost from './components/ToastHost.vue'
import { useAuthStore } from './stores/auth'
import { useCartStore } from './stores/cart'

const auth = useAuthStore()
const cart = useCartStore()

onMounted(async () => {
  auth.syncFromStorage()
  if (auth.isLoggedIn) {
    await auth.loadProfile()
  }
})

// 登录态变化时同步购物车：登录后拉取，退出后清空。
watch(
  () => auth.isLoggedIn,
  loggedIn => {
    if (loggedIn) cart.refresh().catch(() => undefined)
    else cart.reset()
  },
  { immediate: true }
)
</script>
