<template>
  <div class="search-page container">
    <div class="search-layout">
      <aside class="search-sidebar">
        <div class="sidebar-block">
          <h3 class="sidebar-title">商品分类</h3>
          <ul class="category-tree">
            <li>
              <button
                type="button"
                class="category-node category-node-all"
                :class="{ active: categoryId === undefined }"
                @click="selectCategory(undefined)"
              >
                全部类目
              </button>
            </li>
            <li v-for="parent in topCategories" :key="parent.id" class="category-group">
              <button
                type="button"
                class="category-node category-node-parent"
                :class="{ active: categoryId === parent.id || isChildActive(parent.id) }"
                @click="selectCategory(parent.id)"
              >
                <span>{{ parent.icon }}</span>
                <span>{{ parent.name }}</span>
                <span v-if="childrenOf(parent.id).length > 0" class="category-arrow">
                  {{ isGroupOpen(parent.id) ? '▾' : '›' }}
                </span>
              </button>
              <ul v-if="isGroupOpen(parent.id)" class="category-children">
                <li v-for="child in childrenOf(parent.id)" :key="child.id">
                  <button
                    type="button"
                    class="category-node category-node-child"
                    :class="{ active: categoryId === child.id }"
                    @click="selectCategory(child.id)"
                  >
                    {{ child.name }}
                  </button>
                </li>
              </ul>
            </li>
          </ul>
        </div>
      </aside>

      <section class="search-content">
        <div class="search-summary">
          <h1 class="search-title">
            <template v-if="keyword">搜索 “{{ keyword }}”</template>
            <template v-else-if="activeCategoryName">{{ activeCategoryName }}</template>
            <template v-else>全部商品</template>
          </h1>
          <span v-if="result" class="search-count">共 {{ result.total }} 件宝贝</span>
        </div>

        <div class="search-toolbar">
          <div class="sort-tabs">
            <button
              v-for="tab in sortTabs"
              :key="tab.key"
              type="button"
              class="sort-tab"
              :class="{ active: sort === tab.key }"
              @click="applyQuery({ sort: tab.key === 'default' ? undefined : tab.key })"
            >
              {{ tab.label }}
            </button>
            <button
              type="button"
              class="sort-tab"
              :class="{ active: sort === 'price_asc' || sort === 'price_desc' }"
              @click="togglePriceSort"
            >
              价格 <span class="sort-arrow">{{ sort === 'price_desc' ? '↓' : '↑' }}</span>
            </button>
          </div>
          <form class="price-filter" @submit.prevent="applyPriceFilter">
            <input v-model="priceMinInput" class="price-input" type="number" min="0" step="1" placeholder="最低价" aria-label="最低价" />
            <span class="price-sep">—</span>
            <input v-model="priceMaxInput" class="price-input" type="number" min="0" step="1" placeholder="最高价" aria-label="最高价" />
            <button type="submit" class="btn btn-outline btn-sm">确定</button>
            <button type="button" class="btn btn-ghost btn-sm" @click="resetPriceFilter">重置</button>
          </form>
        </div>

        <div v-if="loading" class="search-state">正在加载宝贝…</div>
        <div v-else-if="error" class="search-state">
          <p class="state-error">{{ error }}</p>
          <button type="button" class="btn btn-primary" @click="load">重新加载</button>
        </div>
        <template v-else-if="result">
          <div v-if="result.items.length > 0" class="product-grid product-grid-4">
            <ProductCard v-for="product in result.items" :key="product.id" :product="product" />
          </div>
          <div v-else class="search-empty">
            <p class="search-empty-title">没有找到相关宝贝</p>
            <p class="search-empty-text">换个关键词或调整筛选条件试试吧</p>
            <button type="button" class="btn btn-primary" @click="clearFilters">清除筛选条件</button>
          </div>
          <Pagination :page="result.page" :total-pages="result.totalPages" @change="changePage" />
        </template>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Pagination from '../components/Pagination.vue'
import ProductCard from '../components/ProductCard.vue'
import { errorMessage } from '../api/http'
import { fetchCategories, searchProducts } from '../api/mall'
import type { Category, PageResult, ProductSummary } from '../api/types'
import { toastError } from '../composables/toast'

const PAGE_SIZE = 24

const route = useRoute()
const router = useRouter()

const categories = ref<Category[]>([])
const result = ref<PageResult<ProductSummary> | null>(null)
const loading = ref(false)
const error = ref('')
const priceMinInput = ref('')
const priceMaxInput = ref('')

const keyword = computed(() => (typeof route.query.keyword === 'string' ? route.query.keyword.trim() : ''))
const categoryId = computed(() => {
  const value = Number(route.query.categoryId)
  return Number.isFinite(value) && value > 0 ? value : undefined
})
const sort = computed(() => (typeof route.query.sort === 'string' && route.query.sort ? route.query.sort : 'default'))
const minPrice = computed(() => parsePrice(route.query.minPrice))
const maxPrice = computed(() => parsePrice(route.query.maxPrice))
const page = computed(() => {
  const value = Number(route.query.page)
  return Number.isFinite(value) && value >= 1 ? Math.floor(value) : 1
})

const sortTabs = [
  { key: 'default', label: '综合' },
  { key: 'sales', label: '销量' },
  { key: 'new', label: '新品' }
]

const topCategories = computed(() => categories.value.filter(item => item.parentId === 0).sort((a, b) => a.sort - b.sort))
const activeCategoryName = computed(() => {
  if (categoryId.value === undefined) return ''
  return categories.value.find(item => item.id === categoryId.value)?.name ?? ''
})

function parsePrice(value: unknown): number | undefined {
  if (typeof value !== 'string' || value === '') return undefined
  const parsed = Number(value)
  return Number.isFinite(parsed) && parsed >= 0 ? parsed : undefined
}

function childrenOf(parentId: number): Category[] {
  return categories.value.filter(item => item.parentId === parentId).sort((a, b) => a.sort - b.sort)
}

function isChildActive(parentId: number): boolean {
  return childrenOf(parentId).some(child => child.id === categoryId.value)
}

/** 只展开当前选中类目所在分组，避免侧栏被全部子类目拉得过长。 */
function isGroupOpen(parentId: number): boolean {
  return categoryId.value === parentId || isChildActive(parentId)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    result.value = await searchProducts({
      keyword: keyword.value || undefined,
      categoryId: categoryId.value,
      sort: sort.value,
      minPrice: minPrice.value,
      maxPrice: maxPrice.value,
      page: page.value,
      size: PAGE_SIZE
    })
  } catch (err) {
    error.value = errorMessage(err)
    result.value = null
  } finally {
    loading.value = false
  }
}

/** 以当前 query 为基线合并改动，未显式传 page 时回到第一页。 */
function applyQuery(patch: Record<string, string | undefined>) {
  const next: Record<string, string> = {}
  for (const [key, value] of Object.entries(route.query)) {
    if (typeof value === 'string' && value !== '') next[key] = value
  }
  for (const [key, value] of Object.entries(patch)) {
    if (value === undefined || value === '') delete next[key]
    else next[key] = value
  }
  if (!('page' in patch)) delete next.page
  router.push({ path: '/search', query: next })
}

function selectCategory(id: number | undefined) {
  applyQuery({ categoryId: id === undefined ? undefined : String(id) })
}

function togglePriceSort() {
  applyQuery({ sort: sort.value === 'price_asc' ? 'price_desc' : 'price_asc' })
}

function applyPriceFilter() {
  const min = priceMinInput.value === '' ? undefined : Number(priceMinInput.value)
  const max = priceMaxInput.value === '' ? undefined : Number(priceMaxInput.value)
  if (min !== undefined && (!Number.isFinite(min) || min < 0)) {
    toastError('请输入正确的最低价')
    return
  }
  if (max !== undefined && (!Number.isFinite(max) || max < 0)) {
    toastError('请输入正确的最高价')
    return
  }
  if (min !== undefined && max !== undefined && min > max) {
    toastError('最低价不能高于最高价')
    return
  }
  applyQuery({
    minPrice: min === undefined ? undefined : String(min),
    maxPrice: max === undefined ? undefined : String(max)
  })
}

/** 清空价格输入并移除 URL 中的价格条件，其余筛选保持不变。 */
function resetPriceFilter() {
  priceMinInput.value = ''
  priceMaxInput.value = ''
  applyQuery({ minPrice: undefined, maxPrice: undefined })
}

function changePage(target: number) {
  applyQuery({ page: String(target) })
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function clearFilters() {
  router.push({ path: '/search' })
}

onMounted(async () => {
  try {
    categories.value = await fetchCategories()
  } catch {
    categories.value = []
  }
})

watch(
  () => route.query,
  () => {
    priceMinInput.value = minPrice.value === undefined ? '' : String(minPrice.value)
    priceMaxInput.value = maxPrice.value === undefined ? '' : String(maxPrice.value)
    if (route.path === '/search') load()
  },
  { immediate: true }
)
</script>
