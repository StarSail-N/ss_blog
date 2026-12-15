<template>
  <div class="nf v-center">
    <div class="capsule nf-card">
      <div class="code">404</div>
      <h1>页面走丢了</h1>
      <p class="muted">你访问的地址不存在，可能是链接过期或输错了</p>
      <div class="actions">
        <RouterLink class="btn btn-primary" to="/">回到首页</RouterLink>
        <RouterLink class="btn" to="/articles">看看文章</RouterLink>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<style scoped>
.nf { width: 100%; display: flex; justify-content: center; }
.nf-card { max-width: 520px; padding: 48px 44px; text-align: center; }
.code {
  font-size: 64px;
  font-weight: 900;
  letter-spacing: -.04em;
  background: linear-gradient(135deg, var(--brand-400), var(--c-brand));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  line-height: 1;
}
.nf-card h1 { font-size: var(--fs-lg); margin-top: 14px; }
.nf-card p { margin-top: 8px; font-size: var(--fs-sm); }
.actions { display: flex; justify-content: center; gap: 10px; margin-top: 24px; }
</style>
