<template>
  <div>
    <div class="page-head">
      <h1>{{ title }}</h1>
      <p>{{ desc }}</p>
    </div>

    <div v-if="!data" class="empty">
      <div class="empty-ico">…</div>
      <h3>加载中</h3>
    </div>

    <div v-else class="about-grid">
      <!-- ============ 左栏：名片 ============ -->
      <aside class="card profile">
        <div class="avatar-slot">
          <img v-if="avatar && !avatarError" class="avatar" :src="avatar" :alt="data.profile?.name" @error="avatarError = true" />
          <div v-else class="avatar avatar-fallback">{{ initial }}</div>
        </div>
        <h2>{{ data.profile?.name || '墨白' }}</h2>
        <p class="title">{{ data.profile?.title }}</p>
        <p class="bio">{{ data.profile?.bio }}</p>

        <!-- 联系方式：竖排，左图标右文字，能点的都做成链接 -->
        <div class="contacts">
          <a v-if="data.profile?.github" :href="data.profile.github" target="_blank" rel="noopener">
            <i>GH</i><span>{{ data.profile.github }}</span>
          </a>
          <a v-if="data.profile?.email" :href="`mailto:${data.profile.email}`">
            <i>@</i><span>{{ data.profile.email }}</span>
          </a>
          <span v-if="data.profile?.wechat"><i>微</i><span>{{ data.profile.wechat }}</span></span>
          <span v-if="data.profile?.qq"><i>QQ</i><span>{{ data.profile.qq }}</span></span>
        </div>

        <!-- 微信下方的横线 + 我的项目 -->
        <div class="divider" />
        <h4 class="section-label">我的项目 / PROJECTS</h4>
        <div class="projects">
          <a
            v-for="p in data.projects"
            :key="p.id"
            class="project"
            :href="p.url"
            target="_blank"
            rel="noopener"
          >
            <b>{{ p.name }}</b>
            <span>{{ p.description || p.url }}</span>
            <em>{{ shortUrl(p.url) }}</em>
          </a>
          <p v-if="!data.projects?.length" class="muted small">后台「个人信息」里添加项目后会显示在这里</p>
        </div>
      </aside>

      <!-- ============ 右栏：技能 + 时间线 ============ -->
      <section class="content">
        <div class="card block">
          <h3 class="block-title">技能栈</h3>
          <div v-if="data.skills?.length" class="skills">
            <div v-for="s in data.skills" :key="s.id" class="skill">
              <span class="skill-name">{{ s.name }}</span>
              <div class="bar"><div class="bar-fill" :style="{ width: (s.percent || 0) + '%' }" /></div>
              <small>{{ s.percent || 0 }}%</small>
            </div>
          </div>
          <p v-else class="muted small">还没有配置技能</p>
        </div>

        <div class="card block">
          <h3 class="block-title">成长时间线</h3>
          <div v-if="data.timeline?.length" class="timeline">
            <div v-for="t in data.timeline" :key="t.id" class="tl-item">
              <span class="tl-year">{{ t.year }}</span>
              <div class="tl-body">
                <strong>{{ t.title }}</strong>
                <p>{{ t.description }}</p>
              </div>
            </div>
          </div>
          <p v-else class="muted small">还没有配置时间线</p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { get } from '@/utils/request'
import { useSiteStore } from '@/stores/site'
import type { AboutVO } from '@/api/types'

const site = useSiteStore()
const data = ref<AboutVO | null>(null)
const avatarError = ref(false)

const title = computed(() => site.block('about', 'page_title', '关于我'))
const desc = computed(() => site.block('about', 'page_desc', '一个把踩过的坑写下来的人'))
const avatar = computed(() => data.value?.profile?.avatar || '')
const initial = computed(() => (data.value?.profile?.name || '墨').trim().slice(0, 1))

/** 链接太长时只显示域名，完整地址放 title 里 */
function shortUrl(url?: string) {
  if (!url) return ''
  try {
    return new URL(url).host
  } catch {
    return url
  }
}

onMounted(async () => {
  site.loadPage('about')
  data.value = await get<AboutVO>('/profile/about').catch(() => null)
})
</script>

<style scoped>
.about-grid {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 22px;
  align-items: start;
}

/* ---------- 左栏名片 ---------- */
.profile { padding: 26px 22px; text-align: center; }
.avatar-slot { display: flex; justify-content: center; }
.avatar {
  width: 92px;
  height: 92px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid var(--c-surface);
  box-shadow: var(--shadow-2);
  background: var(--c-hover);
}
.avatar-fallback {
  display: grid;
  place-items: center;
  font-size: 36px;
  font-weight: 800;
  color: #fff;
  background: linear-gradient(135deg, var(--brand-400), var(--c-brand));
}
.profile h2 { margin-top: 14px; font-size: var(--fs-lg); }
.title { margin-top: 4px; font-size: var(--fs-sm); color: var(--c-brand); }
.bio { margin-top: 10px; font-size: var(--fs-sm); color: var(--c-muted); }

.contacts { display: flex; flex-direction: column; gap: 6px; margin-top: 20px; text-align: left; }
.contacts a,
.contacts span {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: var(--r-sm);
  font-size: var(--fs-sm);
  color: var(--c-text-sub);
  transition: var(--t-fast);
  min-width: 0;
}
.contacts a:hover { background: var(--c-hover); color: var(--c-brand); }
.contacts span span,
.contacts a span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.contacts i {
  width: 26px;
  height: 26px;
  flex: none;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--brand-50);
  color: var(--c-brand);
  font-size: 10px;
  font-style: normal;
  font-weight: 800;
}

.divider { height: 1px; background: var(--c-border); margin: 20px 0; }
.section-label { font-size: var(--fs-xs); color: var(--c-muted); letter-spacing: .06em; text-align: left; margin-bottom: 12px; }

.projects { display: grid; gap: 8px; text-align: left; }
.project {
  display: block;
  padding: 10px 12px;
  border: 1px solid var(--c-border);
  border-radius: var(--r-sm);
  font-size: var(--fs-sm);
  transition: var(--t-fast);
}
.project:hover { border-color: var(--c-brand); background: var(--brand-50); }
.project b { display: block; }
.project span { display: block; font-size: var(--fs-xs); color: var(--c-muted); margin-top: 2px; }
.project em { font-style: normal; font-size: 10px; color: var(--c-brand); }

/* ---------- 右栏内容 ---------- */
.content { display: grid; gap: 18px; min-width: 0; }
.block { padding: 24px 26px; }
.block-title { font-size: var(--fs-md); margin-bottom: 18px; }

.skills { display: grid; gap: 12px; }
.skill { display: grid; grid-template-columns: 96px minmax(0, 1fr) 44px; gap: 12px; align-items: center; font-size: var(--fs-sm); }
.skill-name { color: var(--c-text-sub); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.bar { height: 8px; border-radius: 999px; background: var(--c-hover); overflow: hidden; }
.bar-fill { height: 100%; border-radius: 999px; background: linear-gradient(90deg, var(--brand-400), var(--c-brand)); }
.skill small { text-align: right; color: var(--c-muted); font-size: var(--fs-xs); }

.timeline { display: grid; gap: 4px; }
.tl-item { display: flex; gap: 16px; padding: 12px 0 12px 16px; border-left: 2px solid var(--brand-200); margin-left: 4px; }
.tl-year { color: var(--c-brand); font-weight: 800; font-size: var(--fs-sm); flex: none; width: 44px; }
.tl-body strong { font-size: var(--fs-sm); }
.tl-body p { margin-top: 3px; font-size: var(--fs-sm); color: var(--c-muted); }

.small { font-size: var(--fs-sm); }

@media (max-width: 900px) {
  .about-grid { grid-template-columns: 1fr; }
}
</style>
