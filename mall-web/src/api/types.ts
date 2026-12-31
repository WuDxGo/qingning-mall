// 与后端 DTO 一一对应的类型定义（字段名保持与 Java record 序列化结果一致）。

export interface Banner {
  id: number
  title: string
  subtitle: string
  image: string
  link: string
  sort: number
}

export interface Category {
  id: number
  parentId: number
  name: string
  icon: string
  sort: number
}

export interface HotKeyword {
  id: number
  keyword: string
}

export interface ProductSummary {
  id: number
  title: string
  subtitle: string
  price: number
  originalPrice: number
  sales: number
  image: string
  tags: string[]
  shopName: string
  location: string
}

export interface HomeView {
  banners: Banner[]
  categories: Category[]
  hotKeywords: HotKeyword[]
  featured: ProductSummary[]
  hotSales: ProductSummary[]
}

export interface ProductAttribute {
  name: string
  value: string
}

export interface Sku {
  id: number
  productId: number
  specName: string
  specValue: string
  price: number
  stock: number
  image: string
}

export interface Review {
  id: number
  userName: string
  rating: number
  content: string
  spec: string
  createdAt: string
}

export interface ProductDetail {
  id: number
  categoryId: number
  categoryName: string
  title: string
  subtitle: string
  price: number
  originalPrice: number
  sales: number
  stock: number
  images: string[]
  tags: string[]
  shopName: string
  shopLocation: string
  attributes: ProductAttribute[]
  skus: Sku[]
  services: string[]
  detailText: string
  detailImages: string[]
  reviews: Review[]
  recommend: ProductSummary[]
}

export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  size: number
  totalPages: number
}

export interface CartItem {
  id: number
  productId: number
  skuId: number
  title: string
  spec: string
  image: string
  price: number
  quantity: number
  selected: boolean
  subtotal: number
}

export interface CartView {
  items: CartItem[]
  totalQuantity: number
  selectedAmount: number
  allSelected: boolean
}

export interface AddCartRequest {
  productId: number
  skuId: number
  quantity: number
}

export interface UpdateCartRequest {
  quantity?: number
  selected?: boolean
}

export interface Address {
  id: number
  receiver: string
  phone: string
  province: string
  city: string
  district: string
  detail: string
  tag: string
  isDefault: boolean
}

export interface AddressRequest {
  receiver: string
  phone: string
  province: string
  city: string
  district: string
  detail: string
  tag?: string
  isDefault?: boolean
}

export type OrderStatus = 'PENDING_PAYMENT' | 'PENDING_SHIPMENT' | 'PENDING_RECEIPT' | 'COMPLETED' | 'CANCELED'

export interface OrderSummary {
  id: string
  status: OrderStatus
  statusText: string
  payAmount: number
  itemCount: number
  firstTitle: string
  firstImage: string
  createdAt: string
}

export interface OrderItem {
  id: number
  productId: number
  skuId: number
  title: string
  spec: string
  image: string
  price: number
  quantity: number
  subtotal: number
}

export interface OrderDetail {
  id: string
  status: OrderStatus
  statusText: string
  totalAmount: number
  freight: number
  payAmount: number
  receiver: string
  phone: string
  address: string
  remark: string
  createdAt: string
  paidAt: string | null
  shippedAt: string | null
  finishedAt: string | null
  canceledAt: string | null
  items: OrderItem[]
}

export interface OrderCounts {
  pendingPayment: number
  pendingShipment: number
  pendingReceipt: number
  completed: number
  canceled: number
  all: number
}

export interface OrderItemRequest {
  productId: number
  skuId: number
  quantity: number
}

export interface CreateOrderRequest {
  cartItemIds?: number[]
  items?: OrderItemRequest[]
  addressId: number
  remark?: string
}

export interface UserInfo {
  sub: string
  preferred_username?: string
  name?: string
  nickname?: string
  email?: string
  phone_number?: string
  picture?: string
  gender?: string
}

export interface TokenResponse {
  access_token: string
  id_token?: string
  token_type: string
  expires_in: number
  scope?: string
}

export interface DirectBuyItem {
  productId: number
  skuId: number
  quantity: number
  title: string
  spec: string
  image: string
  price: number
}
