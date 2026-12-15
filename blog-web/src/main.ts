import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { useThemeStore } from '@/stores/theme'

import 'element-plus/dist/index.css'
// 顺序很重要：先变量（定义令牌），再基础样式（使用令牌）
import './styles/variables.css'
import './styles/base.css'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)

/**
 * 关键：挂载前先按本地缓存把主题写到 <html>。
 * 否则深色模式用户刷新页面会先闪一下白屏（FOUC）再变暗，体验很差。
 */
const theme = useThemeStore(pinia)
theme.loadFromCache()

// 跟随系统模式：系统切换深浅色时自动重算
window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
  if (theme.config.mode === 'system') theme.apply()
})

app.use(router)
app.mount('#app')

// 挂载后再异步拉服务端最新主题，不阻塞首屏渲染
theme.load()
