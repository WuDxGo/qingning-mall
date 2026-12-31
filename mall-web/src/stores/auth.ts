import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { ApiError, AuthRequiredError, errorMessage, postForm } from '../api/http'
import { fetchUserInfo } from '../api/mall'
import {
  clearAuth,
  clearCachedProfile,
  getAccessToken,
  getCachedProfile,
  saveAuth,
  saveCachedProfile
} from '../api/session'
import type { TokenResponse, UserInfo } from '../api/types'

// 认证中心地址与客户端标识：公共 SPA 客户端 qingning-mall-spa，授权码 + PKCE。
const AUTHORIZE_ENDPOINT = 'http://localhost:9000/oauth2/authorize'
const CLIENT_ID = 'qingning-mall-spa'
const SCOPE = 'openid profile email read write'
const VERIFIER_KEY = 'qn_pkce_verifier'
const STATE_KEY = 'qn_oauth_state'
const RETURN_KEY = 'qn_oauth_return'

function base64Url(bytes: Uint8Array): string {
  let binary = ''
  bytes.forEach(byte => {
    binary += String.fromCharCode(byte)
  })
  return btoa(binary).replaceAll('+', '-').replaceAll('/', '_').replaceAll('=', '')
}

function randomToken(): string {
  const bytes = new Uint8Array(32)
  crypto.getRandomValues(bytes)
  return base64Url(bytes)
}

async function sha256Challenge(verifier: string): Promise<string> {
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier))
  return base64Url(new Uint8Array(digest))
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(getAccessToken())
  const profile = ref<UserInfo | null>(getCachedProfile<UserInfo>())
  const loadingProfile = ref(false)

  const isLoggedIn = computed(() => !!token.value)
  const displayName = computed(
    () => profile.value?.nickname || profile.value?.name || profile.value?.preferred_username || '青柠用户'
  )
  const avatar = computed(() => profile.value?.picture || '/images/avatar.svg')

  /** 以 localStorage 为准同步内存状态（令牌过期会被 getAccessToken 过滤掉）。 */
  function syncFromStorage() {
    token.value = getAccessToken()
    profile.value = getCachedProfile<UserInfo>()
  }

  /** 生成 PKCE 校验值并跳转到认证中心授权端点；returnTo 为登录后回到的前端路径。 */
  async function login(returnTo?: string) {
    const verifier = randomToken()
    const challenge = await sha256Challenge(verifier)
    const state = randomToken()
    sessionStorage.setItem(VERIFIER_KEY, verifier)
    sessionStorage.setItem(STATE_KEY, state)
    if (returnTo) sessionStorage.setItem(RETURN_KEY, returnTo)
    const params = new URLSearchParams({
      response_type: 'code',
      client_id: CLIENT_ID,
      scope: SCOPE,
      redirect_uri: window.location.origin + '/oauth/callback',
      state,
      code_challenge: challenge,
      code_challenge_method: 'S256'
    })
    window.location.assign(AUTHORIZE_ENDPOINT + '?' + params.toString())
  }

  /** 回调页用授权码换取令牌，成功后返回应跳转的路径。 */
  async function handleCallback(code: string, state: string): Promise<string> {
    const expectedState = sessionStorage.getItem(STATE_KEY)
    const verifier = sessionStorage.getItem(VERIFIER_KEY)
    sessionStorage.removeItem(STATE_KEY)
    sessionStorage.removeItem(VERIFIER_KEY)
    if (!expectedState || expectedState !== state) throw new Error('登录状态校验失败，请重新登录')
    if (!verifier) throw new Error('登录校验信息已失效，请重新登录')
    const response = await postForm<TokenResponse>('/oauth2/token', {
      grant_type: 'authorization_code',
      code,
      redirect_uri: window.location.origin + '/oauth/callback',
      client_id: CLIENT_ID,
      code_verifier: verifier
    })
    const expiresAt = Date.now() + Math.max(60, response.expires_in ?? 7200) * 1000 - 30000
    saveAuth({ accessToken: response.access_token, idToken: response.id_token, expiresAt, scope: response.scope })
    token.value = response.access_token
    await loadProfile()
    const returnTo = sessionStorage.getItem(RETURN_KEY) ?? '/'
    sessionStorage.removeItem(RETURN_KEY)
    return returnTo
  }

  /** 通过 /userinfo 拉取用户资料；令牌失效时清空本地登录态。 */
  async function loadProfile() {
    if (!getAccessToken()) return
    loadingProfile.value = true
    try {
      const info = await fetchUserInfo()
      profile.value = info
      saveCachedProfile(info)
    } catch (error) {
      if (error instanceof AuthRequiredError) logoutLocal()
      else if (!(error instanceof ApiError)) throw error
    } finally {
      loadingProfile.value = false
    }
  }

  function logoutLocal() {
    clearAuth()
    clearCachedProfile()
    token.value = null
    profile.value = null
  }

  /**
   * 退出当前商城登录态：清理本站令牌与资料并回到首页。
   * 认证中心 /connect/logout 在 oauth2-sso 侧因 ID Token 缺 sid 恒 400（SAS 7.2.1），
   * 不改动认证中心的前提下无法销毁 SSO 会话；再次登录时认证中心若仍有会话会直接签发授权码。
   */
  function logout() {
    logoutLocal()
    window.location.assign('/')
  }

  return {
    token,
    profile,
    loadingProfile,
    isLoggedIn,
    displayName,
    avatar,
    syncFromStorage,
    login,
    handleCallback,
    loadProfile,
    logoutLocal,
    logout,
    errorMessage
  }
})
