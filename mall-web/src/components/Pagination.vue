<template>
  <nav v-if="totalPages > 1" class="pagination" aria-label="分页">
    <button type="button" class="pager-btn" :disabled="page <= 1" @click="go(page - 1)">上一页</button>
    <template v-for="item in pages" :key="item.key">
      <span v-if="item.ellipsis" class="pager-ellipsis">…</span>
      <button
        v-else
        type="button"
        class="pager-btn"
        :class="{ active: item.page === page }"
        @click="go(item.page)"
      >
        {{ item.page }}
      </button>
    </template>
    <button type="button" class="pager-btn" :disabled="page >= totalPages" @click="go(page + 1)">下一页</button>
    <span class="pager-info">共 {{ totalPages }} 页</span>
  </nav>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ page: number; totalPages: number }>()
const emit = defineEmits<{ (event: 'change', page: number): void }>()

interface PageItem {
  key: string
  page: number
  ellipsis?: boolean
}

// 页数较多时只保留首尾与当前页附近的页码，中间用省略号占位。
const pages = computed<PageItem[]>(() => {
  const total = props.totalPages
  const current = props.page
  const result: PageItem[] = []
  const windowStart = Math.max(2, current - 1)
  const windowEnd = Math.min(total - 1, current + 1)
  result.push({ key: '1', page: 1 })
  if (windowStart > 2) result.push({ key: 'e1', page: 0, ellipsis: true })
  for (let p = windowStart; p <= windowEnd; p++) result.push({ key: String(p), page: p })
  if (windowEnd < total - 1) result.push({ key: 'e2', page: 0, ellipsis: true })
  result.push({ key: String(total), page: total })
  return result
})

function go(target: number) {
  if (target < 1 || target > props.totalPages || target === props.page) return
  emit('change', target)
}
</script>
