<template>
  <div class="arch-page">
    <div class="page-head">
      <h1>文章归档</h1>
      <p>共 {{ items.length }} 篇 · 按时间倒序</p>
    </div>

    <!-- 与其他栏目一致的玻璃容器：之前归档页直接裸放时间线，没有 capsule 包裹，视觉上跟全站不搭 -->
    <div class="capsule arch-capsule">
      <div v-if="!items.length" class="empty">
        <div class="empty-ico">▤</div>
        <h3>还没有已发布文章</h3>
        <p>发布第一篇后，这里会按年月自动归组</p>
      </div>

      <div v-else class="timeline-wrap">
        <section v-for="group in groups" :key="group.year" class="year-block">
          <h2 class="year">{{ group.year }}</h2>
          <div v-for="m in group.months" :key="m.month" class="month-block">
            <div class="month-label">{{ m.month }} 月 <span>{{ m.items.length }} 篇</span></div>
            <RouterLink
              v-for="a in m.items"
              :key="a.id"
              class="archive-item"
              :to="`/articles/${a.id}`"
            >
              <span class="dot" />
              <span class="date">{{ formatDate(a.publishedAt).slice(5) }}</span>
              <span class="title">{{ a.title }}</span>
            </RouterLink>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { get } from '@/utils/request'
import { formatDate } from '@/utils/format'
import type { ArticleListVO } from '@/api/types'

interface MonthGroup { month: number; items: ArticleListVO[] }
interface YearGroup { year: number; months: MonthGroup[] }

const items = ref<ArticleListVO[]>([])

/**
 * 把"扁平文章列表"折叠成 年 → 月 → 文章 三层结构。
 * 归档页需要的分组逻辑放前端做：后端只返回一次数据，省掉多次请求。
 */
const groups = computed<YearGroup[]>(() => {
  const map = new Map<number, Map<number, ArticleListVO[]>>()
  items.value.forEach(a => {
    if (!a.publishedAt) return
    const d = new Date(a.publishedAt)
    const y = d.getFullYear()
    const m = d.getMonth() + 1
    if (!map.has(y)) map.set(y, new Map())
    const months = map.get(y)!
    if (!months.has(m)) months.set(m, [])
    months.get(m)!.push(a)
  })
  return [...map.entries()]
    .sort((a, b) => b[0] - a[0])
    .map(([year, months]) => ({
      year,
      months: [...months.entries()]
        .sort((a, b) => b[0] - a[0])
        .map(([month, items]) => ({ month, items }))
    }))
})

onMounted(async () => {
  items.value = (await get<ArticleListVO[]>('/articles/archives').catch(() => [])) || []
})
</script>

<style scoped>
.arch-capsule { padding: 30px 36px 34px; }
.timeline-wrap { display: grid; gap: 28px; grid-template-columns: minmax(0, 1fr); }
/* 网格/弹性子项默认 min-width:auto 会被 nowrap 标题撑破，套了容器后必须归零 */
.timeline-wrap > *, .archive-item, .title { min-width: 0; }

@media (max-width: 760px) {
  .arch-capsule { padding: 22px 20px 24px; }
}
.year {
  font-size: var(--fs-xl);
  color: var(--c-brand);
  margin-bottom: 12px;
  letter-spacing: -.01em;
}
.month-block { margin-bottom: 18px; }
.month-label {
  font-size: var(--fs-sm);
  color: var(--c-muted);
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.month-label span { font-size: var(--fs-xs); opacity: .7; }

.archive-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px 10px 0;
  border-bottom: 1px dashed var(--c-border-soft);
  font-size: var(--fs-sm);
  transition: var(--t-fast);
}
.archive-item:hover { color: var(--c-brand); padding-left: 6px; }
.dot { width: 7px; height: 7px; border-radius: 50%; background: var(--brand-200); flex: none; }
.archive-item:hover .dot { background: var(--c-brand); }
.date { color: var(--c-muted); font-variant-numeric: tabular-nums; flex: none; width: 42px; }
.title { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
