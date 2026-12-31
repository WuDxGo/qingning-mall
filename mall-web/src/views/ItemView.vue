<template>
  <div class="item-page container">
    <nav v-if="product" class="breadcrumb">
      <RouterLink to="/">首页</RouterLink>
      <span class="breadcrumb-sep">›</span>
      <RouterLink :to="{ path: '/search', query: { categoryId: product.categoryId } }">{{ product.categoryName }}</RouterLink>
      <span class="breadcrumb-sep">›</span>
      <span class="breadcrumb-current">{{ product.title }}</span>
    </nav>

    <div v-if="loading" class="search-state">正在加载宝贝…</div>
    <div v-else-if="error" class="search-state">
      <p class="state-error">{{ error }}</p>
      <button type="button" class="btn btn-primary" @click="load">重新加载</button>
    </div>
    <template v-else-if="product">
      <div class="item-main">
        <div class="item-gallery">
          <div class="gallery-main">
            <img :src="mainImage" :alt="product.title" />
          </div>
          <div class="gallery-thumbs">
            <button
              v-for="(image, index) in product.images"
              :key="index"
              type="button"
              class="gallery-thumb"
              :class="{ active: mainImage === image }"
              @click="mainImage = image"
            >
              <img :src="image" :alt="product.title + ' 图 ' + (index + 1)" />
            </button>
          </div>
        </div>

        <div class="item-info">
          <h1 class="item-title">{{ product.title }}</h1>
          <p class="item-subtitle">{{ product.subtitle }}</p>
          <div v-if="product.tags.length > 0" class="item-tags">
            <span v-for="tag in product.tags" :key="tag" class="tag tag-orange">{{ tag }}</span>
          </div>

          <div class="item-price-panel">
            <div class="price-row">
              <span class="price-label">促销价</span>
              <span class="price price-xl"><i>¥</i>{{ formatPrice(currentPrice) }}</span>
              <span v-if="product.originalPrice > currentPrice" class="price-original">¥{{ formatPrice(product.originalPrice) }}</span>
            </div>
            <div class="price-meta">
              <span>销量 {{ product.sales }}</span>
              <span>库存 {{ currentStock }} 件</span>
            </div>
          </div>

          <div class="item-row">
            <span class="item-row-label">运费</span>
            <span class="item-row-value">满 99 元包邮，不足 99 元运费 8 元</span>
          </div>
          <div class="item-row">
            <span class="item-row-label">{{ specName }}</span>
            <div class="sku-list">
              <button
                v-for="sku in product.skus"
                :key="sku.id"
                type="button"
                class="sku-btn"
                :class="{ active: selectedSkuId === sku.id, disabled: sku.stock <= 0 }"
                :disabled="sku.stock <= 0"
                @click="selectSku(sku)"
              >
                {{ sku.specValue }}
                <span v-if="sku.stock <= 0" class="sku-soldout">缺货</span>
              </button>
            </div>
          </div>
          <div class="item-row">
            <span class="item-row-label">数量</span>
            <div class="qty-stepper">
              <button type="button" class="qty-btn" :disabled="quantity <= 1" @click="changeQuantity(-1)">−</button>
              <input
                v-model.number="quantity"
                class="qty-input"
                type="number"
                min="1"
                :max="maxQuantity"
                @change="normalizeQuantity"
              />
              <button type="button" class="qty-btn" :disabled="quantity >= maxQuantity" @click="changeQuantity(1)">+</button>
            </div>
            <span class="qty-hint">最多购买 {{ maxQuantity }} 件</span>
          </div>

          <div class="item-actions">
            <button type="button" class="btn btn-primary btn-lg" :disabled="adding" @click="buyNow">立即购买</button>
            <button type="button" class="btn btn-orange btn-lg" :disabled="adding" @click="addToCart">
              {{ adding ? '加入中…' : '加入购物车' }}
            </button>
          </div>

          <ul v-if="product.services.length > 0" class="item-services">
            <li v-for="service in product.services" :key="service">✓ {{ service }}</li>
          </ul>

          <div class="item-shop">
            <span class="item-shop-icon">🏪</span>
            <div>
              <div class="item-shop-name">{{ product.shopName }}</div>
              <div class="item-shop-loc">{{ product.shopLocation }}</div>
            </div>
          </div>
        </div>
      </div>

      <div class="item-detail">
        <div class="item-detail-main">
          <div class="detail-tabs">
            <button type="button" class="detail-tab" :class="{ active: activeTab === 'desc' }" @click="activeTab = 'desc'">宝贝详情</button>
            <button type="button" class="detail-tab" :class="{ active: activeTab === 'attrs' }" @click="activeTab = 'attrs'">规格参数</button>
            <button type="button" class="detail-tab" :class="{ active: activeTab === 'reviews' }" @click="activeTab = 'reviews'">
              用户评价（{{ product.reviews.length }}）
            </button>
          </div>

          <div v-if="activeTab === 'desc'" class="detail-desc">
            <p class="detail-text">{{ product.detailText }}</p>
            <img
              v-for="(image, index) in product.detailImages"
              :key="index"
              :src="image"
              class="detail-image"
              :alt="product.title + ' 详情图 ' + (index + 1)"
              loading="lazy"
            />
          </div>

          <table v-else-if="activeTab === 'attrs'" class="attr-table">
            <tbody>
              <tr v-for="attr in product.attributes" :key="attr.name">
                <th>{{ attr.name }}</th>
                <td>{{ attr.value }}</td>
              </tr>
            </tbody>
          </table>

          <div v-else class="review-list">
            <p v-if="product.reviews.length === 0" class="state-empty">暂无评价</p>
            <div v-for="review in product.reviews" :key="review.id" class="review-item">
              <div class="review-head">
                <span class="review-user">{{ review.userName }}</span>
                <span class="review-stars">{{ stars(review.rating) }}</span>
              </div>
              <p class="review-content">{{ review.content }}</p>
              <div class="review-meta">
                <span>{{ review.spec }}</span>
                <span>{{ formatDateTime(review.createdAt) }}</span>
              </div>
            </div>
          </div>
        </div>

        <aside class="item-detail-side">
          <h3 class="side-title">猜你喜欢</h3>
          <div class="side-recommend">
            <RouterLink
              v-for="item in product.recommend"
              :key="item.id"
              :to="'/item/' + item.id"
              class="side-recommend-item"
            >
              <img :src="item.image" :alt="item.title" />
              <div class="side-recommend-title">{{ item.title }}</div>
              <div class="price"><i>¥</i>{{ formatPrice(item.price) }}</div>
            </RouterLink>
          </div>
        </aside>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { AuthRequiredError, errorMessage } from '../api/http'
import { fetchProduct } from '../api/mall'
import type { DirectBuyItem, ProductDetail, Sku } from '../api/types'
import { toastError, toastSuccess } from '../composables/toast'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import { formatDateTime, formatPrice } from '../utils/format'

const DIRECT_BUY_KEY = 'qn_direct_buy'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

const product = ref<ProductDetail | null>(null)
const loading = ref(true)
const error = ref('')
const selectedSkuId = ref<number | null>(null)
const mainImage = ref('')
const quantity = ref(1)
const adding = ref(false)
const activeTab = ref<'desc' | 'attrs' | 'reviews'>('desc')

const selectedSku = computed<Sku | null>(
  () => product.value?.skus.find(sku => sku.id === selectedSkuId.value) ?? null
)
const specName = computed(() => product.value?.skus[0]?.specName ?? '规格')
const currentPrice = computed(() => selectedSku.value?.price ?? product.value?.price ?? 0)
const currentStock = computed(() => selectedSku.value?.stock ?? product.value?.stock ?? 0)
const maxQuantity = computed(() => Math.max(1, Math.min(currentStock.value, 9999)))

async function load() {
  loading.value = true
  error.value = ''
  try {
    const detail = await fetchProduct(String(route.params.id))
    product.value = detail
    const firstAvailable = detail.skus.find(sku => sku.stock > 0) ?? detail.skus[0] ?? null
    selectedSkuId.value = firstAvailable?.id ?? null
    mainImage.value = firstAvailable?.image || detail.images[0] || ''
    quantity.value = 1
    activeTab.value = 'desc'
  } catch (err) {
    error.value = errorMessage(err)
    product.value = null
  } finally {
    loading.value = false
  }
}

function selectSku(sku: Sku) {
  if (sku.stock <= 0) return
  selectedSkuId.value = sku.id
  if (sku.image) mainImage.value = sku.image
  normalizeQuantity()
}

function normalizeQuantity() {
  const value = Number(quantity.value)
  if (!Number.isFinite(value)) {
    quantity.value = 1
    return
  }
  quantity.value = Math.min(maxQuantity.value, Math.max(1, Math.floor(value)))
}

function changeQuantity(delta: number) {
  quantity.value = Math.min(maxQuantity.value, Math.max(1, quantity.value + delta))
}

function stars(rating: number): string {
  const safe = Math.max(0, Math.min(5, Math.round(rating)))
  return '★'.repeat(safe) + '☆'.repeat(5 - safe)
}

async function handleAuthError(err: unknown): Promise<boolean> {
  if (err instanceof AuthRequiredError) {
    auth.logoutLocal()
    await auth.login(route.fullPath)
    return true
  }
  return false
}

async function addToCart() {
  if (!product.value) return
  const sku = selectedSku.value
  if (!sku) {
    toastError('请选择商品规格')
    return
  }
  if (sku.stock <= 0) {
    toastError('该规格暂时缺货')
    return
  }
  if (!auth.isLoggedIn) {
    await auth.login(route.fullPath)
    return
  }
  adding.value = true
  try {
    await cart.add(product.value.id, sku.id, quantity.value)
    toastSuccess('已加入购物车')
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  } finally {
    adding.value = false
  }
}

async function buyNow() {
  if (!product.value) return
  const sku = selectedSku.value
  if (!sku) {
    toastError('请选择商品规格')
    return
  }
  if (sku.stock <= 0) {
    toastError('该规格暂时缺货')
    return
  }
  const item: DirectBuyItem = {
    productId: product.value.id,
    skuId: sku.id,
    quantity: quantity.value,
    title: product.value.title,
    spec: sku.specName + ': ' + sku.specValue,
    image: sku.image || product.value.images[0] || '',
    price: sku.price
  }
  sessionStorage.setItem(DIRECT_BUY_KEY, JSON.stringify([item]))
  if (!auth.isLoggedIn) {
    await auth.login('/checkout?mode=direct')
    return
  }
  router.push({ path: '/checkout', query: { mode: 'direct' } })
}

watch(
  () => route.params.id,
  () => {
    if (route.name === 'item') load()
  },
  { immediate: true }
)
</script>
