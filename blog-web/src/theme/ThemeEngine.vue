<template>
  <!--
    【背景层】固定在最底层，只负责"把图片或视频铺满视口"。
    结构：媒体层（可模糊/可透明） + 遮罩层（保证正文可读）
    它不参与任何布局，position: fixed + z-index 负值。
  -->
  <div v-if="visible" class="theme-bg" aria-hidden="true">
    <div class="media" :style="mediaStyle">
      <video
        v-if="bg.type === 'video'"
        ref="videoEl"
        :key="url"
        :src="url"
        :loop="bg.loop !== false"
        :autoplay="bg.autoplay !== false"
        muted
        playsinline
        preload="metadata"
        @error="failed = true"
      />
      <img v-else :src="url" alt="" @error="failed = true" />
    </div>
    <!-- 遮罩：颜色跟随当前主题底色，浓度由后台控制 -->
    <div v-if="maskOpacity > 0" class="mask" :style="{ background: theme.maskColor, opacity: maskOpacity }" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useThemeStore } from '@/stores/theme'

const theme = useThemeStore()
const videoEl = ref<HTMLVideoElement>()

const bg = computed(() => theme.config.background)
const url = computed(() => theme.activeBackgroundUrl)
/**
 * 媒体加载失败标记：后端有检测与备份恢复，但网络断开、缓存损坏等情况仍可能发生。
 * 失败时直接隐藏媒体层，退回 .theme-bg 的纯色底，绝不让页面残留破图。
 */
const failed = ref(false)
watch(url, () => { failed.value = false })
const visible = computed(() => bg.value.type !== 'none' && !!url.value && !failed.value)

/** 媒体层样式：填充方式 / 焦点 / 模糊（模糊必须配放大，否则边缘会露出白边） */
const mediaStyle = computed(() => {
  const b = bg.value
  const blur = Number(b.blur ?? 0)
  return {
    opacity: Math.min(1, Math.max(0.05, Number(b.opacity ?? 35) / 100)),
    'object-fit': b.fit || 'cover',
    'object-position': b.position || 'center',
    filter: blur > 0 ? `blur(${blur}px)` : 'none',
    transform: blur > 0 ? 'scale(1.06)' : 'none'
  }
})

const maskOpacity = computed(() => Math.min(1, Math.max(0, Number(bg.value.mask ?? 0) / 100)))

/** 视频音量：浏览器只允许静音自动播放，所以 >0 时要等用户交互后再放开 */
function applyVolume() {
  const v = videoEl.value
  if (!v) return
  v.volume = Math.min(1, Math.max(0, Number(bg.value.volume ?? 0) / 100))
  if (v.volume > 0) {
    v.muted = false
    v.play().catch(() => { v.muted = true })   // 被浏览器拦截就退回静音
  }
}

onMounted(applyVolume)
watch(() => bg.value.volume, applyVolume)
</script>

<style scoped>
.theme-bg {
  position: fixed;
  inset: 0;
  z-index: -2;
  overflow: hidden;
  pointer-events: none;
  background: var(--c-page);
}

.media { position: absolute; inset: 0; }
.media img,
.media video {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.mask { position: absolute; inset: 0; }
</style>
