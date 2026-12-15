<template>
  <div>
    <div class="page-head">
      <h1>{{ title }}</h1>
      <p>{{ desc }}</p>
    </div>

    <div class="split">
      <!-- ============ 主区：文章列表 ============ -->
      <div class="main-col">
        <!-- 当前筛选条件（有才显示，给用户一个"清除"的出口） -->
        <div v-if="activeFilter" class="filter-bar">
          <span class="badge">当前筛选：{{ activeFilter }}</span>
          <button class="btn btn-sm" @click="clearFilter">清除筛选</button>
        </div>

        <div v-if="loading" class="skeleton-list">
          <div v-for="i in 3" :key="i" class="skeleton" />
        </div>

        <div v-else-if="!list.length" class="empty">
          <div class="empty-ico">✎</div>
          <h3>这里还没有文章</h3>
          <p>{{ keyword ? '换个关键词试试，或清除筛选条件' : '第一篇文章正在路上，先去资源广场逛逛？' }}</p>
          <RouterLink v-if="keyword" class="btn btn-sm" to="/articles">查看全部文章</RouterLink>
        </div>

        <template v-else>
          <RouterLink
            v-for="a in list"
            :key="a.id"
            :to="`/articles/${a.id}`"
            class="item card card-hover"
          >
            <!-- 封面：没配封面就用标题首字做占位，不会出现空白块 -->
            <div class="thumb">
              <img v-if="a.cover" :src="a.cover" :alt="a.title" />
              <span v-else>{{ a.title.slice(0, 1) }}</span>
            </div>
            <div class="info">
              <h3>
                <span v-if="a.isTop" class="badge orange top-badge">置顶</span>
                {{ a.title }}
              </h3>
              <p class="summary">{{ a.summary || '暂无摘要' }}</p>
              <div class="meta-row">
                <span v-if="a.categoryName">{{ a.categoryName }}</span>
                <span>{{ formatDate(a.publishedAt) }}</span>
                <span>{{ a.viewCount }} 阅读</span>
                <span>{{ a.likeCount || 0 }} 点赞</span>
              </div>
            </div>
          </RouterLink>

          <div class="pager">
            <button class="btn btn-sm" :disabled="pageNum <= 1" @click="go(pageNum - 1)">上一页</button>
            <span>{{ pageNum }} / {{ Math.max(1, totalPages) }}</span>
            <button class="btn btn-sm" :disabled="pageNum >= totalPages" @click="go(pageNum + 1)">下一页</button>
          </div>
        </template>
      </div>

      <!-- ============ 侧栏：分类筛选 ============ -->
      <aside class="side-panel capsule">
        <h4>分类</h4>
        <button class="chip" :class="{ active: !categoryId }" @click="filterCategory(undefined)">
          <span>全部文章</span><small>{{ total }}</small>
        </button>
        <button
          v-for="c in categories"
          :key="c.id"
          class="chip"
          :class="{ active: categoryId === c.id }"
          @click="filterCategory(c.id)"
        >
          <span>{{ c.name }}</span><small>{{ c.articleCount }}</small>
        </button>

        <h4 style="margin-top: 20px">热门标签</h4>
        <div class="tag-cloud">
          <RouterLink
            v-for="t in tags.slice(0, 12)"
            :key="t.id"
            class="tag-pill plain"
            :to="{ path: '/articles', query: { tagId: t.id } }"
          >{{ t.name }}</RouterLink>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { get } from '@/utils/request'
import { formatDate } from '@/utils/format'
import { useSiteStore } from '@/stores/site'
import type { ArticleListVO, Category, PageResult, TagVO } from '@/api/types'

const route = useRoute()
const router = useRouter()
const site = useSiteStore()

const list = ref<ArticleListVO[]>([])
const categories = ref<Category[]>([])
const tags = ref<TagVO[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 8
const loading = ref(true)
const keyword = ref('')
const totalPages = computed(() => Math.ceil(total.value / pageSize))

/** 筛选状态全部从 URL 读，保证刷新 / 分享链接后结果一致 */
const categoryId = computed(() => numOrUndef(route.query.categoryId))
const tagId = computed(() => numOrUndef(route.query.tagId))

const title = computed(() => site.block('articles', 'page_title', '文章'))
const desc = computed(() => site.block('articles', 'page_desc', '记录技术实践与思考，持续更新'))

const activeFilter = computed(() => {
  const parts: string[] = []
  const c = categories.value.find(x => x.id === categoryId.value)
  if (c) parts.push(`分类「${c.name}」`)
  const t = tags.value.find(x => x.id === tagId.value)
  if (t) parts.push(`标签「${t.name}」`)
  if (keyword.value) parts.push(`关键词「${keyword.value}」`)
  return parts.join(' · ')
})

function numOrUndef(v: unknown): number | undefined {
  const n = Number(v)
  return Number.isFinite(n) && n > 0 ? n : undefined
}

async function load() {
  loading.value = true
  const params: Record<string, unknown> = { pageNum: pageNum.value, pageSize }
  if (categoryId.value) params.categoryId = categoryId.value
  if (tagId.value) params.tagId = tagId.value
  if (keyword.value) params.keyword = keyword.value
  try {
    const data = await get<PageResult<ArticleListVO>>('/articles', params)
    list.value = data?.list || []
    total.value = data?.total || 0
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function go(p: number) {
  pageNum.value = p
  load()
}

function filterCategory(id?: number) {
  const query = { ...route.query }
  delete query.tagId
  if (id) query.categoryId = String(id)
  else delete query.categoryId
  router.push({ path: '/articles', query })
}

function clearFilter() {
  keyword.value = ''
  router.push('/articles')
}

// URL 变化就重新请求（分类/标签/关键词都走这一条逻辑）
watch(() => route.query, () => {
  pageNum.value = 1
  keyword.value = ''
  load()
})

onMounted(async () => {
  site.loadPage('articles')
  const [c, t] = await Promise.all([
    get<Category[]>('/categories').catch(() => []),
    get<TagVO[]>('/tags').catch(() => [])
  ])
  categories.value = c || []
  tags.value = t || []
  await load()
})
</script>

<style scoped>
.main-col { min-width: 0; }

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.skeleton-list { display: grid; gap: 14px; }
.skeleton {
  height: 108px;
  border-radius: var(--r-card);
  background: linear-gradient(90deg, var(--c-hover), var(--c-surface-2), var(--c-hover));
  background-size: 200% 100%;
  animation: shimmer 1.2s infinite linear;
}
@keyframes shimmer { from { background-position: 200% 0 } to { background-position: -200% 0 } }

.item {
  display: flex;
  gap: 18px;
  padding: 18px;
  margin-bottom: 14px;
  color: inherit;
}
.thumb {
  width: 108px;
  height: 78px;
  flex: none;
  border-radius: var(--r-md);
  overflow: hidden;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, var(--brand-50), var(--brand-100));
  color: var(--c-brand);
  font-size: 28px;
  font-weight: 800;
}
.thumb img { width: 100%; height: 100%; object-fit: cover; }

.info { min-width: 0; flex: 1; }
.info h3 {
  font-size: var(--fs-md);
  display: flex;
  align-items: center;
  gap: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.top-badge { flex: none; }
.summary {
  margin: 7px 0 10px;
  font-size: var(--fs-sm);
  color: var(--c-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.tag-cloud { display: flex; flex-wrap: wrap; gap: 7px; }

@media (max-width: 560px) {
  .item { flex-direction: column; }
  .thumb { width: 100%; height: 140px; }
  .info h3 { white-space: normal; }
}
</style>
