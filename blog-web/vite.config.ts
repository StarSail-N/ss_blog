import { defineConfig } from 'vite'
import { resolve } from 'node:path'
import vue from '@vitejs/plugin-vue'

import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

export default defineConfig({
  plugins: [
    vue(),
    // 自动按需引入 Element Plus 组件与 API，避免全量打包（体积从 1MB+ 降到按需）
    AutoImport({ resolvers: [ElementPlusResolver()] }),
    Components({ resolvers: [ElementPlusResolver()] })
  ],
  resolve: {
    // @ 指向 src；用 import.meta.dirname（Node 20.11+）避免 Vite 8 native configLoader 的 __dirname 警告
    alias: { '@': resolve(import.meta.dirname, 'src') }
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
  // 预览生产构建时同样需要代理，否则 /api 会 404（用来看真实打包效果）
  preview: {
    port: 4173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/static': { target: 'http://localhost:8080', changeOrigin: true }
    }
  },
  build: {
    chunkSizeWarningLimit: 1500,
    rollupOptions: {
      output: {
        // 手动分包：ECharts、Element Plus 单独成块，公开站不加载后台代码
        manualChunks(id: string) {
          if (id.includes('echarts') || id.includes('zrender')) return 'echarts'
          if (id.includes('element-plus')) return 'element'
          if (id.includes('vditor')) return 'editor'
        }
      }
    }
  }
})
