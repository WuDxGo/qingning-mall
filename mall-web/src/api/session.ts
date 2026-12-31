// 本地令牌与用户资料的读写集中在这里，http 层与 Pinia store 共用，避免循环依赖。
export interface StoredAuth {
  accessToken: string
  idToken?: string
  expiresAt: number
  scope?: string
}

const AUTH_KEY = 'qn_mall_auth'
const PROFILE_KEY = 'qn_mall_profile'

export function getAuth(): StoredAuth | null {
  try {
    const raw = localStorage.getItem(AUTH_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as StoredAuth
    if (!parsed || typeof parsed.accessToken !== 'string') return null
    return parsed
  } catch {
    return null
  }
}

/** 过期令牌视为未登录，让请求触发 401 并走重新登录流程。 */
export function getAccessToken(): string | null {
  const auth = getAuth()
  if (!auth) return null
  if (Date.now() >= auth.expiresAt) return null
  return auth.accessToken
}

export function saveAuth(auth: StoredAuth): void {
  localStorage.setItem(AUTH_KEY, JSON.stringify(auth))
}

export function clearAuth(): void {
  localStorage.removeItem(AUTH_KEY)
}

export function getCachedProfile<T>(): T | null {
  try {
    const raw = localStorage.getItem(PROFILE_KEY)
    return raw ? (JSON.parse(raw) as T) : null
  } catch {
    return null
  }
}

export function saveCachedProfile(profile: unknown): void {
  localStorage.setItem(PROFILE_KEY, JSON.stringify(profile))
}

export function clearCachedProfile(): void {
  localStorage.removeItem(PROFILE_KEY)
}
