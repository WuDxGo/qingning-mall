<template>
  <div class="home-page">
    <section class="container home-hero">
      <aside class="hero-cats">
        <h3 class="hero-cats-title">商品分类</h3>
        <ul class="hero-cats-list">
          <li v-for="category in topCategories" :key="category.id">
            <RouterLink :to="{ path: '/search', query: { categoryId: category.id } }" class="hero-cat">
              <span class="hero-cat-icon">{{ category.icon }}</span>
              <span class="hero-cat-name">{{ category.name }}</span>
              <span class="hero-cat-arrow">›</span>
            </RouterLink>
          </li>
        </ul>
      </aside>
      <div class="hero-banner">
        <template v-if="banners.length > 0">
          <div
            v-for="(banner, index) in banners"
            :key="banner.id"
            class="banner-slide"
            :class="{ active: index === bannerIndex }"
            @click="openBanner(banner)"
          >
            <img :src="banner.image" :alt="banner.title" class="banner-image" />
            <div class="banner-caption">
              <h2>{{ banner.title }}</h2>
              <p>{{ banner.subtitle }}</p>
              <span class="banner-cta">立即逛逛 →</span>
            </div>
          </div>
          <div class="banner-dots">
            <button
              v-for="(banner, index) in banners"
              :key="banner.id"
              type="button"
              class="banner-dot"
              :class="{ active: index === bannerIndex }"
              :aria-label="'切换到第 ' + (index + 1) + ' 张'"
              @click.stop="bannerIndex = index"
            ></button>
          </div>
        </template>
        <div v-else class="banner-placeholder">精彩活动准备中…</div>
      </div>
    </section>

    <section v-if="hotKeywords.length > 0" class="container">
      <div class="home-hotwords">
        <span class="home-hotwords-label">热门搜索：</span>
        <button
          v-for="item in hotKeywords"
          :key="item.id"
          type="button"
          class="hotword"
          @click="searchKeyword(item.keyword)"
        >
          {{ item.keyword }}
        </button>
      </div>
    </section>

    <section v-if="loading" class="container home-state">正在加载首页数据…</section>
    <section v-else-if="error" class="container home-state">
      <p class="state-error">{{ error }}</p>
      <button type="button" class="btn btn-primary" @click="load">重新加载</button>
    </section>
    <template v-else-if="homeData">
      <section class="container home-section">
        <div class="section-head">
          <h2 class="section-title">为你推荐</h2>
          <RouterLink to="/search" class="section-more">查看更多 ›</RouterLink>
        </div>
        <div v-if="homeData.featured.length > 0" class="product-grid">
          <ProductCard v-for="product in homeData.featured" :key="product.id" :product="product" />
        </div>
        <p v-else class="state-empty">暂无推荐商品</p>
      </section>

      <section class="container home-section">
        <div class="section-head">
          <h2 class="section-title">热卖排行</h2>
          <RouterLink :to="{ path: '/search', query: { sort: 'sales' } }" class="section-more">按销量查看 ›</RouterLink>
        </div>
        <div v-if="homeData.hotSales.length > 0" class="product-grid product-grid-6">
          <ProductCard v-for="product in homeData.hotSales" :key="product.id" :product="product" />
        </div>
        <p v-else class="state-empty">暂无热卖商品</p>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import ProductCard from '../components/ProductCard.vue'
import { errorMessage } from '../api/http'
import { fetchHome } from '../api/mall'
import type { Banner, HomeView } from '../api/types'

const router = useRouter()
const homeData = ref<HomeView | null>(null)
const loading = ref(true)
const error = ref('')
const bannerIndex = ref(0)
let bannerTimer: number | undefined

const banners = computed<Banner[]>(() => homeData.value?.banners ?? [])
const topCategories = computed(() => (homeData.value?.categories ?? []).filter(category => category.parentId === 0))
const hotKeywords = computed(() => homeData.value?.hotKeywords ?? [])

async function load() {
  loading.value = true
  error.value = ''
  try {
    homeData.value = await fetchHome()
  } catch (err) {
    error.value = errorMessage(err)
  } finally {
    loading.value = false
  }
}

function stopTimer() {
  if (bannerTimer !== undefined) {
    window.clearInterval(bannerTimer)
    bannerTimer = undefined
  }
}

function startTimer() {
  stopTimer()
  const count = banners.value.length
  if (count > 1) {
    bannerTimer = window.setInterval(() => {
      bannerIndex.value = (bannerIndex.value + 1) % count
    }, 4500)
  }
}

function openBanner(banner: Banner) {
  if (banner.link) router.push(banner.link)
}

function searchKeyword(keyword: string) {
  router.push({ path: '/search', query: { keyword } })
}

watch(banners, () => {
  bannerIndex.value = 0
  startTimer()
})

onMounted(load)
onBeforeUnmount(stopTimer)
</script>
