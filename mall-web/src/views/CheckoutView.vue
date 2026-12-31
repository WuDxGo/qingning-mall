<template>
  <div class="checkout-page container">
    <h1 class="page-title">确认订单</h1>

    <div v-if="initializing" class="search-state">正在准备订单…</div>

    <template v-else>
      <section class="checkout-section">
        <div class="checkout-section-head">
          <h2>收货地址</h2>
          <button type="button" class="btn btn-outline btn-sm" @click="openCreateForm">+ 新增地址</button>
        </div>
        <div v-if="loadingAddresses" class="checkout-hint">正在加载地址…</div>
        <div v-else-if="addresses.length === 0 && !showForm" class="checkout-hint">还没有收货地址，请先添加一个收货地址。</div>

        <div v-if="addresses.length > 0" class="address-grid">
          <div
            v-for="address in addresses"
            :key="address.id"
            class="address-card"
            :class="{ active: selectedAddressId === address.id }"
            @click="selectedAddressId = address.id"
          >
            <div class="address-card-head">
              <input
                type="radio"
                name="address"
                :checked="selectedAddressId === address.id"
                @change="selectedAddressId = address.id"
              />
              <span class="address-receiver">{{ address.receiver }}</span>
              <span class="address-phone">{{ address.phone }}</span>
              <span v-if="address.isDefault" class="tag tag-red">默认</span>
              <span v-if="address.tag" class="tag">{{ address.tag }}</span>
            </div>
            <p class="address-text">{{ address.province }} {{ address.city }} {{ address.district }} {{ address.detail }}</p>
            <div class="address-actions" @click.stop>
              <button
                v-if="!address.isDefault"
                type="button"
                class="link-btn"
                :disabled="busyAddressId === address.id"
                @click="makeDefault(address)"
              >
                设为默认
              </button>
              <button type="button" class="link-btn" @click="openEditForm(address)">编辑</button>
              <button
                type="button"
                class="link-btn link-danger"
                :disabled="busyAddressId === address.id"
                @click="removeAddress(address)"
              >
                删除
              </button>
            </div>
          </div>
        </div>

        <form v-if="showForm" class="address-form" @submit.prevent="saveAddress">
          <h3 class="address-form-title">{{ editingId === null ? '新增收货地址' : '编辑收货地址' }}</h3>
          <div class="form-grid">
            <label class="form-field"><span>收货人</span><input v-model="form.receiver" type="text" maxlength="20" placeholder="姓名" /></label>
            <label class="form-field"><span>手机号</span><input v-model="form.phone" type="text" maxlength="11" placeholder="11 位手机号" /></label>
            <label class="form-field"><span>省份</span><input v-model="form.province" type="text" maxlength="20" placeholder="如 浙江省" /></label>
            <label class="form-field"><span>城市</span><input v-model="form.city" type="text" maxlength="20" placeholder="如 杭州市" /></label>
            <label class="form-field"><span>区县</span><input v-model="form.district" type="text" maxlength="20" placeholder="如 西湖区" /></label>
            <label class="form-field"><span>标签</span><input v-model="form.tag" type="text" maxlength="10" placeholder="家 / 公司（选填）" /></label>
          </div>
          <label class="form-field form-field-wide">
            <span>详细地址</span>
            <input v-model="form.detail" type="text" maxlength="100" placeholder="街道、门牌号等" />
          </label>
          <label class="form-check"><input v-model="form.isDefault" type="checkbox" /> 设为默认收货地址</label>
          <p v-if="formError" class="form-error">{{ formError }}</p>
          <div class="form-actions">
            <button type="submit" class="btn btn-primary" :disabled="savingAddress">
              {{ savingAddress ? '保存中…' : '保存地址' }}
            </button>
            <button type="button" class="btn btn-ghost" @click="showForm = false">取消</button>
          </div>
        </form>
      </section>

      <section class="checkout-section">
        <div class="checkout-section-head">
          <h2>商品清单</h2>
          <span class="checkout-hint-inline">共 {{ lineItems.length }} 种商品</span>
        </div>
        <div v-if="lineItems.length === 0" class="checkout-hint">
          没有可结算的商品，<RouterLink to="/search" class="link-orange">去挑选宝贝</RouterLink>
        </div>
        <div v-else class="checkout-items">
          <div v-for="line in lineItems" :key="line.key" class="checkout-item">
            <img :src="line.image" :alt="line.title" class="checkout-item-img" />
            <div class="checkout-item-info">
              <div class="checkout-item-title">{{ line.title }}</div>
              <div class="checkout-item-spec">{{ line.spec }}</div>
            </div>
            <span class="checkout-item-price">¥{{ formatPrice(line.price) }} × {{ line.quantity }}</span>
            <span class="checkout-item-subtotal price">¥{{ formatPrice(line.subtotal) }}</span>
          </div>
        </div>
        <label class="form-field form-field-wide checkout-remark">
          <span>订单备注</span>
          <input v-model="remark" type="text" maxlength="200" placeholder="选填，给卖家留言" />
        </label>
      </section>

      <div class="checkout-summary">
        <div class="summary-row"><span>商品总额</span><span>¥{{ formatPrice(totalAmount) }}</span></div>
        <div class="summary-row">
          <span>运费（满 99 包邮）</span>
          <span>{{ freight === 0 ? '免运费' : '¥' + formatPrice(freight) }}</span>
        </div>
        <div class="summary-row summary-total">
          <span>应付总额</span>
          <span class="price price-xl"><i>¥</i>{{ formatPrice(payAmount) }}</span>
        </div>
        <button
          type="button"
          class="btn btn-primary btn-lg btn-block"
          :disabled="submitting || lineItems.length === 0"
          @click="submitOrder"
        >
          {{ submitting ? '提交中…' : '提交订单' }}
        </button>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { AuthRequiredError, errorMessage } from '../api/http'
import {
  createAddress,
  createOrder,
  deleteAddress,
  fetchAddresses,
  setDefaultAddress,
  updateAddress
} from '../api/mall'
import type { Address, AddressRequest, CreateOrderRequest, DirectBuyItem } from '../api/types'
import { toastError, toastSuccess } from '../composables/toast'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import { formatPrice } from '../utils/format'

const DIRECT_BUY_KEY = 'qn_direct_buy'
const PHONE_PATTERN = /^1[3-9][0-9]{9}$/

interface CheckoutLine {
  key: string
  cartItemId?: number
  productId: number
  skuId: number
  title: string
  spec: string
  image: string
  price: number
  quantity: number
  subtotal: number
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()

const mode = computed<'cart' | 'direct'>(() => (route.query.mode === 'direct' ? 'direct' : 'cart'))
const initializing = ref(true)
const directItems = ref<DirectBuyItem[]>([])
const addresses = ref<Address[]>([])
const loadingAddresses = ref(false)
const selectedAddressId = ref<number | null>(null)
const busyAddressId = ref<number | null>(null)
const showForm = ref(false)
const editingId = ref<number | null>(null)
const formError = ref('')
const savingAddress = ref(false)
const remark = ref('')
const submitting = ref(false)

function emptyForm(): AddressRequest {
  return { receiver: '', phone: '', province: '', city: '', district: '', detail: '', tag: '', isDefault: false }
}

const form = reactive<AddressRequest>(emptyForm())

const lineItems = computed<CheckoutLine[]>(() => {
  if (mode.value === 'cart') {
    return cart.selectedItems.map(item => ({
      key: 'cart-' + item.id,
      cartItemId: item.id,
      productId: item.productId,
      skuId: item.skuId,
      title: item.title,
      spec: item.spec,
      image: item.image,
      price: item.price,
      quantity: item.quantity,
      subtotal: item.subtotal
    }))
  }
  return directItems.value.map(item => ({
    key: 'direct-' + item.skuId,
    productId: item.productId,
    skuId: item.skuId,
    title: item.title,
    spec: item.spec,
    image: item.image,
    price: item.price,
    quantity: item.quantity,
    subtotal: item.price * item.quantity
  }))
})

const totalAmount = computed(() => lineItems.value.reduce((sum, line) => sum + line.subtotal, 0))
const freight = computed(() => (totalAmount.value <= 0 || totalAmount.value >= 99 ? 0 : 8))
const payAmount = computed(() => totalAmount.value + freight.value)

function readDirectBuy(): DirectBuyItem[] {
  try {
    const raw = sessionStorage.getItem(DIRECT_BUY_KEY)
    if (!raw) return []
    const parsed = JSON.parse(raw) as DirectBuyItem[]
    if (!Array.isArray(parsed)) return []
    return parsed.filter(
      item =>
        item &&
        typeof item.productId === 'number' &&
        typeof item.skuId === 'number' &&
        typeof item.quantity === 'number' &&
        item.quantity > 0
    )
  } catch {
    return []
  }
}

async function handleAuthError(err: unknown): Promise<boolean> {
  if (err instanceof AuthRequiredError) {
    auth.logoutLocal()
    await auth.login('/checkout?mode=' + mode.value)
    return true
  }
  return false
}

async function loadAddresses() {
  loadingAddresses.value = true
  try {
    addresses.value = await fetchAddresses()
    if (!selectedAddressId.value || !addresses.value.some(item => item.id === selectedAddressId.value)) {
      selectedAddressId.value = (addresses.value.find(item => item.isDefault) ?? addresses.value[0])?.id ?? null
    }
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  } finally {
    loadingAddresses.value = false
  }
}

function openCreateForm() {
  Object.assign(form, emptyForm())
  editingId.value = null
  formError.value = ''
  showForm.value = true
}

function openEditForm(address: Address) {
  Object.assign(form, {
    receiver: address.receiver,
    phone: address.phone,
    province: address.province,
    city: address.city,
    district: address.district,
    detail: address.detail,
    tag: address.tag,
    isDefault: address.isDefault
  })
  editingId.value = address.id
  formError.value = ''
  showForm.value = true
}

function validateAddress(): string {
  if (!form.receiver.trim()) return '请填写收货人'
  if (!PHONE_PATTERN.test(form.phone.trim())) return '请填写正确的 11 位手机号'
  if (!form.province.trim() || !form.city.trim() || !form.district.trim()) return '请填写完整的省、市、区县'
  if (!form.detail.trim()) return '请填写详细地址'
  return ''
}

async function saveAddress() {
  const message = validateAddress()
  if (message) {
    formError.value = message
    return
  }
  savingAddress.value = true
  formError.value = ''
  const payload: AddressRequest = {
    receiver: form.receiver.trim(),
    phone: form.phone.trim(),
    province: form.province.trim(),
    city: form.city.trim(),
    district: form.district.trim(),
    detail: form.detail.trim(),
    tag: (form.tag ?? '').trim(),
    isDefault: form.isDefault ?? false
  }
  const previousIds = new Set(addresses.value.map(item => item.id))
  const wasEditing = editingId.value !== null
  try {
    const list = wasEditing ? await updateAddress(editingId.value as number, payload) : await createAddress(payload)
    addresses.value = list
    if (wasEditing) {
      if (!selectedAddressId.value || !list.some(item => item.id === selectedAddressId.value)) {
        selectedAddressId.value = (list.find(item => item.isDefault) ?? list[0])?.id ?? null
      }
    } else {
      const created = list.find(item => !previousIds.has(item.id))
      selectedAddressId.value = created?.id ?? (list.find(item => item.isDefault) ?? list[0])?.id ?? null
    }
    showForm.value = false
    editingId.value = null
    toastSuccess(wasEditing ? '地址已更新' : '地址已添加')
  } catch (err) {
    if (await handleAuthError(err)) return
    formError.value = errorMessage(err)
  } finally {
    savingAddress.value = false
  }
}

async function makeDefault(address: Address) {
  busyAddressId.value = address.id
  try {
    addresses.value = await setDefaultAddress(address.id)
    selectedAddressId.value = address.id
    toastSuccess('已设为默认地址')
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  } finally {
    busyAddressId.value = null
  }
}

async function removeAddress(address: Address) {
  busyAddressId.value = address.id
  try {
    addresses.value = await deleteAddress(address.id)
    if (selectedAddressId.value === address.id) {
      selectedAddressId.value = (addresses.value.find(item => item.isDefault) ?? addresses.value[0])?.id ?? null
    }
    toastSuccess('地址已删除')
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  } finally {
    busyAddressId.value = null
  }
}

async function submitOrder() {
  if (lineItems.value.length === 0) {
    toastError('没有可结算的商品')
    return
  }
  if (selectedAddressId.value === null) {
    toastError('请先添加并选择收货地址')
    return
  }
  submitting.value = true
  const addressId = selectedAddressId.value
  const note = remark.value.trim() || undefined
  try {
    const payload: CreateOrderRequest =
      mode.value === 'cart'
        ? {
            cartItemIds: lineItems.value.map(line => line.cartItemId).filter((id): id is number => typeof id === 'number'),
            addressId,
            remark: note
          }
        : {
            items: lineItems.value.map(line => ({ productId: line.productId, skuId: line.skuId, quantity: line.quantity })),
            addressId,
            remark: note
          }
    const order = await createOrder(payload)
    if (mode.value === 'direct') sessionStorage.removeItem(DIRECT_BUY_KEY)
    cart.refresh().catch(() => undefined)
    toastSuccess('下单成功，请尽快完成支付')
    router.replace('/orders/' + order.id)
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    if (mode.value === 'cart') await cart.refresh()
    else directItems.value = readDirectBuy()
  } catch (err) {
    if (await handleAuthError(err)) return
    toastError(errorMessage(err))
  }
  await loadAddresses()
  initializing.value = false
})
</script>
