import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { get, put } from '@/utils/request'
import { brandScale, rgba } from '@/utils/color'

/**
 * 【Pinia Store】主题状态 —— 整个主题系统的核心。
 *
 * 职责：读后端配置 → 把配置翻译成 CSS 变量写到 <html> 上
 *      → 页面上所有 var(--xxx) 自动变样，不需要刷新，也不需要一个组件一个组件去改。
 *
 * 设计要点（也是面试常问）：
 *   1. 主题切换 = 改一个 data-theme 属性 + 一批 CSS 变量，不是"重新渲染页面"。
 *   2. 亮/暗是两套「完整」的令牌（见 styles/variables.css），不存在局部只改一半颜色的情况。
 *   3. 首屏防闪白（FOUC）：main.ts 里挂载前先调 loadFromCache()。
 */

export interface GlassConfig {
  /** 预设档位：off / light / medium / strong */
  preset: 'off' | 'light' | 'medium' | 'strong'
  /** 作用范围：global 全站容器统一 / local 只有卡片 */
  scope: 'global' | 'local'
  /** 不透明度 0-100 */
  opacity: number
  /** 模糊半径 px */
  blur: number
  /** 边框亮度 0-100 */
  borderOpacity: number
  /** 移动端降级策略 */
  mobileFallback: 'opaque' | 'keep'
}

export interface BackgroundConfig {
  /** none = 纯色；image = 图片壁纸；video = 视频壁纸 */
  type: 'none' | 'image' | 'video'
  /** 当前使用的图片/视频地址（由后台上传后写入） */
  url: string
  /** 壁纸库（轮换用） */
  urls: string[]
  /** 壁纸切换方式：fixed 固定首页 / daily 每天轮换 */
  rotate: 'fixed' | 'daily'
  /** 填充方式 */
  fit: 'cover' | 'contain' | 'fill'
  /** 焦点位置，如 center / top / bottom */
  position: string
  /** 背景不透明度 0-100 */
  opacity: number
  /** 背景模糊 px（做"氛围底"时很常用） */
  blur: number
  /** 遮罩浓度 0-100：保证背景再花哨，正文依然可读 */
  mask: number
  /** 视频参数 */
  autoplay: boolean
  loop: boolean
  /** 0-100，0 = 静音（浏览器只允许静音自动播放） */
  volume: number
}

/** 页脚配置：分隔线透明度 0-100（0 = 不显示）；页脚毛玻璃与导航保持一致 */
export interface FooterConfig {
  divider: number
}

export interface ThemeConfig {
  mode: 'light' | 'dark' | 'system'
  brandColor: string
  glass: GlassConfig
  background: BackgroundConfig
  footer: FooterConfig
}

const CACHE_KEY = 'blog_theme_cache'
/** 访客自己的明暗选择，优先级高于站点默认值 */
const PREF_KEY = 'blog_theme_pref'

/**
 * 【重要】两套配置的关系
 *   站点默认配置（数据库 theme_config）→ 所有访客的初始外观
 *   访客偏好（localStorage blog_theme_pref）→ 这个浏览器点过"亮/暗"按钮后记住的选择
 *
 * 之前只有一个缓存 key，导致：访客切到深色 → 刷新 → 被服务端配置覆盖回亮色。
 * 这就是"亮暗切换逻辑完全错误"的根因。
 */
function readPref(): { mode?: 'light' | 'dark' | 'system' } {
  try {
    return JSON.parse(localStorage.getItem(PREF_KEY) || '{}')
  } catch {
    return {}
  }
}

function writePref(mode: ThemeConfig['mode']) {
  localStorage.setItem(PREF_KEY, JSON.stringify({ mode }))
}

/** 兜底配置：后端没数据 / 请求失败时用它，保证页面永远能正常渲染 */
export const DEFAULT_THEME: ThemeConfig = {
  mode: 'light',
  brandColor: '#4F46E5',
  glass: { preset: 'medium', scope: 'global', opacity: 72, blur: 14, borderOpacity: 55, mobileFallback: 'opaque' },
  background: {
    type: 'none', url: '', urls: [], rotate: 'fixed', fit: 'cover', position: 'center',
    opacity: 35, blur: 0, mask: 0, autoplay: true, loop: true, volume: 0
  },
  footer: { divider: 0 }
}

/** 合并后端返回与默认值：后端字段可能缺，缺的用默认值补，避免 undefined 拼进 CSS */
function normalize(raw: Partial<ThemeConfig> | null | undefined): ThemeConfig {
  if (!raw) return { ...DEFAULT_THEME }
  return {
    mode: raw.mode || DEFAULT_THEME.mode,
    brandColor: raw.brandColor || DEFAULT_THEME.brandColor,
    glass: { ...DEFAULT_THEME.glass, ...(raw.glass || {}) },
    background: { ...DEFAULT_THEME.background, ...(raw.background || {}) },
    footer: { ...DEFAULT_THEME.footer, ...(raw.footer || {}) }
  }
}

export const useThemeStore = defineStore('theme', () => {
  const config = ref<ThemeConfig>({ ...DEFAULT_THEME })
  /** 当前系统是否偏好暗色（跟随系统模式用） */
  const systemDark = ref(
    typeof window !== 'undefined' && window.matchMedia('(prefers-color-scheme: dark)').matches
  )

  /** 当前实际生效的明暗（把 system 解析成 light / dark） */
  const isDark = computed(() => {
    if (config.value.mode === 'system') return systemDark.value
    return config.value.mode === 'dark'
  })

  /**
   * 把配置写进 DOM。
   * 这是整个主题系统唯一"真正干活"的函数：改属性 + 改 CSS 变量。
   */
  function apply() {
    const html = document.documentElement
    const c = config.value
    const dark = isDark.value

    // 1) 亮/暗：切换属性，variables.css 里两套令牌自动接管
    html.setAttribute('data-theme', dark ? 'dark' : 'light')
    html.style.colorScheme = dark ? 'dark' : 'light'

    // 2) 品牌色阶：由一个主色推导出 7 个层级
    const scale = brandScale(c.brandColor, dark)
    Object.entries(scale).forEach(([k, v]) => html.style.setProperty(k, v))

    // 3) 毛玻璃
    const g = c.glass
    const glassRgb = dark ? '17, 26, 41' : '255, 255, 255'
    const alpha = Math.min(1, Math.max(0, (g.opacity ?? 72) / 100))
    const strongAlpha = Math.min(1, alpha + 0.2)

    // scope=global：全站容器都用毛玻璃
    // scope=local ：只有卡片毛玻璃，导航/侧栏等大块容器保持不透明（内容更清楚）
    html.style.setProperty('--c-glass', g.scope === 'local' ? (dark ? '#111a29' : '#ffffff') : `rgba(${glassRgb}, ${alpha})`)
    html.style.setProperty('--c-glass-local', `rgba(${glassRgb}, ${alpha})`)
    html.style.setProperty('--c-glass-strong', `rgba(${glassRgb}, ${Math.min(1, strongAlpha)})`)
    html.style.setProperty('--glass-blur', `${g.blur ?? 14}px`)
    html.style.setProperty('--glass-border', `rgba(255,255,255,${Math.min(1, (g.borderOpacity ?? 55) / 100)})`)

    // 4) 页脚分隔线：写成百分比，CSS 用 color-mix(in srgb, 文字色 X%, transparent) 消费；
    //    0% = 完全透明（无横线），所以"换主题横线太明显"只需把这个值调小
    const divider = Math.min(100, Math.max(0, Number(c.footer?.divider ?? 0)))
    html.style.setProperty('--footer-divider', `${divider}%`)

    // 5) 浏览器地址栏 / 移动端状态栏配色
    const meta = document.querySelector('meta[name="theme-color"]')
    if (meta) meta.setAttribute('content', dark ? '#0b1220' : '#f4f6fb')
  }

  /** 页面加载时先从 localStorage 恢复，避免深色用户刷新时闪一下白 */
  function loadFromCache() {
    try {
      const raw = localStorage.getItem(CACHE_KEY)
      if (raw) config.value = normalize(JSON.parse(raw))
    } catch { /* 缓存损坏就当没有 */ }
    // 访客自己的选择优先
    const pref = readPref()
    if (pref.mode) config.value.mode = pref.mode
    apply()
  }

  /** 拉服务端最新配置（挂载后异步执行，不阻塞首屏） */
  async function load() {
    try {
      const remote = await get<ThemeConfig>('/theme/config')
      if (remote) {
        config.value = normalize(remote)
        // 服务端给的是"默认值"，不能覆盖访客自己的亮暗选择
        const pref = readPref()
        if (pref.mode) config.value.mode = pref.mode
        localStorage.setItem(CACHE_KEY, JSON.stringify(config.value))
        apply()
      }
    } catch { /* 后端不可用时继续用缓存，页面照常展示 */ }
  }

  /** 保存到后端（后台主题设置页调用） */
  async function saveTheme(next: ThemeConfig) {
    await put('/theme/config', next)
    config.value = normalize(next)
    localStorage.setItem(CACHE_KEY, JSON.stringify(config.value))
    // 管理员改的是"站点默认值"，清掉本机偏好，让默认值立即生效
    localStorage.removeItem(PREF_KEY)
    apply()
  }

  /** 前台导航上的"亮/暗"一键切换：不需要登录，只影响当前浏览器 */
  function toggleMode() {
    const next = isDark.value ? 'light' : 'dark'
    config.value.mode = next
    writePref(next)
    apply()
    localStorage.setItem(CACHE_KEY, JSON.stringify(config.value))
  }

  function setMode(mode: ThemeConfig['mode']) {
    config.value.mode = mode
    writePref(mode)
    apply()
    localStorage.setItem(CACHE_KEY, JSON.stringify(config.value))
  }

  /** 供组件取"当前背景遮罩色"，保证遮罩与主题底色一致 */
  const maskColor = computed(() => (isDark.value ? '#0b1220' : '#f4f6fb'))

  /** 当前应该展示的壁纸地址（每天轮换时按日期取模） */
  const activeBackgroundUrl = computed(() => {
    const bg = config.value.background
    if (bg.type === 'none') return ''
    const pool = (bg.urls || []).filter(Boolean)
    if (!pool.length) return bg.url || ''
    if (bg.rotate === 'daily') {
      const dayIndex = Math.floor(Date.now() / 86400000)
      return pool[dayIndex % pool.length]
    }
    return bg.url || pool[0]
  })

  /** 组件里拼 rgba 用，避免每个组件重复 import */
  const glassBg = computed(() => rgba(isDark.value ? '#111a29' : '#ffffff', (config.value.glass.opacity ?? 72) / 100))

  return {
    config, isDark, maskColor, activeBackgroundUrl, glassBg,
    apply, loadFromCache, load, saveTheme, toggleMode, setMode
  }
})
