<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>分类管理</h1>
        <p>分类决定文章的组织方式，别建太多，宁少勿滥</p>
      </div>
      <div class="head-actions">
        <button class="btn btn-sm" @click="recalculate">重算文章数</button>
        <button class="btn btn-sm btn-primary" @click="openCreate">新增分类</button>
      </div>
    </div>

    <div class="table-wrap card">
      <table>
        <thead>
          <tr>
            <th style="width: 160px">名称</th>
            <th style="width: 130px">别名(slug)</th>
            <th>描述</th>
            <th style="width: 70px">排序</th>
            <th style="width: 80px">文章数</th>
            <th style="width: 130px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!list.length">
            <td colspan="6" class="empty-cell">还没有分类，先建一个吧</td>
          </tr>
          <tr v-for="c in list" :key="c.id">
            <td><b>{{ c.name }}</b></td>
            <td><code class="slug">{{ c.slug }}</code></td>
            <td class="muted">{{ c.description || '—' }}</td>
            <td>{{ c.sort ?? 0 }}</td>
            <td>{{ c.articleCount ?? 0 }}</td>
            <td>
              <div class="ops">
                <button class="btn btn-sm" @click="openEdit(c)">编辑</button>
                <button class="btn btn-sm btn-danger" @click="remove(c)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="dialog" class="dialog-mask" @click.self="dialog = false">
      <div class="dialog">
        <header class="d-head">
          <h2>{{ form.id ? '编辑分类' : '新增分类' }}</h2>
          <button class="close" @click="dialog = false">✕</button>
        </header>
        <div class="d-body">
          <div class="field">
            <label>名称</label>
            <input v-model="form.name" class="input" placeholder="如：后端开发" />
          </div>
          <div class="field">
            <label>别名 slug（只允许小写字母、数字、连字符）</label>
            <input v-model="form.slug" class="input" placeholder="如：backend" />
          </div>
          <div class="field">
            <label>描述</label>
            <textarea v-model="form.description" class="textarea" rows="2" />
          </div>
          <div class="field">
            <label>排序（越小越靠前）</label>
            <input v-model.number="form.sort" type="number" class="input" />
          </div>
        </div>
        <footer class="d-foot">
          <button class="btn btn-sm" @click="dialog = false">取消</button>
          <button class="btn btn-sm btn-primary" :disabled="saving" @click="submit">保存</button>
        </footer>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { del, get, post, put } from '@/utils/request'
import type { Category } from '@/api/types'

const list = ref<Category[]>([])
const dialog = ref(false)
const saving = ref(false)
const form = reactive<any>({ id: undefined, name: '', slug: '', description: '', sort: 0 })

async function load() {
  list.value = (await get<Category[]>('/categories').catch(() => [])) || []
}

function openCreate() {
  Object.assign(form, { id: undefined, name: '', slug: '', description: '', sort: list.value.length + 1 })
  dialog.value = true
}

function openEdit(c: Category) {
  Object.assign(form, { ...c })
  dialog.value = true
}

async function submit() {
  if (!form.name.trim()) { ElMessage.warning('名称不能为空'); return }
  if (!/^[a-z0-9-]+$/.test(form.slug)) { ElMessage.warning('别名只能小写字母、数字、连字符'); return }
  saving.value = true
  try {
    if (form.id) await put(`/categories/${form.id}`, form)
    else await post('/categories', form)
    ElMessage.success('已保存')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(c: Category) {
  await ElMessageBox.confirm(`删除分类「${c.name}」？该分类下的文章会变成未分类`, '删除分类', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  })
  await del(`/categories/${c.id}`)
  ElMessage.success('已删除')
  load()
}

/** 文章数是冗余字段，数据不一致时用它重算一次 */
async function recalculate() {
  await post('/categories/recalculate')
  ElMessage.success('已重算')
  load()
}

onMounted(load)
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.head-actions { display: flex; gap: 8px; }
.table-wrap { padding: 6px 14px 10px; overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: var(--fs-sm); }
th { text-align: left; font-size: var(--fs-xs); color: var(--c-muted); font-weight: 600; padding: 12px 8px; border-bottom: 1px solid var(--c-border); white-space: nowrap; }
td { padding: 12px 8px; border-bottom: 1px solid var(--c-border-soft); }
tr:last-child td { border-bottom: 0; }
.slug { font-size: 11px; background: var(--c-hover); padding: 2px 7px; border-radius: 4px; color: var(--c-muted); }
.empty-cell { text-align: center; color: var(--c-muted); padding: 40px 0; }
.ops { display: flex; gap: 5px; }

.dialog-mask { position: fixed; inset: 0; z-index: 500; background: rgba(15,23,42,.45); display: grid; place-items: center; padding: 20px; }
.dialog { width: 520px; max-width: 100%; background: var(--c-surface); border-radius: var(--r-card); box-shadow: var(--shadow-3); overflow: hidden; }
.d-head { display: flex; align-items: center; justify-content: space-between; padding: 16px 22px; border-bottom: 1px solid var(--c-border-soft); }
.d-head h2 { font-size: var(--fs-md); }
.d-body { padding: 18px 22px; }
.d-foot { display: flex; justify-content: flex-end; gap: 8px; padding: 14px 22px; border-top: 1px solid var(--c-border-soft); }
.close { width: 30px; height: 30px; border-radius: 50%; border: 0; background: transparent; color: var(--c-muted); cursor: pointer; }
.close:hover { background: var(--c-hover); }
</style>
