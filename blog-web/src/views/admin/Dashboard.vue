<template>
  <div>
    <div class="page-head">
      <h1>仪表盘</h1>
      <p>博客运营概览 · {{ today }}</p>
    </div>

    <!-- 数据卡片 -->
    <div class="stats-grid">
      <div v-for="s in stats" :key="s.label" class="stat card">
        <div class="stat-label">{{ s.label }}</div>
        <div class="stat-value">{{ s.value }}</div>
        <div class="stat-sub">{{ s.sub }}</div>
      </div>
    </div>

    <div class="two-col">
      <!-- 访问趋势：纯 CSS 柱状图，避免为了一个小图引入图表库 -->
      <div class="card panel">
        <div class="panel-head">
          <h3>最近 7 天访问</h3>
          <RouterLink class="link" to="/admin/stats">详细统计 →</RouterLink>
        </div>
        <div class="bars">
          <div v-for="d in trend" :key="d.date" class="bar-col">
            <div class="bar-wrap">
              <div class="bar" :style="{ height: barHeight(d.pv) }" :title="`${d.pv} PV`" />
            </div>
            <span class="bar-label">{{ d.date.slice(5) }}</span>
          </div>
        </div>
      </div>

      <!-- 快捷入口 -->
      <div class="card panel">
        <div class="panel-head"><h3>快捷操作</h3></div>
        <div class="quick">
          <RouterLink v-for="q in quickLinks" :key="q.to" class="quick-item" :to="q.to">
            <span class="q-ico">{{ q.icon }}</span>
            <div>
              <b>{{ q.label }}</b>
              <small>{{ q.desc }}</small>
            </div>
          </RouterLink>
        </div>
      </div>
    </div>

    <!-- 最近文章 -->
    <div class="card panel">
      <div class="panel-head">
        <h3>最近文章</h3>
        <RouterLink class="link" to="/admin/articles">全部文章 →</RouterLink>
      </div>
      <div v-if="!articles.length" class="muted small">还没有文章</div>
      <RouterLink v-for="a in articles" :key="a.id" class="recent" :to="`/admin/articles`">
        <span class="badge" :class="a.status === 1 ? 'green' : 'gray'">{{ a.status === 1 ? '已发布' : '草稿' }}</span>
        <span class="r-title">{{ a.title }}</span>
        <span class="r-meta">{{ a.viewCount }} 阅读 · {{ formatDate(a.publishedAt) }}</span>
      </RouterLink>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { get } from '@/utils/request'
import { formatDate } from '@/utils/format'
import type { ArticleListVO, PageResult } from '@/api/types'

interface TrendItem { date: string; pv: number; uv: number }

const overview = ref<any>(null)
const trend = ref<TrendItem[]>([])
const articles = ref<ArticleListVO[]>([])

const today = computed(() => new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' }))

const stats = computed(() => [
  { label: '今日浏览', value: overview.value?.todayPv ?? 0, sub: `独立访客 ${overview.value?.todayUv ?? 0}` },
  { label: '累计浏览', value: overview.value?.totalPv ?? 0, sub: `累计访客 ${overview.value?.totalUv ?? 0}` },
  { label: '文章总数', value: overview.value?.articleCount ?? 0, sub: '含草稿' },
  { label: '资源总数', value: overview.value?.resourceCount ?? 0, sub: '已上传文件' }
])

const maxPv = computed(() => Math.max(1, ...trend.value.map(t => t.pv)))
const barHeight = (pv: number) => `${Math.max(4, Math.round((pv / maxPv.value) * 100))}%`

const quickLinks = [
  { to: '/admin/articles', icon: '✎', label: '写文章', desc: 'Markdown 编辑器' },
  { to: '/admin/resources', icon: '⇧', label: '上传资源', desc: '文件与大小自动记录' },
  { to: '/admin/theme', icon: '◐', label: '换主题', desc: '亮暗 / 壁纸 / 毛玻璃' },
  { to: '/admin/site-content', icon: '≡', label: '改文案', desc: '每个页面的标题' }
]

onMounted(async () => {
  const [o, t, a] = await Promise.all([
    get<any>('/stats/overview').catch(() => null),
    get<TrendItem[]>('/stats/trend', { days: 7 }).catch(() => []),
    get<PageResult<ArticleListVO>>('/articles/manage', { pageNum: 1, pageSize: 5 }).catch(() => null)
  ])
  overview.value = o
  trend.value = (t as any) || []
  articles.value = a?.list || []
})
</script>

<style scoped>
.stats-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px; }
.stat { padding: 18px; }
.stat-label { font-size: var(--fs-xs); color: var(--c-muted); }
.stat-value { font-size: 28px; font-weight: 800; margin-top: 6px; letter-spacing: -.02em; }
.stat-sub { font-size: var(--fs-xs); color: var(--c-muted); margin-top: 4px; }

.two-col { display: grid; grid-template-columns: 1.4fr 1fr; gap: 14px; margin-bottom: 16px; }
.panel { padding: 18px 20px; }
.panel-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.panel-head h3 { font-size: var(--fs-sm); }
.link { font-size: var(--fs-xs); color: var(--c-brand); }

.bars { display: flex; align-items: flex-end; gap: 10px; height: 140px; }
.bar-col { flex: 1; display: flex; flex-direction: column; align-items: center; height: 100%; }
.bar-wrap { flex: 1; width: 100%; display: flex; align-items: flex-end; }
.bar {
  width: 100%;
  border-radius: 6px 6px 2px 2px;
  background: linear-gradient(180deg, var(--brand-400), var(--c-brand));
  min-height: 4px;
  transition: height var(--t-base);
}
.bar-label { font-size: 10px; color: var(--c-muted); margin-top: 6px; }

.quick { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.quick-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border: 1px solid var(--c-border);
  border-radius: var(--r-sm);
  transition: var(--t-fast);
}
.quick-item:hover { border-color: var(--c-brand); background: var(--brand-50); }
.q-ico {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: var(--brand-50);
  color: var(--c-brand);
  font-size: 14px;
  flex: none;
}
.quick-item b { display: block; font-size: var(--fs-sm); }
.quick-item small { font-size: 10px; color: var(--c-muted); }

.recent {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--c-border-soft);
  font-size: var(--fs-sm);
}
.recent:last-child { border-bottom: 0; }
.r-title { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.r-meta { font-size: var(--fs-xs); color: var(--c-muted); flex: none; }
.small { font-size: var(--fs-sm); }

@media (max-width: 980px) {
  .stats-grid { grid-template-columns: 1fr 1fr; }
  .two-col { grid-template-columns: 1fr; }
}
</style>
