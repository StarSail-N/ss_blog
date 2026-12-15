<template>
  <div class="app-shell">
    <ThemeEngine />

    <header class="login-nav">
      <RouterLink class="brand" to="/">
        <span class="mark">{{ site.siteName.slice(0, 1) }}</span>
        <span>{{ site.siteName }}</span>
      </RouterLink>
      <RouterLink class="btn btn-sm" to="/">返回首页</RouterLink>
    </header>

    <main class="login-main">
      <div class="capsule login-card">
        <div class="logo">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <rect x="4" y="10" width="16" height="10" rx="2" />
            <path d="M8 10V7a4 4 0 0 1 8 0v3" />
          </svg>
        </div>
        <h1>{{ title }}</h1>
        <p class="sub">{{ desc }}</p>

        <form @submit.prevent="doLogin">
          <div class="field">
            <label for="username">用户名</label>
            <input id="username" v-model="form.username" class="input" placeholder="请输入用户名" autocomplete="username" />
          </div>
          <div class="field">
            <label for="password">密码</label>
            <input id="password" v-model="form.password" class="input" type="password" placeholder="请输入密码" autocomplete="current-password" />
          </div>
          <button class="btn btn-primary submit" type="submit" :disabled="loading">
            {{ loading ? '登录中…' : '登录后台' }}
          </button>
        </form>

        <p class="tip">单管理员账号 · 仅站长本人使用</p>
      </div>
    </main>

    <footer class="login-foot">{{ site.footerText }}</footer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { post } from '@/utils/request'
import { ElMessage } from 'element-plus'
import { useSiteStore } from '@/stores/site'
import ThemeEngine from '@/theme/ThemeEngine.vue'
import type { LoginVO } from '@/api/types'

const router = useRouter()
const route = useRoute()
const site = useSiteStore()

const form = ref({ username: '', password: '' })
const loading = ref(false)

const title = computed(() => site.block('login', 'page_title', '管理员登录'))
const desc = computed(() => site.block('login', 'page_desc', '登录后可管理文章、资源与站点主题'))

async function doLogin() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const data = await post<LoginVO>('/auth/login', form.value)
    localStorage.setItem('token', data.token)
    localStorage.setItem('username', form.value.username.trim())   // 账号页标记"当前登录
    ElMessage.success('登录成功')
    const redirect = (route.query.redirect as string) || '/admin'
    router.replace(redirect)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  site.load()
  site.loadPage('login')
})
</script>

<style scoped>
.login-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 28px;
  max-width: var(--w-page);
  width: 100%;
  margin: 0 auto;
}
.brand { display: inline-flex; align-items: center; gap: 10px; font-weight: 800; }
.mark {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: var(--c-brand);
  color: var(--brand-contrast);
  font-size: 15px;
}

.login-main {
  flex: 1;
  display: grid;
  place-items: center;
  padding: 20px;
}
.login-card {
  width: 420px;
  max-width: 94vw;
  padding: 44px 40px 32px;
  text-align: center;
}
.logo {
  width: 52px;
  height: 52px;
  margin: 0 auto 18px;
  border-radius: 16px;
  display: grid;
  place-items: center;
  background: var(--brand-50);
  color: var(--c-brand);
}
.login-card h1 { font-size: 22px; }
.sub { margin-top: 6px; font-size: var(--fs-sm); color: var(--c-muted); margin-bottom: 26px; }

form { text-align: left; }
.field { margin-bottom: 16px; }
.field label { display: block; font-size: var(--fs-sm); font-weight: 600; color: var(--c-text-sub); margin-bottom: 7px; }
.submit { width: 100%; margin-top: 8px; padding: 11px; }
.tip { margin-top: 20px; font-size: var(--fs-xs); color: var(--c-muted); }

.login-foot {
  text-align: center;
  padding: 16px;
  font-size: var(--fs-xs);
  color: var(--c-muted);
}
</style>
