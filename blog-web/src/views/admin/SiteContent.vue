<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>页面文案</h1>
        <p>公开站每个页面的标题、副标题、提示语都在这里改，保存后前台立即生效</p>
      </div>
      <button class="btn btn-sm btn-primary" :disabled="saving" @click="save">
        {{ saving ? '保存中…' : '保存本页' }}
      </button>
    </div>

    <!-- 页面切换：和公开站路由一一对应 -->
    <div class="tabs">
      <button
        v-for="p in pageList"
        :key="p.code"
        class="tab"
        :class="{ active: pageCode === p.code }"
        @click="pick(p.code)"
      >
        <b>{{ p.label }}</b>
        <small>{{ p.path }}</small>
      </button>
    </div>

    <div class="card panel">
      <div v-if="loading" class="muted">加载中…</div>

      <template v-else>
        <div v-for="item in fields" :key="item.key" class="field">
          <label>
            {{ item.label }}
            <code class="key">{{ item.key }}</code>
          </label>
          <!-- 站点图标：上传 → 拿 URL 写进 site_icon → 保存本页后前台导航 Logo 与浏览器标签一起换 -->
          <div v-if="item.type === 'icon'" class="icon-edit">
            <div class="icon-preview">
              <img v-if="data.site_icon" :src="data.site_icon" alt="站点图标" />
              <span v-else>{{ (data.site_name || '墨').slice(0, 1) }}</span>
            </div>
            <div class="icon-side">
              <div class="icon-btns">
                <label class="btn btn-sm">
                  {{ uploading ? '上传中…' : (data.site_icon ? '更换图标' : '上传图标') }}
                  <input type="file" accept="image/png,image/jpeg,image/webp,image/gif" hidden @change="onIconUpload" />
                </label>
                <button v-if="data.site_icon" type="button" class="btn btn-sm btn-danger" @click="data.site_icon = ''">移除</button>
              </div>
              <p class="icon-tip">建议 256×256 透明底 PNG（≤ 5MB）。显示在导航左上角 Logo 与浏览器标签页；留空则降级为站点名称首字色块。</p>
            </div>
          </div>
          <textarea v-else-if="item.type === 'text'" v-model="data[item.key]" class="textarea" rows="3" />
          <input v-else v-model="data[item.key]" class="input" :placeholder="item.placeholder" />
        </div>

        <div v-if="!fields.length" class="empty">
          <div class="empty-ico">✎</div>
          <h3>这个页面还没有可编辑的文案</h3>
          <p>可以在下方新增自定义块</p>
        </div>

        <!-- 自定义块：给"以后想加一句话"留的口子 -->
        <div class="custom">
          <h4>新增自定义块</h4>
          <div class="custom-row">
            <input v-model="newKey" class="input" placeholder="标识，如 notice" />
            <input v-model="newValue" class="input" placeholder="内容" />
            <button class="btn btn-sm" @click="addBlock">添加</button>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { get, put, upload } from '@/utils/request'
import type { UploadResult } from '@/api/types'

/**
 * 页面文案管理。
 *
 * 设计要点：字段的中文名与输入类型写在前端 FIELDS 映射里，
 * 后端只存 key-value（site_content 表），不需要为每句话加一个字段。
 * 想支持一句新文案 = FIELDS 加一行 + seed 加一条，后端一行不改。
 */

const pageList = [
  { code: 'global', label: '全站', path: '导航 / 页脚' },
  { code: 'home', label: '首页', path: '/' },
  { code: 'articles', label: '文章列表', path: '/articles' },
  { code: 'resources', label: '资源广场', path: '/resources' },
  { code: 'categories', label: '分类标签', path: '/categories' },
  { code: 'about', label: '关于我', path: '/about' },
  { code: 'login', label: '登录页', path: '/login' }
]

interface FieldDef { key: string; label: string; type?: 'line' | 'text' | 'icon'; placeholder?: string }

const FIELDS: Record<string, FieldDef[]> = {
  global: [
    { key: 'site_icon', label: '站点图标（导航 Logo / 浏览器标签）', type: 'icon' },
    { key: 'site_name', label: '站点名称' },
    { key: 'site_slogan', label: '站点副标题' },
    { key: 'footer_text', label: '页脚版权文案', type: 'text' }
  ],
  home: [
    { key: 'home_hint', label: '首页提示语（备用）' },
    { key: 'author_name', label: '展示的博主名（备用，正式名字在个人信息里）' }
  ],
  articles: [
    { key: 'page_title', label: '页面标题' },
    { key: 'page_desc', label: '页面描述' }
  ],
  resources: [
    { key: 'page_title', label: '页面标题' },
    { key: 'page_desc', label: '页面描述' },
    { key: 'empty_text', label: '空状态提示', type: 'text' }
  ],
  categories: [
    { key: 'page_title', label: '页面标题' },
    { key: 'page_desc', label: '页面描述' }
  ],
  about: [
    { key: 'page_title', label: '页面标题' },
    { key: 'page_desc', label: '页面描述' }
  ],
  login: [
    { key: 'page_title', label: '登录页标题' },
    { key: 'page_desc', label: '登录页说明' }
  ]
}

const pageCode = ref('global')
const data = ref<Record<string, string>>({})
const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const newKey = ref('')
const newValue = ref('')

const fields = computed<FieldDef[]>(() => {
  const known = FIELDS[pageCode.value] || []
  // 数据库里有、但 FIELDS 没登记的 key（自定义块）也要显示出来
  const extra = Object.keys(data.value)
    .filter(k => !known.some(f => f.key === k))
    .map(k => ({ key: k, label: '自定义块', type: 'line' as const }))
  return [...known, ...extra]
})

async function pick(code: string) {
  pageCode.value = code
  loading.value = true
  try {
    data.value = (await get<Record<string, string>>(`/site/content/${code}`)) || {}
  } catch {
    data.value = {}
  } finally {
    loading.value = false
  }
}

/** 站点图标上传：走通用 /upload/image（category=site 落到 upload/site/），拿 URL 存进 site_icon */
async function onIconUpload(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''                       // 同一个文件能重复选
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图标文件不要超过 5MB')
    return
  }
  uploading.value = true
  try {
    const res = await upload<UploadResult>('/upload/image', file, { category: 'site' })
    data.value.site_icon = res.url
    ElMessage.success('图标已上传，点右上角「保存本页」后前台生效')
  } finally {
    uploading.value = false
  }
}

function addBlock() {
  const k = newKey.value.trim()
  if (!/^[a-zA-Z0-9_]+$/.test(k)) {
    ElMessage.warning('标识只能用英文、数字、下划线')
    return
  }
  data.value[k] = newValue.value
  newKey.value = ''
  newValue.value = ''
}

async function save() {
  saving.value = true
  try {
    await put(`/site/content/${pageCode.value}`, data.value)
    ElMessage.success('已保存，前台刷新即可看到')
  } finally {
    saving.value = false
  }
}

pick('global')
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }

.tabs { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 16px; }
.tab {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 8px 14px;
  border-radius: var(--r-sm);
  border: 1px solid var(--c-border);
  background: transparent;
  cursor: pointer;
  transition: var(--t-fast);
  color: var(--c-text-sub);
}
.tab b { font-size: var(--fs-sm); }
.tab small { font-size: 10px; opacity: .7; }
.tab:hover { border-color: var(--brand-400); }
.tab.active { background: var(--brand-50); border-color: var(--c-brand); color: var(--c-brand); }

/* 站点图标上传区 */
.icon-edit { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; }
.icon-preview {
  width: 64px; height: 64px; flex: none;
  border-radius: 14px;
  overflow: hidden;
  display: grid; place-items: center;
  background: var(--brand-50);
  color: var(--c-brand);
  font-size: 24px; font-weight: 800;
  border: 1px solid var(--c-border);
}
.icon-preview img { width: 100%; height: 100%; object-fit: contain; }
.icon-side { flex: 1; min-width: 220px; }
.icon-btns { display: flex; gap: 8px; flex-wrap: wrap; }
.icon-tip { margin-top: 8px; font-size: var(--fs-xs); color: var(--c-muted); line-height: 1.6; }

.panel { padding: 22px; }
.field { margin-bottom: 16px; }
.field label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--fs-sm);
  font-weight: 600;
  color: var(--c-text-sub);
  margin-bottom: 7px;
}
.key { font-size: 10px; color: var(--c-muted); background: var(--c-hover); padding: 1px 6px; border-radius: 4px; }

.custom { margin-top: 22px; padding-top: 18px; border-top: 1px dashed var(--c-border); }
.custom h4 { font-size: var(--fs-sm); margin-bottom: 10px; }
.custom-row { display: grid; grid-template-columns: 220px 1fr auto; gap: 8px; }
@media (max-width: 720px) { .custom-row { grid-template-columns: 1fr; } }
</style>
