<template>
  <div class="container callback-page">
    <div class="callback-card">
      <div v-if="status === 'loading'" class="callback-loading">
        <div class="spinner"></div>
        <p>正在完成登录，请稍候…</p>
      </div>
      <template v-else>
        <div class="callback-icon">⚠️</div>
        <h1 class="callback-title">登录失败</h1>
        <p class="callback-text">{{ message }}</p>
        <div class="callback-actions">
          <button type="button" class="btn btn-primary" @click="retry">重新登录</button>
          <RouterLink to="/" class="btn btn-ghost">返回首页</RouterLink>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { errorMessage } from '../api/http'
import { toastSuccess } from '../composables/toast'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const status = ref<'loading' | 'error'>('loading')
const message = ref('')

async function retry() {
  await auth.login('/')
}

onMounted(async () => {
  const error = typeof route.query.error === 'string' ? route.query.error : ''
  const errorDescription = typeof route.query.error_description === 'string' ? route.query.error_description : ''
  if (error) {
    status.value = 'error'
    message.value = errorDescription || error
    return
  }
  const code = typeof route.query.code === 'string' ? route.query.code : ''
  const state = typeof route.query.state === 'string' ? route.query.state : ''
  if (!code || !state) {
    status.value = 'error'
    message.value = '回调参数缺失，请重新登录'
    return
  }
  try {
    const returnTo = await auth.handleCallback(code, state)
    toastSuccess('登录成功')
    await router.replace(returnTo || '/')
  } catch (err) {
    status.value = 'error'
    message.value = errorMessage(err)
  }
})
</script>
