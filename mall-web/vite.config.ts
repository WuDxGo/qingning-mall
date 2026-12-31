import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// 前端所有 /api、OAuth 端点都经 Vite 代理到网关，浏览器侧只看到同源地址，避免跨域与令牌泄露。
// 网关地址默认 http://localhost:8080，可用环境变量 MALL_GATEWAY_URL 覆盖（例如本机 8080 被占用时）。
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', 'MALL_')
  const gateway = env.MALL_GATEWAY_URL || 'http://localhost:8080'
  return {
    plugins: [vue()],
    server: {
      host: 'localhost',
      port: 5174,
      strictPort: true,
      proxy: {
        '/api': { target: gateway, changeOrigin: true },
        '/oauth2': { target: gateway, changeOrigin: true },
        '/userinfo': { target: gateway, changeOrigin: true },
        '/.well-known': { target: gateway, changeOrigin: true },
        '/connect': { target: gateway, changeOrigin: true }
      }
    }
  }
})
