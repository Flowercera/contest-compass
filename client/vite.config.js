import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    proxy: {
      // agent 服务单独指向 Python 后端，必须放在 /api 之前
      '/api/v1': { target: 'http://127.0.0.1:8001', changeOrigin: true },
      '/api': 'http://localhost:8080'
    }
  }
})
