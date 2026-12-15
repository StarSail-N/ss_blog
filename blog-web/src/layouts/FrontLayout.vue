<template>
  <div class="app-shell">
    <!-- 主题背景层（图片/视频壁纸），必须在最底层 -->
    <ThemeEngine />

    <!-- ============ 顶部导航：品牌左 / 菜单中 / 操作右 ============ -->
    <header class="nav">
      <div class="nav-inner">
        <RouterLink class="brand" to="/">
          <!-- 站点图标：后台「页面文案 → 全站」上传后显示图片；没传或加载失败降级为首字色块 -->
          <img v-if="siteIcon && !iconError" class="mark-img" :src="siteIcon" alt="" @error="iconError = true" />
          <span v-else class="mark">{{ siteName.slice(0, 1) }}</span>
          <span class="brand-text">{{ siteName }}</span>
        </RouterLink>

        <nav class="links">
          <RouterLink
            v-for="l in links"
            :key="l.to"
            :to="l.to"
            class="link"
            :class="{ active: isActive(l.to) }"
          >{{ l.label }}</RouterLink>
        </nav>

        <div class="actions">
          <!-- 亮/暗切换：只影响当前浏览器，后台可改默认值 -->
          <button class="icon-btn" :title="theme.isDark ? '切换到浅色' : '切换到深色'" @click="theme.toggleMode()">
            <svg v-if="theme.isDark" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <circle cx="12" cy="12" r="4" />
              <path d="M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M19.1 4.9l-1.4 1.4M6.3 17.7l-1.4 1.4" />
            </svg>
            <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z" />
            </svg>
          </button>

          <RouterLink class="icon-btn" to="/search" title="搜索文章">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <circle cx="11" cy="11" r="7" />
              <path d="m20 20-3.5-3.5" />
            </svg>
          </RouterLink>

          <RouterLink class="btn btn-primary btn-sm login-btn" to="/login">登录</RouterLink>
        </div>
      </div>
    </header>

    <!-- ============ 页面主体：flex:1 把页脚顶到视口底部 ============ -->
    <main class="app-main">
      <RouterView />
    </main>

    <!-- ============ 页脚：只保留版权声明；与导航共用毛玻璃，分隔线透明度由主题配置控制 ============ -->
    <footer class="app-footer">
      <div class="foot-inner">
        <span>{{ site.footerText }}</span>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import ThemeEngine from '@/theme/ThemeEngine.vue'
import { useSiteStore } from '@/stores/site'
import { useThemeStore } from '@/stores/theme'
import { post } from '@/utils/request'

const site = useSiteStore()
const theme = useThemeStore()
const route = useRoute()

const siteName = computed(() => site.siteName)
const siteIcon = computed(() => site.siteIcon)
/** 图标加载失败标记：站点图标被删/地址失效时退回首字色块，不留破图 */
const iconError = ref(false)
watch(siteIcon, () => { iconError.value = false })

const links = [
  { to: '/', label: '首页' },
  { to: '/articles', label: '文章' },
  { to: '/archives', label: '归档' },
  { to: '/resources', label: '资源' },
  { to: '/categories', label: '分类' },
  { to: '/about', label: '关于' }
]

/** 当前路由是否命中某个导航项（文章详情也算"文章"） */
function isActive(to: string) {
  if (to === '/') return route.path === '/'
  return route.path === to || route.path.startsWith(to + '/')
}

onMounted(() => site.load())

/**
 * 前台埋点：每次路由变化上报一次 PV。
 * 只上报路径，不采集任何身份信息；后端按 Cookie 里的匿名 vid 做 UV 去重。
 * 用 watch 而不是路由钩子，是因为这里能拿到"已经切完页"的状态，不会漏报。
 */
watch(() => route.fullPath, (path) => {
  post('/stats/pv', { path }).catch(() => { /* 统计失败绝不能影响页面 */ })
}, { immediate: true })
</script>

<style scoped>
/* ---------- 导航 ---------- */
.nav {
  position: sticky;
  top: 0;
  z-index: 100;
  /* 毛玻璃效果统一由主题令牌控制（--c-glass / --glass-blur），与卡片、页脚一致 */
  background: var(--c-glass);
  backdrop-filter: blur(var(--glass-blur));
}
.nav-inner {
  max-width: var(--w-page);
  height: var(--h-nav);
  margin: 0 auto;
  padding: 0 var(--sp-page);
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 12px;
}
.brand { display: inline-flex; align-items: center; gap: 10px; font-weight: 800; font-size: 16px; }
.mark {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: var(--c-brand);
  color: var(--brand-contrast);
  font-size: 16px;
  font-weight: 800;
  box-shadow: var(--shadow-brand);
}
.brand-text { letter-spacing: -.01em; }
.mark-img { width: 32px; height: 32px; border-radius: 8px; flex: none; object-fit: contain; display: block; }

.links { display: flex; gap: 4px; justify-self: center; }
.link {
  padding: 8px 14px;
  border-radius: 999px;
  font-size: var(--fs-sm);
  color: var(--c-muted);
  transition: var(--t-fast);
  white-space: nowrap;
}
.link:hover { background: var(--c-hover); color: var(--c-text); }
.link.active { color: var(--c-brand); font-weight: 700; background: var(--brand-50); }

.actions { justify-self: end; display: flex; align-items: center; gap: 6px; }
.icon-btn {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  border: 1px solid transparent;
  background: transparent;
  color: var(--c-muted);
  cursor: pointer;
  transition: var(--t-fast);
}
.icon-btn:hover { background: var(--c-hover); color: var(--c-brand); }
.login-btn { margin-left: 4px; }

/* ---------- 页脚：毛玻璃与顶部导航一致，分隔线可配（--footer-divider） ---------- */
.app-footer {
  flex: 0 0 auto;
  /* 与 .nav 完全一致的毛玻璃（同一组令牌），避免两处观感不一致 */
  background: var(--c-glass);
  backdrop-filter: blur(var(--glass-blur));
  /* --footer-divider 由 stores/theme.ts 写入（0% 时整条线完全透明，即无横线） */
  border-top: 1px solid color-mix(in srgb, var(--c-text) var(--footer-divider, 0%), transparent);
  padding: 16px var(--sp-page) 18px;
  font-size: var(--fs-xs);
  color: var(--c-muted);
}
.foot-inner {
  max-width: var(--w-page);
  margin: 0 auto;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  text-align: center;
}

/* ---------- 响应式 ---------- */
@media (max-width: 860px) {
  .nav-inner { grid-template-columns: 1fr auto; }
  .links {
    order: 3;
    grid-column: 1 / -1;
    justify-self: stretch;
    overflow-x: auto;
    padding-bottom: 8px;
    gap: 2px;
  }
  .nav { padding-bottom: 4px; }
  .brand-text { display: none; }
}
</style>
