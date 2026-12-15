import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { get } from '@/utils/request'

/**
 * 【Pinia Store】站点内容 —— 后台"站点内容"页可编辑的全部文案。
 *
 * 数据来自 site_content 表，按 page_code 分块。前端每个页面只读自己那块：
 *   文章页读 articles，资源页读 resources ……
 * 读不到（后端没配 / 请求失败）就用页面代码里的默认文案，保证页面永远不空。
 */
export const useSiteStore = defineStore('site', () => {
  /** 全站公共块：site_name / site_slogan / footer_text */
  const global = ref<Record<string, string>>({})
  /** 每页的文案块：{ articles: {...}, resources: {...} } */
  const pages = ref<Record<string, Record<string, string>>>({})

  const loaded = ref(false)

  async function load() {
    if (loaded.value) return          // 多个组件同时调用时只请求一次
    loaded.value = true
    try {
      global.value = (await get<Record<string, string>>('/site/info')) || {}
    } catch { /* 用默认值 */ }
    applyFavicon()
  }

  /** 按需加载某一页的文案（进页面时才拉，避免首屏多打一堆请求） */
  async function loadPage(code: string) {
    if (pages.value[code]) return
    try {
      pages.value[code] = (await get<Record<string, string>>(`/site/content/${code}`)) || {}
    } catch {
      pages.value[code] = {}
    }
  }

  /** 取某个块的文案，带默认值兜底 */
  function block(page: string, key: string, fallback = ''): string {
    return pages.value[page]?.[key] || fallback
  }

  const siteName = computed(() => global.value.site_name || '墨记 · Blog')

  /**
   * 站点图标（后台「页面文案 → 全站」上传）。
   * 为空返回 ''，组件自动降级为站点名首字色块；只接受站内 /static/ 或 http(s) 地址。
   */
  const siteIcon = computed(() => {
    const raw = (global.value.site_icon || '').trim()
    return raw.startsWith('/') || /^https?:\/\//.test(raw) ? raw : ''
  })

  /** 同步浏览器标签页图标：后台改了站点图标，这里一次替换 favicon 与导航 Logo 两处 */
  function applyFavicon() {
    const link = document.querySelector<HTMLLinkElement>('link[rel="icon"]')
    if (link) link.href = siteIcon.value || '/favicon.png'
  }
  const slogan = computed(() => global.value.site_slogan || '记录技术、分享资源、沉淀思考')
  const footerText = computed(() => global.value.footer_text || '© 2026 墨记 · Blog')

  return { global, pages, loaded, load, loadPage, block, siteName, siteIcon, applyFavicon, slogan, footerText }
})
