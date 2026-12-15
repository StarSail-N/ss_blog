<template>
  <div>
    <div class="page-head">
      <h1>{{ title }}</h1>
      <p>{{ desc }}</p>
    </div>

    <div class="split">
      <!-- 分类卡片 -->
      <div class="main-col">
        <div v-if="!categories.length && !loading" class="empty">
          <div class="empty-ico">▦</div>
          <h3>暂无分类</h3>
          <p>后台「分类与标签」里添加分类后，这里会自动出现</p>
        </div>

        <div v-else class="cat-grid">
          <RouterLink
            v-for="c in categories"
            :key="c.id"
            class="cat-card card card-hover"
            :to="{ path: '/articles', query: { categoryId: c.id } }"
          >
            <div class="cat-head">
              <span class="cat-dot" />
              <h3>{{ c.name }}</h3>
              <span class="count">{{ c.articleCount }} 篇</span>
            </div>
            <p>{{ c.description || '暂无描述' }}</p>
          </RouterLink>
        </div>
      </div>

      <!-- 右侧热门标签：统一样式，不做大小混排 -->
      <aside class="side-panel capsule">
        <h4>热门标签</h4>
        <div class="tag-cloud">
          <RouterLink
            v-for="t in tags"
            :key="t.id"
            class="tag-pill"
            :to="{ path: '/articles', query: { tagId: t.id } }"
          >
            {{ t.name }}<small>{{ t.articleCount }}</small>
          </RouterLink>
        </div>
        <p v-if="!tags.length" class="muted tip">还没有标签</p>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { get } from '@/utils/request'
import { useSiteStore } from '@/stores/site'
import type { Category, TagVO } from '@/api/types'

const site = useSiteStore()
const categories = ref<Category[]>([])
const tags = ref<TagVO[]>([])
const loading = ref(true)

const title = computed(() => site.block('categories', 'page_title', '分类标签'))
const desc = computed(() => site.block('categories', 'page_desc', '按主题浏览全部内容'))

onMounted(async () => {
  site.loadPage('categories')
  const [c, t] = await Promise.all([
    get<Category[]>('/categories').catch(() => []),
    get<TagVO[]>('/tags').catch(() => [])
  ])
  categories.value = c || []
  tags.value = t || []
  loading.value = false
})
</script>

<style scoped>
.main-col { min-width: 0; }
.cat-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 16px; }

.cat-card { padding: 20px; display: block; }
.cat-head { display: flex; align-items: center; gap: 9px; margin-bottom: 8px; }
.cat-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--c-brand); flex: none; }
.cat-head h3 { font-size: var(--fs-md); flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.count { font-size: var(--fs-xs); color: var(--c-brand); background: var(--brand-50); padding: 3px 10px; border-radius: 999px; flex: none; }
.cat-card p { font-size: var(--fs-sm); color: var(--c-muted); min-height: 40px; }

.tag-cloud { display: flex; flex-wrap: wrap; gap: 7px; }
.tag-cloud small { opacity: .65; font-size: 10px; margin-left: 2px; }
.tip { font-size: var(--fs-xs); margin-top: 10px; }
</style>
