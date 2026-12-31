import { request } from './http'
import type {
  Address,
  AddressRequest,
  CartView,
  Category,
  CreateOrderRequest,
  HomeView,
  OrderCounts,
  OrderDetail,
  OrderSummary,
  PageResult,
  ProductDetail,
  ProductSummary,
  UserInfo
} from './types'

// 商品浏览是公开能力，不携带令牌，便于未登录用户浏览。
export function fetchHome(): Promise<HomeView> {
  return request<HomeView>('/api/home', { auth: false })
}

export function fetchCategories(): Promise<Category[]> {
  return request<Category[]>('/api/categories', { auth: false })
}

export interface ProductSearchParams {
  keyword?: string
  categoryId?: number
  sort?: string
  minPrice?: number
  maxPrice?: number
  page?: number
  size?: number
}

export function searchProducts(params: ProductSearchParams): Promise<PageResult<ProductSummary>> {
  return request<PageResult<ProductSummary>>('/api/products', {
    auth: false,
    query: {
      keyword: params.keyword,
      categoryId: params.categoryId,
      sort: params.sort,
      minPrice: params.minPrice,
      maxPrice: params.maxPrice,
      page: params.page,
      size: params.size
    }
  })
}

export function fetchProduct(id: number | string): Promise<ProductDetail> {
  return request<ProductDetail>('/api/products/' + id, { auth: false })
}

export function fetchUserInfo(): Promise<UserInfo> {
  return request<UserInfo>('/userinfo')
}

// ============ 购物车 ============
export function fetchCart(): Promise<CartView> {
  return request<CartView>('/api/cart')
}

export function addCartItem(productId: number, skuId: number, quantity: number): Promise<CartView> {
  return request<CartView>('/api/cart/items', { method: 'POST', body: { productId, skuId, quantity } })
}

export function updateCartItem(id: number, patch: { quantity?: number; selected?: boolean }): Promise<CartView> {
  return request<CartView>('/api/cart/items/' + id, { method: 'PUT', body: patch })
}

export function removeCartItem(id: number): Promise<CartView> {
  return request<CartView>('/api/cart/items/' + id, { method: 'DELETE' })
}

export function selectAllCart(selected: boolean): Promise<CartView> {
  return request<CartView>('/api/cart/select-all', { method: 'PUT', body: { selected } })
}

export function removeSelectedCart(): Promise<CartView> {
  return request<CartView>('/api/cart/selected', { method: 'DELETE' })
}

// ============ 收货地址 ============
// Jackson 对 record 的 boolean 分量 isDefault 可能序列化为 default，这里统一归一化，界面只认 isDefault。
interface RawAddress extends Omit<Address, 'isDefault'> {
  isDefault?: boolean
  default?: boolean
}

function normalizeAddress(raw: RawAddress): Address {
  const { default: legacyDefault, ...rest } = raw
  return { ...rest, isDefault: raw.isDefault ?? legacyDefault ?? false }
}

function normalizeAddresses(list: RawAddress[]): Address[] {
  return list.map(normalizeAddress)
}

export async function fetchAddresses(): Promise<Address[]> {
  return normalizeAddresses(await request<RawAddress[]>('/api/addresses'))
}

export async function createAddress(payload: AddressRequest): Promise<Address[]> {
  return normalizeAddresses(await request<RawAddress[]>('/api/addresses', { method: 'POST', body: payload }))
}

export async function updateAddress(id: number, payload: AddressRequest): Promise<Address[]> {
  return normalizeAddresses(await request<RawAddress[]>('/api/addresses/' + id, { method: 'PUT', body: payload }))
}

export async function deleteAddress(id: number): Promise<Address[]> {
  return normalizeAddresses(await request<RawAddress[]>('/api/addresses/' + id, { method: 'DELETE' }))
}

export async function setDefaultAddress(id: number): Promise<Address[]> {
  return normalizeAddresses(await request<RawAddress[]>('/api/addresses/' + id + '/default', { method: 'PUT' }))
}

// ============ 订单 ============
export function createOrder(payload: CreateOrderRequest): Promise<OrderDetail> {
  return request<OrderDetail>('/api/orders', { method: 'POST', body: payload })
}

export function listOrders(params: { status?: string; page?: number; size?: number }): Promise<PageResult<OrderSummary>> {
  return request<PageResult<OrderSummary>>('/api/orders', {
    query: { status: params.status, page: params.page, size: params.size }
  })
}

export function fetchOrderCounts(): Promise<OrderCounts> {
  return request<OrderCounts>('/api/orders/counts')
}

export function fetchOrder(id: string): Promise<OrderDetail> {
  return request<OrderDetail>('/api/orders/' + encodeURIComponent(id))
}

export function payOrder(id: string): Promise<OrderDetail> {
  return request<OrderDetail>('/api/orders/' + encodeURIComponent(id) + '/pay', { method: 'POST' })
}

export function shipOrder(id: string): Promise<OrderDetail> {
  return request<OrderDetail>('/api/orders/' + encodeURIComponent(id) + '/ship', { method: 'POST' })
}

export function confirmOrder(id: string): Promise<OrderDetail> {
  return request<OrderDetail>('/api/orders/' + encodeURIComponent(id) + '/confirm', { method: 'POST' })
}

export function cancelOrder(id: string): Promise<OrderDetail> {
  return request<OrderDetail>('/api/orders/' + encodeURIComponent(id) + '/cancel', { method: 'POST' })
}
