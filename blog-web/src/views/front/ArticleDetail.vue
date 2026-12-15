<template>
  <div class="detail-wrap">
    <!-- 阅读进度条：滚动时实时更新，是长文的"位置感" -->
    <div class="progress" :style="{ width: progress + '%' }" />

    <div v-if="loading" class="empty"><div class="empty-ico">…</div><h3>正在加载文章</h3></div>

    <div v-else-if="!article" class="empty">
      <div class="empty-ico">404</div>
      <h3>文章不存在或已删除</h3>
      <RouterLink class="btn btn-sm" to="/articles">返回文章列表</RouterLink>
    </div>

    <article v-else class="capsule article">
      <!-- 头部：分类 + 标题 + 元信息 -->
      <header class="head">
        <RouterLink
          v-if="article.categoryName"
          class="tag-pill"
          :to="{ path: '/articles', query: { categoryId: article.categoryId } }"
        >{{ article.categoryName }}</RouterLink>
        <h1>{{ article.title }}</h1>
        <div class="meta-row center">
          <span>{{ formatDate(article.publishedAt) }}</span>
          <span>{{ formatCount(article.viewCount) }} 阅读</span>
          <span>{{ likeCount }} 点赞</span>
        </div>
      </header>

      <!-- 封面 -->
      <img v-if="article.cover" class="cover" :src="article.cover" :alt="article.title" />

      <!-- 目录：长文才显示（少于 3 个标题没必要）。
           放在正文之上而不是右侧浮动：正文容器最宽 1180，
           在 1440 屏上两侧只剩 130px，浮动目录一定会压到正文。 -->
      <nav v-if="toc.length >= 3" class="toc">
        <button class="toc-head" type="button" @click="tocOpen = !tocOpen">
          <span>本文目录 · {{ toc.length }} 节</span>
          <span class="toc-arrow" :class="{ open: tocOpen }">▾</span>
        </button>
        <ol v-show="tocOpen">
          <li
            v-for="t in toc"
            :key="t.id"
            :class="{ sub: t.level === 3, active: t.id === activeId }"
          >
            <a :href="'#' + t.id" @click.prevent="jump(t.id)">{{ t.text }}</a>
          </li>
        </ol>
      </nav>

      <!-- 正文：Markdown 渲染结果，已用 DOMPurify 过滤 -->
      <div class="md-body" v-html="html" />

      <!-- 底部互动区：标签 + 点赞 -->
      <div class="foot">
        <div v-if="article.tags?.length" class="tags">
          <RouterLink
            v-for="t in article.tags"
            :key="t"
            class="tag-pill plain"
            :to="{ path: '/search', query: { q: t } }"
          >{{ t }}</RouterLink>
        </div>

        <button class="like-btn" :class="{ liked }" @click="doLike">
          <svg viewBox="0 0 24 24" width="18" height="18" :fill="liked ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
            <path d="M12 20s-7-4.35-7-9.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 7 3.5C19 15.65 12 20 12 20z" />
          </svg>
          <span>{{ liked ? '已点赞' : '点赞' }}</span>
          <b>{{ likeCount }}</b>
        </button>
      </div>

      <!-- 上下篇导航（本项目没有评论区，用上下篇承接阅读流） -->
      <nav class="post-nav">
        <RouterLink v-if="article.prev" class="nav-item" :to="`/articles/${article.prev.id}`">
          <small>上一篇</small>
          <span>{{ article.prev.title }}</span>
        </RouterLink>
        <span v-else class="nav-item disabled"><small>上一篇</small><span>没有了</span></span>

        <RouterLink v-if="article.next" class="nav-item right" :to="`/articles/${article.next.id}`">
          <small>下一篇</small>
          <span>{{ article.next.title }}</span>
        </RouterLink>
        <span v-else class="nav-item right disabled"><small>下一篇</small><span>没有了</span></span>
      </nav>
    </article>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { get, post } from '@/utils/request'
import { renderMarkdown } from '@/utils/markdown'
import { formatCount, formatDate } from '@/utils/format'
import type { ArticleDetailVO } from '@/api/types'

const route = useRoute()
const article = ref<ArticleDetailVO | null>(null)
const html = ref('')
const loading = ref(true)
const likeCount = ref(0)
const liked = ref(false)
const progress = ref(0)

/**
 * 目录状态。
 * id 用「sec-序号」而不是把标题文字转 slug：
 * 中文 slug 要么变成一串 %E7%B4%A2%E5%BC%95，要么要装 pinyin 库，
 * 序号稳定、短、也不会因为改标题而失效。
 */
const toc = ref<Array<{ id: string; text: string; level: number }>>([])
const tocOpen = ref(true)
const activeId = ref('')

/** 点赞状态存在本地：同一浏览器刷新后仍显示"已点赞" */
const likeKey = computed(() => `liked_${route.params.id}`)

async function load() {
  loading.value = true
  article.value = null
  toc.value = []
  try {
    const data = await get<ArticleDetailVO>(`/articles/${route.params.id}`)
    article.value = data
    html.value = renderMarkdown(data?.content || '')
    likeCount.value = data?.likeCount || 0
    liked.value = localStorage.getItem(likeKey.value) === '1'
    // 埋点：阅读 +1（后端按访客 30 分钟去重）
    post(`/articles/${route.params.id}/view`).catch(() => {})
  } catch {
    article.value = null
  } finally {
    loading.value = false
  }
  // 必须在 loading=false 之后：正文所在的 v-else 分支此时才渲染出 .md-body，
  // 提前调用会 querySelector 到 null，目录永远是空的（这个坑实测踩过一次）
  if (article.value) buildToc()
}

async function doLike() {
  if (liked.value) return
  try {
    const n = await post<number>(`/articles/${route.params.id}/like`)
    likeCount.value = n ?? likeCount.value + 1
    liked.value = true
    localStorage.setItem(likeKey.value, '1')
  } catch { /* 失败保持原状，请求层已弹提示 */ }
}

/**
 * 从已渲染的正文里抓标题生成目录 —— 不重新解析 Markdown。
 * 好处是"页面显示什么，目录就是什么"，渲染规则改了目录自动跟着变，不会对不上。
 */
function buildToc() {
  toc.value = []
  nextTick(() => {
    const root = document.querySelector('.md-body')
    if (!root) return
    root.querySelectorAll('h2, h3').forEach((el, i) => {
      const id = `sec-${i + 1}`
      el.id = id
      const text = (el.textContent || '').trim()
      if (text) {
        toc.value.push({ id, text, level: el.tagName === 'H2' ? 2 : 3 })
      }
    })
    updateActive()
  })
}

/** 点击跳转：减去 72px 顶部导航高度，否则标题会被导航栏盖住 */
function jump(id: string) {
  const el = document.getElementById(id)
  if (!el) return
  const top = el.getBoundingClientRect().top + window.scrollY - 84
  window.scrollTo({ top, behavior: 'smooth' })
}

/** 滚动联动：取"最后一个已经滚过顶部安全线"的标题作为当前章节 */
function updateActive() {
  let cur = ''
  for (const t of toc.value) {
    const el = document.getElementById(t.id)
    if (el && el.getBoundingClientRect().top <= 120) cur = t.id
  }
  activeId.value = cur
}

/** 阅读进度：已滚动高度 / 可滚动总高度 */
function onScroll() {
  const el = document.documentElement
  const total = el.scrollHeight - el.clientHeight
  progress.value = total <= 0 ? 100 : Math.min(100, Math.round((el.scrollTop / total) * 100))
  updateActive()
}

onMounted(() => {
  load()
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
})

onBeforeUnmount(() => window.removeEventListener('scroll', onScroll))
watch(() => route.params.id, load)
</script>

<style scoped>
.detail-wrap { position: relative; }
.progress {
  position: fixed;
  top: 0;
  left: 0;
  height: 3px;
  background: var(--c-brand);
  z-index: 200;
  transition: width .1s linear;
  border-radius: 0 3px 3px 0;
}

.article { padding: 44px 56px 40px; }

.head { text-align: center; padding-bottom: 26px; margin-bottom: 28px; border-bottom: 1px solid var(--c-border-soft); }
.head h1 { font-size: 30px; margin: 16px 0 12px; line-height: 1.4; }
.meta-row.center { justify-content: center; }

.cover { width: 100%; max-height: 380px; object-fit: cover; border-radius: var(--r-md); margin-bottom: 26px; }

/* ===== 目录 ===== */
.toc {
  margin-bottom: 28px;
  padding: 6px 10px 10px;
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  background: var(--c-surface);
}
.toc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 10px 6px;
  border: none;
  background: none;
  color: var(--c-text-sub);
  font-size: var(--fs-sm);
  font-weight: 600;
  cursor: pointer;
}
.toc-arrow { transition: transform var(--t-fast); font-size: 13px; color: var(--c-muted); }
.toc-arrow.open { transform: rotate(0deg); }
.toc-arrow:not(.open) { transform: rotate(-90deg); }

.toc ol { list-style: none; margin: 2px 0 0; padding: 0; }
.toc li {
  border-left: 2px solid transparent;
  border-radius: 0 var(--r-sm) var(--r-sm) 0;
  transition: var(--t-fast);
}
.toc li a {
  display: block;
  padding: 6px 12px;
  font-size: var(--fs-sm);
  color: var(--c-text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: var(--t-fast);
}
.toc li.sub a { padding-left: 26px; font-size: var(--fs-xs); color: var(--c-muted); }
.toc li:hover { background: var(--c-hover); }
.toc li:hover a { color: var(--c-text); }
.toc li.active { border-left-color: var(--c-brand); background: var(--c-hover); }
.toc li.active a { color: var(--c-brand); font-weight: 600; }

.foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-top: 36px;
  padding-top: 24px;
  border-top: 1px solid var(--c-border-soft);
  flex-wrap: wrap;
}
.tags { display: flex; flex-wrap: wrap; gap: 8px; }

.like-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 18px;
  border-radius: 999px;
  border: 1px solid var(--c-border);
  background: transparent;
  color: var(--c-text-sub);
  font-size: var(--fs-sm);
  cursor: pointer;
  transition: var(--t-fast);
}
.like-btn:hover { border-color: var(--c-brand); color: var(--c-brand); }
.like-btn.liked { background: var(--brand-50); border-color: var(--brand-200); color: var(--c-brand); }
.like-btn b { font-weight: 700; }

.post-nav { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 28px; }
.nav-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 16px;
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  font-size: var(--fs-sm);
  transition: var(--t-fast);
  min-width: 0;
}
.nav-item small { color: var(--c-muted); font-size: var(--fs-xs); }
.nav-item span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.nav-item.right { text-align: right; align-items: flex-end; }
a.nav-item:hover { border-color: var(--c-brand); color: var(--c-brand); }
.nav-item.disabled { opacity: .5; }

@media (max-width: 760px) {
  .article { padding: 28px 22px 26px; }
  .head h1 { font-size: 23px; }
  .post-nav { grid-template-columns: 1fr; }
}
</style>
