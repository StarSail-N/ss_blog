<template>
  <!--
    首页：整页只有一张"博主名片胶囊"。
    .home-wrap 用 margin-block:auto 让它在导航与页脚之间真正垂直居中。
  -->
  <div class="home-wrap v-center">
    <section class="capsule profile-card">
      <!-- 左栏：头像 + 名字 + 2×2 联系方式 -->
      <div class="profile-left">
        <div class="pl-top">
          <!--
            头像兜底策略（避免出现"裂图"）：
              1. 后台配了头像 → 用图片
              2. 图片加载失败 / 没配 → 用名字首字 + 品牌渐变做文字头像
          -->
          <div class="avatar-slot">
            <img
              v-if="card.avatar && !avatarError"
              class="avatar"
              :src="card.avatar"
              :alt="card.name"
              @error="avatarError = true"
            />
            <div v-else class="avatar avatar-fallback">{{ initial }}</div>
          </div>

          <div class="profile-info">
            <h1 class="name">{{ card.name || '墨白' }}</h1>
            <p class="bio">{{ card.bio }}</p>
          </div>
        </div>

        <!-- 联系方式：2×2 网格，跟随整栏宽度，避免长邮箱被截断 -->
        <!-- 图标：SVG 蒙版 + background 上色，四个图标共用 --c-brand，换主题自动跟随 -->
        <div class="contacts">
          <a v-if="card.email" class="contact" :href="`mailto:${card.email}`">
            <i class="ico" :style="{ '--ico': `url(${iconMail})` }" aria-hidden="true" /><span>{{ card.email }}</span>
          </a>
          <span v-if="card.qq" class="contact">
            <i class="ico" :style="{ '--ico': `url(${iconQq})` }" aria-hidden="true" /><span>{{ card.qq }}</span>
          </span>
          <span v-if="card.wechat" class="contact">
            <i class="ico" :style="{ '--ico': `url(${iconWechat})` }" aria-hidden="true" /><span>{{ card.wechat }}</span>
          </span>
          <a v-if="card.github" class="contact" :href="card.github" target="_blank" rel="noopener">
            <i class="ico" :style="{ '--ico': `url(${iconGithub})` }" aria-hidden="true" /><span>GitHub</span>
          </a>
        </div>
      </div>

      <!-- 中间竖分隔线 -->
      <div class="divider" />

      <!-- 右栏：只有标签，没有标题文字 -->
      <div class="profile-right">
        <div v-if="card.skills?.length" class="tags">
          <span v-for="(s, i) in card.skills" :key="s + i" class="tag-pill">{{ s }}</span>
        </div>
        <p v-else class="muted tags-empty">还没有配置技术标签，可在后台「个人信息」里添加</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { get } from '@/utils/request'
import type { HomeCardVO } from '@/api/types'
// 图标资源：透明的单色 PNG（黑色形状 + alpha），用 CSS mask 上色
import iconMail from '@/assets/icons/mail.png'
import iconQq from '@/assets/icons/qq.png'
import iconWechat from '@/assets/icons/wechat.png'
import iconGithub from '@/assets/icons/github.png'

const card = ref<HomeCardVO>({ name: '', skills: [] })
const avatarError = ref(false)

/** 文字头像用的首字 */
const initial = computed(() => (card.value.name || '墨').trim().slice(0, 1))

onMounted(async () => {
  const data = await get<HomeCardVO>('/profile/card').catch(() => null)
  if (data) card.value = data
})
</script>

<style scoped>
.home-wrap {
  width: 100%;
  display: flex;
  justify-content: center;
}

.profile-card {
  width: 100%;
  max-width: 900px;
  padding: 40px 48px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 1px minmax(0, 1fr);
  align-items: center;
  gap: 40px;
}

/* ---------- 左栏 ---------- */
.profile-left {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-width: 0;
}
/* 上排：头像 + 名字简介 */
.pl-top { display: flex; align-items: center; gap: 22px; min-width: 0; }

.avatar-slot { flex: none; }
.avatar {
  width: 104px;
  height: 104px;
  border-radius: 50%;
  object-fit: cover;
  background: var(--c-hover);
  border: 3px solid var(--c-surface);
  box-shadow: var(--shadow-2);
}
.avatar-fallback {
  display: grid;
  place-items: center;
  font-size: 42px;
  font-weight: 800;
  color: #fff;
  background: linear-gradient(135deg, var(--brand-400), var(--c-brand));
  letter-spacing: -.02em;
}

.profile-info { min-width: 0; }
.name { font-size: 30px; font-weight: 800; letter-spacing: -.02em; }
.bio { margin-top: 6px; font-size: var(--fs-sm); color: var(--c-muted); }

/* 2×2 联系方式：整栏宽，长邮箱也不会被截断 */
.contacts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 20px;
}
.contact {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  font-size: var(--fs-sm);
  color: var(--c-text-sub);
  min-width: 0;
  transition: var(--t-fast);
}
a.contact:hover { color: var(--c-brand); }
.contact span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}
.contact i.ico {
  width: 18px;
  height: 18px;
  flex: none;
  /* 颜色统一走 --c-brand；换色只改这一个 token，四个图标一起变 */
  background: var(--c-brand);
  /* 用 PNG 做蒙版：形状取 alpha，颜色来自 background，天然支持明暗主题 */
  -webkit-mask: var(--ico) center / contain no-repeat;
  mask: var(--ico) center / contain no-repeat;
  transition: var(--t-fast);
}

/* ---------- 分隔线 ---------- */
.divider { width: 1px; align-self: stretch; background: var(--c-border); }

/* ---------- 右栏 ---------- */
.profile-right { min-width: 0; }
.tags { display: flex; flex-wrap: wrap; gap: 9px; }
.tags-empty { font-size: var(--fs-sm); }

/* ---------- 响应式 ---------- */
@media (max-width: 820px) {
  .profile-card { grid-template-columns: 1fr; gap: 24px; padding: 30px 26px; }
  .divider { width: auto; height: 1px; align-self: auto; }
  .profile-left { flex-direction: column; text-align: center; }
  .contacts { justify-content: center; }
}
@media (max-width: 460px) {
  .contacts { grid-template-columns: 1fr; }
  .contact span { max-width: 220px; }
}
</style>
