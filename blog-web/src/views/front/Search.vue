<template>
  <div class="search-wrap v-center">
    <section class="capsule search-box">
      <h1>搜索文章</h1>
      <p class="muted hint">
        支持标题、摘要、标签与正文全文检索
        <!-- 引擎状态：ES 挂了会自动降级，页面上如实告诉用户，而不是假装正常 -->
        <span v-if="engine" class="engine" :class="{ fallback: engine === 'db' }">
          <i class="dot" />{{ engine === 'es' ? 'Elasticsearch 全文检索' : '数据库检索（降级）' }}
        </span>
      </p>

      <form class="search-form" @submit.prevent="doSearch">
        <input
          v-model="keyword"
          class="search-input"
          type="search"
          placeholder="输入关键词，例如 Spring Boot、索引、Vite…"
          autofocus
        />
        <button class="btn btn-primary" type="submit">搜索</button>
      </form>

      <!-- 没搜索时给"热门标签"当入口，避免空白页 -->
      <div v-if="!searched && tags.length" class="hot">
        <span class="hot-label">试试这些：</span>
        <RouterLink
          v-for="t in tags.slice(0, 8)"
          :key="t.id"
          class="tag-pill plain"
          :to="{ path: '/search', query: { q: t.name } }"
        >{{ t.name }}</RouterLink>
      </div>

      <!-- 结果 -->
      <div v-if="searched" class="results">
        <p class="result-count">
          {{ loading ? '搜索中…' : `找到 ${total} 篇相关文章` }}
          <span v-if="!loading && total > 0" class="muted">· 按相关度排序</span>
        </p>

        <div v-if="!loading && !list.length" class="empty">
          <div class="empty-ico">⌕</div>
          <h3>没有匹配的文章</h3>
          <p>换个更短的关键词试试，或者点上面的热门标签</p>
        </div>

        <RouterLink
          v-for="a in list"
          :key="a.id"
          class="result-item"
          :to="`/articles/${a.id}`"
        >
          <!-- 命中标题：渲染后端返回的高亮（只允许 <em>，DOMPurify 过滤） -->
          <h3 v-if="a.highlightTitle" v-html="safe(a.highlightTitle)" />
          <h3 v-else>{{ a.title }}</h3>

          <!-- 命中摘要/正文：显示带高亮的片段，否则退回纯文本摘要 -->
          <p v-if="a.highlightSnippet" class="snippet" v-html="safe(a.highlightSnippet)" />
          <p v-else class="snippet">{{ a.summary || '暂无摘要' }}</p>

          <div class="meta-row">
            <span v-if="a.categoryName">{{ a.categoryName }}</span>
            <span v-for="t in (a.tags || []).slice(0, 3)" :key="t" class="mini-tag">{{ t }}</span>
            <span>{{ formatDate(a.publishedAt) }}</span>
            <span>{{ formatCount(a.viewCount) }} 阅读</span>
          </div>
        </RouterLink>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import DOMPurify from 'dompurify'
import { get } from '@/utils/request'
import { formatCount, formatDate } from '@/utils/format'
import type { ArticleListVO, PageResult, SearchStatusVO, TagVO } from '@/api/types'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const list = ref<ArticleListVO[]>([])
const tags = ref<TagVO[]>([])
const total = ref(0)
const loading = ref(false)
const searched = ref(false)
const engine = ref<'' | 'es' | 'db'>('')

/**
 * 只放行 <em>：高亮标签是我们自己加的，其余一切标签（含 <script>、<img onerror>）
 * 都可能来自历史脏数据，一律清掉。这一步不能省——v-html 就是 XSS 的大门。
 */
function safe(s: string): string {
  return DOMPurify.sanitize(s || '', { ALLOWED_TAGS: ['em'], ALLOWED_ATTR: ['class'] })
}

async function doSearch() {
  const q = keyword.value.trim()
  if (!q) return
  router.replace({ path: '/search', query: { q } })
  await runSearch(q)
}

async function runSearch(q: string) {
  loading.value = true
  searched.value = true
  try {
    const data = await get<PageResult<ArticleListVO>>('/search', { keyword: q, pageNum: 1, pageSize: 20 })
    list.value = data?.list || []
    total.value = data?.total || 0
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  tags.value = (await get<TagVO[]>('/tags').catch(() => [])) || []
  const st = await get<SearchStatusVO>('/search/status').catch(() => null)
  engine.value = (st?.engine as 'es' | 'db') || ''
  const q = String(route.query.q || '').trim()
  if (q) {
    keyword.value = q
    await runSearch(q)
  }
})

// 从别处（导航/详情页标签）跳进来时，URL 变了要重新搜
watch(() => route.query.q, q => {
  const k = String(q || '').trim()
  if (k && k !== keyword.value) {
    keyword.value = k
    runSearch(k)
  }
})
</script>

<style scoped>
.search-wrap { width: 100%; display: flex; justify-content: center; }
.search-box { width: 100%; max-width: 760px; padding: 40px 44px; }
.search-box h1 { font-size: var(--fs-xl); }
.hint { margin-top: 6px; font-size: var(--fs-sm); display: flex; align-items: center; flex-wrap: wrap; gap: 10px; }

.engine {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 10px;
  border-radius: 999px;
  background: var(--c-hover);
  color: var(--c-text-sub);
  font-size: var(--fs-xs);
}
.engine .dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--c-brand);
}
.engine.fallback { color: var(--c-muted); }
.engine.fallback .dot { background: var(--c-muted); }

.search-form { display: flex; gap: 10px; margin-top: 22px; }
.search-input {
  flex: 1;
  padding: 12px 18px;
  border-radius: 999px;
  border: 1px solid var(--c-border);
  background: var(--c-surface);
  color: var(--c-text);
  font-size: var(--fs-sm);
  transition: var(--t-fast);
}
.search-input:focus {
  outline: none;
  border-color: var(--c-brand);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--c-brand) 16%, transparent);
}

.hot { margin-top: 22px; display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
.hot-label { font-size: var(--fs-sm); color: var(--c-muted); }

.results { margin-top: 26px; padding-top: 20px; border-top: 1px solid var(--c-border-soft); }
.result-count { font-size: var(--fs-sm); color: var(--c-muted); margin-bottom: 14px; }
.result-item {
  display: block;
  padding: 14px;
  border-radius: var(--r-md);
  transition: var(--t-fast);
  margin-bottom: 4px;
  border: 1px solid transparent;
}
.result-item:hover { background: var(--c-hover); border-color: var(--c-border-soft); }
.result-item h3 { font-size: var(--fs-base); margin-bottom: 5px; line-height: 1.5; }
.snippet {
  font-size: var(--fs-sm);
  color: var(--c-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  margin-bottom: 8px;
  line-height: 1.6;
}

.mini-tag {
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--c-hover);
  font-size: var(--fs-xs);
}

/* 高亮：后端给的是 <em class="hl">，这里只调整视觉 */
.snippet :deep(em.hl),
.result-item h3 :deep(em.hl) {
  font-style: normal;
  color: var(--c-brand);
  background: color-mix(in srgb, var(--c-brand) 14%, transparent);
  border-radius: 3px;
  padding: 0 2px;
}
</style>
