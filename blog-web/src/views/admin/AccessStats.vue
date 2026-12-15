<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>访问统计</h1>
        <p>PV / UV 由前台埋点上报，阅读数与点赞数来自文章表</p>
      </div>
      <div class="seg">
        <button v-for="d in ranges" :key="d" :class="{ on: days === d }" @click="setRange(d)">近 {{ d }} 天</button>
      </div>
    </div>

    <div class="stats-grid">
      <div class="stat card"><div class="label">今日 PV</div><div class="value">{{ overview.todayPv ?? 0 }}</div></div>
      <div class="stat card"><div class="label">今日 UV</div><div class="value">{{ overview.todayUv ?? 0 }}</div></div>
      <div class="stat card"><div class="label">累计 PV</div><div class="value">{{ overview.totalPv ?? 0 }}</div></div>
      <div class="stat card"><div class="label">累计 UV</div><div class="value">{{ overview.totalUv ?? 0 }}</div></div>
    </div>

    <!-- 趋势图：用 ECharts，切主题时重绘以适配文字颜色 -->
    <div class="card panel">
      <div class="panel-head"><h3>访问趋势</h3></div>
      <div ref="chartEl" class="chart" />
      <p v-if="!trend.length" class="muted small">还没有访问数据，前台访问几次后这里就会出现曲线</p>
    </div>

    <!-- 内容表现 -->
    <div class="card panel">
      <div class="panel-head"><h3>文章表现 Top 10</h3></div>
      <table>
        <thead>
          <tr><th>标题</th><th style="width: 90px">阅读</th><th style="width: 90px">点赞</th><th style="width: 110px">发布时间</th></tr>
        </thead>
        <tbody>
          <tr v-if="!articles.length"><td colspan="4" class="empty-cell">暂无文章数据</td></tr>
          <tr v-for="a in articles" :key="a.id">
            <td class="t-title">{{ a.title }}</td>
            <td>{{ a.viewCount }}</td>
            <td>{{ a.likeCount || 0 }}</td>
            <td class="muted small">{{ formatDate(a.publishedAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { get } from '@/utils/request'
import { formatDate } from '@/utils/format'
import { useThemeStore } from '@/stores/theme'
import type { ArticleListVO, PageResult } from '@/api/types'

interface TrendItem { date: string; pv: number; uv: number }

const ranges = [7, 14, 30]
const days = ref(7)
const overview = ref<any>({})
const trend = ref<TrendItem[]>([])
const articles = ref<ArticleListVO[]>([])
const chartEl = ref<HTMLElement>()
const theme = useThemeStore()
let chart: echarts.ECharts | null = null

async function loadTrend() {
  trend.value = ((await get<TrendItem[]>('/stats/trend', { days: days.value }).catch(() => [])) as any) || []
  render()
}

function setRange(d: number) {
  days.value = d
  loadTrend()
}

/** 画图：颜色全部从 CSS 变量读，保证亮/暗主题下都可读 */
function render() {
  if (!chartEl.value) return
  if (!chart) chart = echarts.init(chartEl.value)

  const css = getComputedStyle(document.documentElement)
  const brand = css.getPropertyValue('--c-brand').trim() || '#4F46E5'
  const muted = css.getPropertyValue('--c-muted').trim() || '#64748b'
  const border = css.getPropertyValue('--c-border').trim() || '#e2e8f0'

  chart.setOption({
    grid: { left: 44, right: 20, top: 24, bottom: 30 },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: trend.value.map(t => t.date.slice(5)),
      axisLine: { lineStyle: { color: border } },
      axisLabel: { color: muted, fontSize: 11 },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: border, type: 'dashed' } },
      axisLabel: { color: muted, fontSize: 11 }
    },
    series: [
      {
        name: 'PV',
        type: 'line',
        smooth: true,
        data: trend.value.map(t => t.pv),
        symbolSize: 6,
        lineStyle: { width: 2.5, color: brand },
        itemStyle: { color: brand },
        areaStyle: { color: brand, opacity: 0.12 }
      },
      {
        name: 'UV',
        type: 'line',
        smooth: true,
        data: trend.value.map(t => t.uv),
        symbolSize: 5,
        lineStyle: { width: 1.6, type: 'dashed', color: muted },
        itemStyle: { color: muted }
      }
    ]
  }, true)
}

function onResize() { chart?.resize() }

watch(() => theme.isDark, () => setTimeout(render, 60))

onMounted(async () => {
  overview.value = (await get<any>('/stats/overview').catch(() => ({}))) || {}
  articles.value = ((await get<PageResult<ArticleListVO>>('/articles/manage', { pageNum: 1, pageSize: 10 })
    .catch(() => null))?.list) || []
  await loadTrend()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.seg { display: inline-flex; border: 1px solid var(--c-border); border-radius: var(--r-sm); overflow: hidden; }
.seg button { border: 0; background: transparent; padding: 6px 14px; font-size: var(--fs-sm); color: var(--c-text-sub); cursor: pointer; }
.seg button.on { background: var(--c-brand); color: var(--brand-contrast); }

.stats-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 16px; }
.stat { padding: 18px; }
.label { font-size: var(--fs-xs); color: var(--c-muted); }
.value { font-size: 26px; font-weight: 800; margin-top: 6px; }

.panel { padding: 18px 20px; margin-bottom: 16px; }
.panel-head { margin-bottom: 12px; }
.panel-head h3 { font-size: var(--fs-sm); }
.chart { width: 100%; height: 260px; }

table { width: 100%; border-collapse: collapse; font-size: var(--fs-sm); }
th { text-align: left; font-size: var(--fs-xs); color: var(--c-muted); font-weight: 600; padding: 10px 8px; border-bottom: 1px solid var(--c-border); }
td { padding: 10px 8px; border-bottom: 1px solid var(--c-border-soft); }
tr:last-child td { border-bottom: 0; }
.t-title { max-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.empty-cell { text-align: center; color: var(--c-muted); padding: 30px 0; }
.small { font-size: var(--fs-xs); }

@media (max-width: 900px) { .stats-grid { grid-template-columns: 1fr 1fr; } }
</style>
