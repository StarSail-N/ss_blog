<template>
  <div class="admin-page">
    <div class="admin-shell">
      <!-- ============ 顶栏 ============ -->
      <header class="admin-top">
        <div class="brand">
          <!-- 与前台一致：有站点图标用图标，加载失败/为空退回首字色块 -->
          <img v-if="site.siteIcon && !iconError" class="mark-img" :src="site.siteIcon" alt="" @error="iconError = true" />
          <span v-else class="mark">{{ site.siteName.slice(0, 1) }}</span>
          <div class="brand-text">
            <b>{{ site.siteName }}</b>
            <small>管理后台</small>
          </div>
        </div>

        <div class="top-right">
          <button class="icon-btn" :title="theme.isDark ? '切换到浅色' : '切换到深色'" @click="theme.toggleMode()">
            <svg v-if="theme.isDark" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <circle cx="12" cy="12" r="4" />
              <path d="M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M19.1 4.9l-1.4 1.4M6.3 17.7l-1.4 1.4" />
            </svg>
            <svg v-else viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z" />
            </svg>
          </button>
          <RouterLink class="btn btn-sm" to="/" target="_blank">查看站点</RouterLink>
          <button class="btn btn-sm btn-danger" @click="logout">退出</button>
        </div>
      </header>

      <div class="admin-body">
        <!-- ============ 侧边菜单 ============ -->
        <aside class="admin-side">
          <template v-for="group in menu" :key="group.title">
            <div class="group-title">{{ group.title }}</div>
            <RouterLink
              v-for="item in group.items"
              :key="item.to"
              :to="item.to"
              class="side-link"
              :class="{ active: isActive(item.to) }"
            >
              <span class="dot" />
              {{ item.label }}
            </RouterLink>
          </template>
        </aside>

        <!-- ============ 内容区 ============ -->
        <main class="admin-main">
          <RouterView />
        </main>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useSiteStore } from '@/stores/site'
import { useThemeStore } from '@/stores/theme'

const router = useRouter()
const route = useRoute()
const site = useSiteStore()
const theme = useThemeStore()
/** 后台 Logo 图标加载失败降级标记 */
const iconError = ref(false)
watch(() => site.siteIcon, () => { iconError.value = false })

/** 菜单集中配置：加一个后台页面只需要在这里加一行 */
const menu = [
  {
    title: '工作台',
    items: [{ to: '/admin', label: '仪表盘' }]
  },
  {
    title: '内容管理',
    items: [
      { to: '/admin/articles', label: '文章' },
      { to: '/admin/categories', label: '分类' },
      { to: '/admin/tags', label: '标签' },
      { to: '/admin/resources', label: '资源' }
    ]
  },
  {
    title: '站点运营',
    items: [
      { to: '/admin/profile', label: '个人信息' },
      { to: '/admin/friends', label: '友情链接' },
      { to: '/admin/site-content', label: '页面文案' }
    ]
  },
  {
    title: '外观与系统',
    items: [
      { to: '/admin/theme', label: '主题设置' },
      { to: '/admin/settings', label: '站点配置' },
      { to: '/admin/accounts', label: '管理员账号' },
      { to: '/admin/stats', label: '访问统计' }
    ]
  }
]

function isActive(to: string) {
  if (to === '/admin') return route.path === '/admin'
  return route.path.startsWith(to)
}

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('username')
  router.push('/login')
}

onMounted(() => site.load())
</script>

<style scoped>
/* 整页：让后台卡片在视口里水平 + 垂直居中，宽度固定不随窗口拉伸 */
.admin-page {
  min-height: 100dvh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 26px 20px;
}

.admin-shell {
  width: 1180px;
  max-width: 100%;
  height: calc(100dvh - 52px);
  max-height: 860px;
  display: flex;
  flex-direction: column;
  background: var(--c-glass-strong);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: var(--r-capsule);
  box-shadow: var(--shadow-3);
  overflow: hidden;
}

/* 顶栏 */
.admin-top {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 26px;
  border-bottom: 1px solid var(--c-border-soft);
}
.brand { display: flex; align-items: center; gap: 11px; }
.mark-img { width: 32px; height: 32px; border-radius: 8px; flex: none; object-fit: contain; display: block; }
.mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: var(--c-brand);
  color: var(--brand-contrast);
  font-weight: 800;
  font-size: 15px;
}
.brand-text { display: flex; flex-direction: column; line-height: 1.25; }
.brand-text b { font-size: var(--fs-base); }
.brand-text small { font-size: var(--fs-xs); color: var(--c-muted); }

.top-right { display: flex; align-items: center; gap: 8px; }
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

/* 主体：侧栏 + 内容 */
.admin-body {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 196px minmax(0, 1fr);
}

.admin-side {
  border-right: 1px solid var(--c-border-soft);
  padding: 16px 12px;
  overflow-y: auto;
}
.group-title {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: .08em;
  color: var(--c-muted);
  margin: 16px 10px 6px;
  text-transform: uppercase;
}
.group-title:first-child { margin-top: 0; }

.side-link {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 8px 11px;
  margin-bottom: 2px;
  border-radius: var(--r-sm);
  font-size: var(--fs-sm);
  color: var(--c-text-sub);
  transition: var(--t-fast);
}
.side-link:hover { background: var(--c-hover); color: var(--c-text); }
.side-link .dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--ink-300);
  flex: none;
  transition: var(--t-fast);
}
.side-link.active {
  background: var(--brand-50);
  color: var(--c-brand);
  font-weight: 700;
}
.side-link.active .dot { background: var(--c-brand); }

.admin-main {
  padding: 24px 28px 28px;
  overflow-y: auto;
}

@media (max-width: 880px) {
  .admin-page { padding: 0; }
  .admin-shell { height: 100dvh; max-height: none; border-radius: 0; width: 100%; }
  .admin-body { grid-template-columns: 1fr; grid-template-rows: auto 1fr; }
  .admin-side { display: flex; gap: 6px; overflow-x: auto; border-right: 0; border-bottom: 1px solid var(--c-border-soft); }
  .group-title { display: none; }
  .side-link { white-space: nowrap; }
}
</style>
