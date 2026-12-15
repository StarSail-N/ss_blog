import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

/**
 * 路由表 —— 整站结构一目了然。
 *
 * 分层：
 *   /            前台，共用 FrontLayout（导航 + 页脚 + 背景主题层）
 *   /login       登录页，独立布局（不带前台导航）
 *   /admin       后台，共用 AdminLayout（侧边菜单），全部需要登录
 */
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/FrontLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/front/Home.vue') },
      { path: 'articles', name: 'articles', component: () => import('@/views/front/ArticleList.vue') },
      { path: 'articles/:id', name: 'articleDetail', component: () => import('@/views/front/ArticleDetail.vue') },
      { path: 'archives', name: 'archives', component: () => import('@/views/front/Archives.vue') },
      { path: 'resources', name: 'resources', component: () => import('@/views/front/Resources.vue') },
      { path: 'categories', name: 'categories', component: () => import('@/views/front/Categories.vue') },
      { path: 'friends', name: 'friends', component: () => import('@/views/front/Friends.vue') },
      { path: 'search', name: 'search', component: () => import('@/views/front/Search.vue') },
      { path: 'about', name: 'about', component: () => import('@/views/front/About.vue') },
      // 404 放在前台布局里，这样报错页也带导航和页脚，不会变成孤零零一张卡
      { path: ':pathMatch(.*)*', name: 'notFound', component: () => import('@/views/front/NotFound.vue') }
    ]
  },
  { path: '/login', name: 'login', component: () => import('@/views/Login.vue') },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true },       // 后台整体需要登录
    children: [
      { path: '', name: 'dashboard', component: () => import('@/views/admin/Dashboard.vue') },
      { path: 'articles', name: 'articleManage', component: () => import('@/views/admin/ArticleManage.vue') },
      { path: 'categories', name: 'categoryManage', component: () => import('@/views/admin/CategoryManage.vue') },
      { path: 'tags', name: 'tagManage', component: () => import('@/views/admin/TagManage.vue') },
      { path: 'resources', name: 'resourceManage', component: () => import('@/views/admin/ResourceManage.vue') },
      { path: 'friends', name: 'friendManage', component: () => import('@/views/admin/FriendManage.vue') },
      { path: 'profile', name: 'profileManage', component: () => import('@/views/admin/ProfileManage.vue') },
      { path: 'site-content', name: 'siteContent', component: () => import('@/views/admin/SiteContent.vue') },
      { path: 'theme', name: 'themeSettings', component: () => import('@/views/admin/ThemeSettings.vue') },
      { path: 'settings', name: 'siteConfig', component: () => import('@/views/admin/SiteConfig.vue') },
      { path: 'stats', name: 'accessStats', component: () => import('@/views/admin/AccessStats.vue') },
      { path: 'accounts', name: 'accountManage', component: () => import('@/views/admin/AccountManage.vue') }
    ]
  },
  // 后台之外、又不在前台布局下的兜底：登录页路径写错时也能回到首页
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  // 切页回到顶部；有锚点则滚到锚点位置
  scrollBehavior: (to, _from, saved) => saved || (to.hash ? { el: to.hash } : { top: 0 })
})

// 全局前置守卫：未登录访问后台 → 跳登录并记录来源地址
router.beforeEach((to) => {
  if (to.meta.requiresAuth && !localStorage.getItem('token')) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
