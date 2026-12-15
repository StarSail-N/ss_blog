<template>
  <div>
    <div class="page-head">
      <h1>友情链接</h1>
      <p>一起写博客的朋友们</p>
    </div>

    <div v-if="!links.length" class="empty">
      <div class="empty-ico">⇄</div>
      <h3>还没有友链</h3>
      <p>后台「友情链接」里添加后会显示在这里</p>
    </div>

    <div v-else class="friend-grid">
      <a
        v-for="l in links"
        :key="l.id"
        class="friend card card-hover"
        :href="l.url"
        target="_blank"
        rel="noopener"
      >
        <img v-if="l.avatar" class="friend-avatar" :src="l.avatar" :alt="l.name" />
        <div v-else class="friend-avatar friend-fallback">{{ l.name.slice(0, 1) }}</div>
        <div class="friend-info">
          <h3>{{ l.name }}</h3>
          <p>{{ l.description || '对方还没写介绍' }}</p>
          <span class="host">{{ host(l.url) }}</span>
        </div>
      </a>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { get } from '@/utils/request'
import type { FriendLink } from '@/api/types'

const links = ref<FriendLink[]>([])

function host(url: string) {
  try {
    return new URL(url).host
  } catch {
    return url
  }
}

onMounted(async () => {
  links.value = (await get<FriendLink[]>('/friend-links').catch(() => [])) || []
})
</script>

<style scoped>
.friend-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 16px; }
.friend { padding: 18px; display: flex; gap: 14px; align-items: flex-start; }
.friend-avatar {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  object-fit: cover;
  flex: none;
  background: var(--c-hover);
}
.friend-fallback {
  display: grid;
  place-items: center;
  font-weight: 800;
  color: #fff;
  background: linear-gradient(135deg, var(--brand-400), var(--c-brand));
}
.friend-info { min-width: 0; }
.friend-info h3 { font-size: var(--fs-base); margin-bottom: 4px; }
.friend-info p { font-size: var(--fs-sm); color: var(--c-muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.host { font-size: var(--fs-xs); color: var(--c-brand); }
</style>
