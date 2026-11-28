import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 本地开发：npm run dev 启动在 5173，/api 代理到本机 8080 的 Spring Boot
export default defineConfig({
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    chunkSizeWarningLimit: 1500,
  },
})
