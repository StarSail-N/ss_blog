<template>
  <div>
    <div class="page-head">
      <h1>{{ title }}</h1>
      <p>{{ desc }}</p>
    </div>

    <div class="split">
      <!-- ============ 主区：资源卡片 ============ -->
      <div class="main-col">
        <div v-if="loading" class="grid">
          <div v-for="i in 4" :key="i" class="skeleton" />
        </div>

        <!-- 空状态：没数据时也必须给出明确提示，否则页面看起来像坏了 -->
        <div v-else-if="!list.length" class="empty">
          <div class="empty-ico">▤</div>
          <h3>暂无资源</h3>
          <p>{{ emptyText }}</p>
          <RouterLink v-if="isAdmin" class="btn btn-sm btn-primary" to="/admin/resources">去后台添加资源</RouterLink>
        </div>

        <div v-else class="grid">
          <div v-for="r in list" :key="r.id" class="res-card card card-hover">
            <div class="res-top">
              <div class="ext">{{ extLabel(r.ext) }}</div>
              <span class="badge gray">{{ formatSize(r.size) }}</span>
            </div>
            <h3 :title="r.name">{{ r.name }}</h3>
            <p>{{ r.description || '暂无描述' }}</p>
            <div class="meta-row">
              <span>{{ r.downloadCount || 0 }} 次下载</span>
              <span>{{ formatDate(r.createTime) }}</span>
            </div>
            <div class="res-actions">
              <!-- 在线预览：浏览器能直接打开的类型给预览按钮 -->
              <a
                v-if="previewable(r.ext)"
                class="btn btn-sm"
                :href="r.url"
                target="_blank"
                rel="noopener"
              >预览</a>
              <a class="btn btn-sm btn-primary" :href="`/api/v1/resources/${r.id}/download`">下载</a>
            </div>
          </div>
        </div>
      </div>

      <!-- ============ 侧栏：资源分类 ============ -->
      <aside class="side-panel capsule">
        <h4>资源分类</h4>
        <button class="chip" :class="{ active: !categoryId }" @click="filter(undefined)">
          <span>全部资源</span>
        </button>
        <button
          v-for="c in categories"
          :key="c.id"
          class="chip"
          :class="{ active: categoryId === c.id }"
          @click="filter(c.id)"
        >{{ c.name }}</button>
        <p v-if="!categories.length" class="muted tip">后台上传资源后会显示分类</p>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { get } from '@/utils/request'
import { extLabel, formatDate, formatSize } from '@/utils/format'
import { useSiteStore } from '@/stores/site'
import type { PageResult, ResourceCategory, ResourceVO } from '@/api/types'

const site = useSiteStore()
const list = ref<ResourceVO[]>([])
const categories = ref<ResourceCategory[]>([])
const categoryId = ref<number>()
const loading = ref(true)

const title = computed(() => site.block('resources', 'page_title', '资源广场'))
const desc = computed(() => site.block('resources', 'page_desc', '整理好用的工具、模板与书籍'))
const emptyText = computed(() => site.block('resources', 'empty_text', '还没有上传任何资源，后台上传后会显示在这里'))
/** 本地有 token 就认为可能是管理员，用来决定要不要显示"去后台"的引导按钮 */
const isAdmin = computed(() => !!localStorage.getItem('token'))

/** 浏览器能直接打开的类型 */
function previewable(ext?: string) {
  return ['pdf', 'png', 'jpg', 'jpeg', 'webp', 'gif', 'svg', 'mp4', 'webm', 'txt', 'md', 'html'].includes((ext || '').toLowerCase())
}

async function load() {
  loading.value = true
  try {
    const data = await get<PageResult<ResourceVO>>('/resources', {
      pageNum: 1,
      pageSize: 24,
      ...(categoryId.value ? { categoryId: categoryId.value } : {})
    })
    list.value = data?.list || []
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function filter(id?: number) {
  categoryId.value = id
  load()
}

onMounted(async () => {
  site.loadPage('resources')
  categories.value = (await get<ResourceCategory[]>('/resource-categories').catch(() => [])) || []
  await load()
})
</script>

<style scoped>
.main-col { min-width: 0; }

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(228px, 1fr));
  gap: 16px;
}
.skeleton {
  height: 200px;
  border-radius: var(--r-card);
  background: linear-gradient(90deg, var(--c-hover), var(--c-surface-2), var(--c-hover));
  background-size: 200% 100%;
  animation: shimmer 1.2s infinite linear;
}
@keyframes shimmer { from { background-position: 200% 0 } to { background-position: -200% 0 } }

.res-card { padding: 18px; display: flex; flex-direction: column; }
.res-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.ext {
  width: 46px;
  height: 46px;
  border-radius: var(--r-md);
  display: grid;
  place-items: center;
  background: var(--brand-50);
  color: var(--c-brand);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: .02em;
}
.res-card h3 {
  font-size: var(--fs-base);
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.res-card p {
  font-size: var(--fs-sm);
  color: var(--c-muted);
  min-height: 38px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-bottom: 10px;
}
.res-actions { display: flex; gap: 8px; margin-top: 14px; }
.res-actions .btn { flex: 1; }
.tip { font-size: var(--fs-xs); margin-top: 10px; }
</style>
