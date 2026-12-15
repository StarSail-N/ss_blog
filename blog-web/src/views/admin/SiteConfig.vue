<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>站点配置</h1>
        <p>SEO、备案号与功能开关；页面文案请到「页面文案」修改</p>
      </div>
      <button class="btn btn-sm btn-primary" :disabled="saving" @click="save">
        {{ saving ? '保存中…' : '保存配置' }}
      </button>
    </div>

    <div class="card panel">
      <h3 class="sec-title">基本信息</h3>
      <div class="row-2">
        <div class="field"><label>站点名称</label><input v-model="form.siteName" class="input" /></div>
        <div class="field"><label>站点副标题</label><input v-model="form.siteSlogan" class="input" /></div>
      </div>
      <div class="row-2">
        <div class="field"><label>站点地址</label><input v-model="form.siteUrl" class="input" placeholder="https://your.domain" /></div>
        <div class="field"><label>联系邮箱</label><input v-model="form.contactEmail" class="input" /></div>
      </div>
      <div class="field"><label>备案号（页脚展示）</label><input v-model="form.icp" class="input" placeholder="如：沪ICP备XXXXXXXX号" /></div>

      <h3 class="sec-title" style="margin-top: 24px">SEO</h3>
      <div class="field"><label>关键词（逗号分隔）</label><input v-model="form.seoKeywords" class="input" /></div>
      <div class="field"><label>站点描述</label><textarea v-model="form.seoDescription" class="textarea" rows="3" /></div>

      <h3 class="sec-title" style="margin-top: 24px">功能开关</h3>
      <div class="switches">
        <label class="switch"><input v-model="flags.statsEnabled" type="checkbox" /> 开启访问统计埋点</label>
        <label class="switch"><input v-model="flags.maintenance" type="checkbox" /> 维护模式（前台显示公告）</label>
      </div>

      <p class="tip">这些值保存在 site_config 表，前台读 /site/config 拿 SEO 与开关。</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { get, put } from '@/utils/request'

const saving = ref(false)
const form = reactive<any>({
  siteName: '', siteSlogan: '', siteUrl: '', contactEmail: '',
  icp: '', seoKeywords: '', seoDescription: '', favicon: '', featureFlags: ''
})
const flags = reactive({ statsEnabled: true, maintenance: false })

async function load() {
  const d = await get<any>('/site/config').catch(() => null)
  if (!d) return
  Object.assign(form, d)
  try {
    const parsed = d.featureFlags ? JSON.parse(d.featureFlags) : {}
    flags.statsEnabled = parsed.statsEnabled !== false
    flags.maintenance = parsed.maintenance === true
  } catch { /* 非法 JSON 就用默认开关 */ }
}

async function save() {
  saving.value = true
  try {
    await put('/site/config', {
      ...form,
      featureFlags: JSON.stringify({ statsEnabled: flags.statsEnabled, maintenance: flags.maintenance })
    })
    ElMessage.success('配置已保存')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.panel { padding: 22px; }
.sec-title { font-size: var(--fs-sm); color: var(--c-muted); font-weight: 700; letter-spacing: .04em; margin-bottom: 14px; }
.row-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.switches { display: flex; flex-direction: column; gap: 10px; }
.switch { display: inline-flex; align-items: center; gap: 8px; font-size: var(--fs-sm); color: var(--c-text-sub); }
.tip { margin-top: 16px; font-size: var(--fs-xs); color: var(--c-muted); }
@media (max-width: 720px) { .row-2 { grid-template-columns: 1fr; } }
</style>
