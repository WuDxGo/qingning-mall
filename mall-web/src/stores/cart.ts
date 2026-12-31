import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import * as mall from '../api/mall'
import type { CartView } from '../api/types'

const EMPTY_CART: CartView = { items: [], totalQuantity: 0, selectedAmount: 0, allSelected: false }

export const useCartStore = defineStore('cart', () => {
  const cart = ref<CartView>({ ...EMPTY_CART, items: [] })
  const loading = ref(false)

  const items = computed(() => cart.value.items)
  const totalQuantity = computed(() => cart.value.totalQuantity)
  const selectedAmount = computed(() => cart.value.selectedAmount)
  const allSelected = computed(() => cart.value.allSelected)
  const selectedItems = computed(() => cart.value.items.filter(item => item.selected))

  function apply(view: CartView) {
    cart.value = view
  }

  async function refresh() {
    loading.value = true
    try {
      apply(await mall.fetchCart())
    } finally {
      loading.value = false
    }
  }

  async function add(productId: number, skuId: number, quantity: number) {
    apply(await mall.addCartItem(productId, skuId, quantity))
  }

  async function updateQuantity(id: number, quantity: number) {
    apply(await mall.updateCartItem(id, { quantity }))
  }

  async function setSelected(id: number, selected: boolean) {
    apply(await mall.updateCartItem(id, { selected }))
  }

  async function selectAll(selected: boolean) {
    apply(await mall.selectAllCart(selected))
  }

  async function remove(id: number) {
    apply(await mall.removeCartItem(id))
  }

  async function removeSelected() {
    apply(await mall.removeSelectedCart())
  }

  function reset() {
    cart.value = { ...EMPTY_CART, items: [] }
  }

  return {
    cart,
    loading,
    items,
    totalQuantity,
    selectedAmount,
    allSelected,
    selectedItems,
    refresh,
    add,
    updateQuantity,
    setSelected,
    selectAll,
    remove,
    removeSelected,
    reset
  }
})
