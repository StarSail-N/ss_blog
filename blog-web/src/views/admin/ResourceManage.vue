<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>资源管理</h1>
        <p>支持任意文件，单文件上限 {{ maxMb }}MB；同内容文件会自动秒传</p>
      </div>
      <button class="btn btn-sm btn-primary" @click="uploadOpen = true">上传资源</button>
    </div>

    <!-- 上传区 -->
    <div v-if="uploadOpen" class="card upload-panel">
      <div class="up-grid">
        <div class="field">
          <label>选择文件</label>
          <label class="drop" :class="{ has: file }">
            <input type="file" hidden @change="onPick" />
            <template v-if="file">
              <b>{{ file.name }}</b>
              <small>{{ formatSize(file.size) }}</small>
            </template>
            <template v-else>
              <span class="drop-ico">＋</span>
              <small>点击选择文件</small>
            </template>
          </label>
        </div>
        <div class="field">
          <label>资源名称（留空用文件名）</label>
          <input v-model="draft.name" class="input" placeholder="如：Vue3 学习路线.pdf" />
        </div>
        <div class="field">
          <label>分类</label>
          <select v-model="draft.categoryId" class="select">
            <option :value="undefined">不分类</option>
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
        </div>
        <div class="field">
          <label>描述</label>
          <input v-model="draft.description" class="input" placeholder="一句话说明用途" />
        </div>
      </div>
      <div class="up-actions">
        <button class="btn btn-sm" @click="cancelUpload">取消</button>
        <button class="btn btn-sm btn-primary" :disabled="!file || uploading" @click="submitUpload">
          {{ uploading ? `上传中 ${progress}%` : '开始上传' }}
        </button>
      </div>
    </div>

    <!-- 列表 -->
    <div class="table-wrap card">
      <table>
        <thead>
          <tr>
            <th>名称</th>
            <th style="width: 90px">类型</th>
            <th style="width: 90px">大小</th>
            <th style="width: 80px">下载</th>
            <th style="width: 170px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!list.length">
            <td colspan="5" class="empty-cell">还没有资源，点右上角「上传资源」</td>
          </tr>
          <tr v-for="r in list" :key="r.id">
            <td>
              <div class="r-name">{{ r.name }}</div>
              <div class="r-sub">{{ r.description || '—' }}</div>
            </td>
            <td><span class="badge gray">{{ extLabel(r.ext) }}</span></td>
            <td>{{ formatSize(r.size) }}</td>
            <td>{{ r.downloadCount || 0 }}</td>
            <td>
              <div class="ops">
                <a class="btn btn-sm" :href="r.url" target="_blank" rel="noopener">预览</a>
                <button class="btn btn-sm" @click="openEdit(r)">编辑</button>
                <button class="btn btn-sm btn-danger" @click="remove(r)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分类管理（折叠） -->
    <div class="card cat-panel">
      <div class="cat-head" @click="catOpen = !catOpen">
        <h3>资源分类</h3>
        <span class="muted small">{{ catOpen ? '收起' : '展开管理' }}</span>
      </div>
      <div v-if="catOpen" class="cat-body">
        <div class="cat-add">
          <input v-model="newCatName" class="input" placeholder="新分类名称" @keyup.enter="addCategory" />
          <button class="btn btn-sm" @click="addCategory">添加</button>
        </div>
        <div class="cat-list">
          <div v-for="c in categories" :key="c.id" class="cat-item">
            <input v-model="c.name" class="input" @change="saveCategory(c)" />
            <button class="btn btn-sm btn-danger" @click="delCategory(c)">删</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 编辑弹窗 -->
    <div v-if="editing" class="dialog-mask" @click.self="editing = null">
      <div class="dialog">
        <header class="d-head"><h2>编辑资源信息</h2><button class="close" @click="editing = null">✕</button></header>
        <div class="d-body">
          <div class="field"><label>名称</label><input v-model="editing.name" class="input" /></div>
          <div class="field"><label>描述</label><textarea v-model="editing.description" class="textarea" rows="2" /></div>
          <div class="field">
            <label>分类</label>
            <select v-model="editing.categoryId" class="select">
              <option :value="undefined">不分类</option>
              <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>
        </div>
        <footer class="d-foot">
          <button class="btn btn-sm" @click="editing = null">取消</button>
          <button class="btn btn-sm btn-primary" @click="saveEdit">保存</button>
        </footer>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import service, { del, get, post, put } from '@/utils/request'
import { extLabel, formatSize } from '@/utils/format'
import type { PageResult, ResourceCategory, ResourceVO } from '@/api/types'

const list = ref<ResourceVO[]>([])
const categories = ref<ResourceCategory[]>([])
const uploadOpen = ref(false)
const uploading = ref(false)
const progress = ref(0)
const file = ref<File | null>(null)
const maxMb = 100
const catOpen = ref(false)
const newCatName = ref('')
const editing = ref<any>(null)

const draft = reactive<{ name: string; description: string; categoryId?: number }>({
  name: '', description: '', categoryId: undefined
})

async function load() {
  const d = await get<PageResult<ResourceVO>>('/resources', { pageNum: 1, pageSize: 50 }).catch(() => null)
  list.value = d?.list || []
  categories.value = (await get<ResourceCategory[]>('/resource-categories').catch(() => [])) || []
}

function onPick(e: Event) {
  const input = e.target as HTMLInputElement
  file.value = input.files?.[0] || null
  if (file.value && !draft.name) draft.name = file.value.name.replace(/\.[^.]+$/, '')
}

function cancelUpload() {
  uploadOpen.value = false
  file.value = null
  Object.assign(draft, { name: '', description: '', categoryId: undefined })
}

/** 上传要显示进度，所以直接用 axios 实例并挂 onUploadProgress */
async function submitUpload() {
  if (!file.value) return
  if (file.value.size > maxMb * 1024 * 1024) {
    ElMessage.error(`文件不能超过 ${maxMb}MB`)
    return
  }
  uploading.value = true
  progress.value = 0
  try {
    const fd = new FormData()
    fd.append('file', file.value)
    if (draft.name) fd.append('name', draft.name)
    if (draft.description) fd.append('description', draft.description)
    if (draft.categoryId) fd.append('categoryId', String(draft.categoryId))

    await service.post('/resources/upload', fd, {
      onUploadProgress: (e) => {
        if (e.total) progress.value = Math.round((e.loaded / e.total) * 100)
      }
    })
    ElMessage.success('上传成功')
    cancelUpload()
    load()
  } finally {
    uploading.value = false
  }
}

function openEdit(r: ResourceVO) {
  editing.value = { ...r }
}

async function saveEdit() {
  if (!editing.value) return
  await put(`/resources/${editing.value.id}`, {
    name: editing.value.name,
    description: editing.value.description,
    categoryId: editing.value.categoryId
  })
  ElMessage.success('已保存')
  editing.value = null
  load()
}

async function remove(r: ResourceVO) {
  await ElMessageBox.confirm(`删除「${r.name}」？文件会一并删除`, '删除资源', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  })
  await del(`/resources/${r.id}`)
  ElMessage.success('已删除')
  load()
}

async function addCategory() {
  if (!newCatName.value.trim()) return
  await post('/resource-categories', { name: newCatName.value.trim(), sort: categories.value.length + 1 })
  newCatName.value = ''
  ElMessage.success('已添加')
  load()
}

async function saveCategory(c: ResourceCategory) {
  await post('/resource-categories', c)
  ElMessage.success('已更新')
}

async function delCategory(c: ResourceCategory) {
  await ElMessageBox.confirm(`删除分类「${c.name}」？资源本身不受影响`, '删除分类', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  })
  await del(`/resource-categories/${c.id}`)
  load()
}

onMounted(load)
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }

.upload-panel { padding: 18px; margin-bottom: 14px; }
.up-grid { display: grid; grid-template-columns: 200px 1fr 160px 1fr; gap: 14px; align-items: end; }
@media (max-width: 900px) { .up-grid { grid-template-columns: 1fr; } }
.drop {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  height: 78px;
  border: 1.5px dashed var(--c-border);
  border-radius: var(--r-md);
  cursor: pointer;
  font-size: var(--fs-xs);
  color: var(--c-muted);
  text-align: center;
  padding: 8px;
  overflow: hidden;
}
.drop.has { border-color: var(--c-brand); color: var(--c-brand); background: var(--brand-50); }
.drop b { font-size: var(--fs-sm); max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.drop-ico { font-size: 20px; line-height: 1; }
.up-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 14px; }

.table-wrap { padding: 6px 14px 10px; overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: var(--fs-sm); }
th { text-align: left; font-size: var(--fs-xs); color: var(--c-muted); font-weight: 600; padding: 12px 8px; border-bottom: 1px solid var(--c-border); white-space: nowrap; }
td { padding: 12px 8px; border-bottom: 1px solid var(--c-border-soft); }
tr:last-child td { border-bottom: 0; }
.r-name { font-weight: 600; }
.r-sub { font-size: var(--fs-xs); color: var(--c-muted); margin-top: 2px; }
.empty-cell { text-align: center; color: var(--c-muted); padding: 40px 0; }
.ops { display: flex; gap: 5px; flex-wrap: wrap; }

.cat-panel { padding: 0; margin-top: 14px; }
.cat-head { display: flex; align-items: center; justify-content: space-between; padding: 14px 18px; cursor: pointer; }
.cat-head h3 { font-size: var(--fs-sm); }
.cat-body { padding: 0 18px 18px; }
.cat-add { display: flex; gap: 8px; margin-bottom: 12px; }
.cat-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 8px; }
.cat-item { display: flex; gap: 6px; }
.small { font-size: var(--fs-xs); }

.dialog-mask { position: fixed; inset: 0; z-index: 500; background: rgba(15,23,42,.45); display: grid; place-items: center; padding: 20px; }
.dialog { width: 480px; max-width: 100%; background: var(--c-surface); border-radius: var(--r-card); box-shadow: var(--shadow-3); overflow: hidden; }
.d-head { display: flex; align-items: center; justify-content: space-between; padding: 16px 22px; border-bottom: 1px solid var(--c-border-soft); }
.d-head h2 { font-size: var(--fs-md); }
.d-body { padding: 18px 22px; }
.d-foot { display: flex; justify-content: flex-end; gap: 8px; padding: 14px 22px; border-top: 1px solid var(--c-border-soft); }
.close { width: 30px; height: 30px; border-radius: 50%; border: 0; background: transparent; color: var(--c-muted); cursor: pointer; }
</style>
