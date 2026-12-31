import { getAccessToken } from './session'

/** 统一的接口错误：status 为 HTTP 状态码，0 表示网络不可达。 */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

/** 401 单独建模，界面据此触发 OAuth 登录而不是普通报错。 */
export class AuthRequiredError extends ApiError {
  constructor() {
    super(401, '登录已失效，请重新登录')
    this.name = 'AuthRequiredError'
  }
}

export type QueryValue = string | number | boolean | undefined | null

export interface RequestOptions {
  method?: string
  body?: unknown
  query?: Record<string, QueryValue>
  auth?: boolean
}

function buildUrl(path: string, query?: Record<string, QueryValue>): string {
  if (!query) return path
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== null && value !== '') params.set(key, String(value))
  }
  const qs = params.toString()
  return qs ? path + '?' + qs : path
}

function extractMessage(payload: unknown): string | null {
  if (payload && typeof payload === 'object' && 'message' in payload) {
    const message = (payload as { message?: unknown }).message
    if (typeof message === 'string' && message.trim()) return message
  }
  if (typeof payload === 'string' && payload.trim()) return payload.slice(0, 200)
  return null
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  const token = getAccessToken()
  if (token && options.auth !== false) headers.Authorization = 'Bearer ' + token
  let body: string | undefined
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json'
    body = JSON.stringify(options.body)
  }
  let response: Response
  try {
    response = await fetch(buildUrl(path, options.query), {
      method: options.method ?? 'GET',
      headers,
      body
    })
  } catch {
    throw new ApiError(0, '网络异常，请检查服务是否已启动')
  }
  if (response.status === 401) throw new AuthRequiredError()
  const text = await response.text()
  let payload: unknown = null
  if (text) {
    try {
      payload = JSON.parse(text)
    } catch {
      payload = text
    }
  }
  if (!response.ok) {
    throw new ApiError(response.status, extractMessage(payload) ?? '请求失败（' + response.status + '）')
  }
  return payload as T
}

/** 表单方式调用令牌端点（OAuth2 规范要求 application/x-www-form-urlencoded）。 */
export async function postForm<T>(path: string, form: Record<string, string>): Promise<T> {
  const body = new URLSearchParams()
  for (const [key, value] of Object.entries(form)) body.set(key, value)
  let response: Response
  try {
    response = await fetch(path, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded', Accept: 'application/json' },
      body
    })
  } catch {
    throw new ApiError(0, '网络异常，请检查认证服务是否已启动')
  }
  const text = await response.text()
  let payload: unknown = null
  if (text) {
    try {
      payload = JSON.parse(text)
    } catch {
      payload = text
    }
  }
  if (!response.ok) {
    const err = payload && typeof payload === 'object' ? (payload as { error_description?: string; error?: string }) : null
    throw new ApiError(response.status, err?.error_description ?? err?.error ?? '登录失败（' + response.status + '）')
  }
  return payload as T
}

/** 把任意异常转成适合提示给用户的文案。 */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message
  if (error instanceof Error) return error.message
  return '操作失败，请稍后重试'
}
