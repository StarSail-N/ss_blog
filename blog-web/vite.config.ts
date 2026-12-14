import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import path from 'path'

export default defineConfig({
  plugins: [
    vue(),
    // 自动按需引入 Element Plus 组件与 API，避免全量打包（体积从 1MB+ 降到按需）
    AutoImport({ resolvers: [ElementPlusResolver()] }),
    Components({ resolvers: [ElementPlusResolver()] })
  ],
  resolve: {
    alias: { '@': path.resolve(__dirname, 'src') }   // @ 指向 src，导入路径更短
  },
  server: {
    port: 5173,
    proxy: {
      // 开发期把 /api 代理到后端，避免 CORS 问题；生产由 Nginx 反代
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      // 本地开发时直接读后端落盘的上传目录，模拟 Nginx 的 /static/
      '/static': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    chunkSizeWarningLimit: 1500,
    rollupOptions: {
      output: {
        // 手动分包：ECharts、Element Plus 单独成块，公开站不加载后台代码
        manualChunks: {
          echarts: ['echarts'],
          element: ['element-plus'],
          editor: ['vditor']
        }
      }
    }
  }
})