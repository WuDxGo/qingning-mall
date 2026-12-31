<template>
  <RouterLink :to="'/item/' + product.id" class="product-card">
    <div class="product-card-cover">
      <img :src="product.image" :alt="product.title" loading="lazy" />
    </div>
    <div class="product-card-body">
      <h3 class="product-card-title">{{ product.title }}</h3>
      <p class="product-card-subtitle">{{ product.subtitle }}</p>
      <div v-if="product.tags.length > 0" class="product-card-tags">
        <span v-for="tag in product.tags.slice(0, 2)" :key="tag" class="tag tag-orange">{{ tag }}</span>
      </div>
      <div class="product-card-price">
        <span class="price"><i>¥</i>{{ formatPrice(product.price) }}</span>
        <span v-if="product.originalPrice > product.price" class="price-original">¥{{ formatPrice(product.originalPrice) }}</span>
      </div>
      <div class="product-card-meta">
        <span>已售 {{ product.sales }}</span>
        <span class="product-card-shop">{{ product.location }}</span>
      </div>
    </div>
  </RouterLink>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import type { ProductSummary } from '../api/types'
import { formatPrice } from '../utils/format'

defineProps<{ product: ProductSummary }>()
</script>
