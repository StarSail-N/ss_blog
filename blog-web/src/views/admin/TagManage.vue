<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>标签管理</h1>
        <p>标签是横向串联，比分类更细；出现同义标签时用「合并」</p>
      </div>
      <div class="head-actions">
        <button class="btn btn-sm" @click="mergeMode = !mergeMode">
          {{ mergeMode ? '退出合并' : '合并标签' }}
        </button>
        <button class="btn btn-sm btn-primary" @click="openCreate">新增标签</button>
      </div>
    </div>

    <div v-if="mergeMode" class="merge-tip card">
      选中两个标签：第一个是「被合并」的（会消失），第二个是「保留」的（承接文章）
      <span v-if="picked.length">已选：{{ picked.map(id => nameOf(id)).join(' → ') }}</span>
    </div>

    <div class="tag-grid">
      <div
        v-for="t in list"
        :key="t.id"
        class="tag-card card"
        :class="{ picked: picked.includes(t.id) }"
        @click="onCardClick(t)"
      >
        <div class="tag-main">
          <b>{{ t.name }}</b>
          <code>{{ t.slug }}</code>
        </div>
        <span class="badge gray">{{ t.articleCount }} 篇</span>
        <div v-if="!mergeMode" class="tag-ops">
          <button class="btn btn-sm" @click.stop="openEdit(t)">改</button>
          <button class="btn btn-sm btn-danger" @click.stop="remove(t)">删</button>
        </div>
      </div>

      <div v-if="!list.length" class="empty" style="grid-column: 1 / -1">
        <div class="empty-ico">#</div>
        <h3>还没有标签</h3>
        <p>写文章时可以顺手用标签，也可以在这里先建好</p>
      </div>
    </div>

    <div v-if="dialog" class="dialog-mask" @click.self="dialog = false">
      <div class="dialog">
        <header class="d-head">
          <h2>{{ form.id ? '编辑标签' : '新增标签' }}</h2>
          <button class="close" @click="dialog = false">✕</button>
        </header>
        <div class="d-body">
          <div class="field">
            <label>标签名</label>
            <input v-model="form.name" class="input" placeholder="如：Spring Boot" />
          </div>
          <div class="field">
            <label>别名 slug（小写字母数字连字符）</label>
            <input v-model="form.slug" class="input" placeholder="如：spring-boot" />
          </div>
        </div>
        <footer class="d-foot">
          <button class="btn btn-sm" @click="dialog = false">取消</button>
          <button class="btn btn-sm btn-primary" @click="submit">保存</button>
        </footer>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { del, get, post, put } from '@/utils/request'
import type { TagVO } from '@/api/types'

const list = ref<TagVO[]>([])
const dialog = ref(false)
const mergeMode = ref(false)
const picked = ref<number[]>([])
const form = reactive<any>({ id: undefined, name: '', slug: '' })

const nameOf = (id: number) => list.value.find(t => t.id === id)?.name || String(id)

async function load() {
  list.value = (await get<TagVO[]>('/tags').catch(() => [])) || []
}

function openCreate() {
  Object.assign(form, { id: undefined, name: '', slug: '' })
  dialog.value = true
}

function openEdit(t: TagVO) {
  Object.assign(form, { ...t })
  dialog.value = true
}

async function submit() {
  if (!form.name.trim()) { ElMessage.warning('标签名不能为空'); return }
  if (!/^[a-z0-9-]+$/.test(form.slug)) { ElMessage.warning('别名只能小写字母、数字、连字符'); return }
  if (form.id) await put(`/tags/${form.id}`, form)
  else await post('/tags', form)
  ElMessage.success('已保存')
  dialog.value = false
  load()
}

async function remove(t: TagVO) {
  await ElMessageBox.confirm(`删除标签「${t.name}」？文章本身不受影响`, '删除标签', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  })
  await del(`/tags/${t.id}`)
  load()
}

/** 合并模式：点两个标签，第一次是被合并方，第二次是保留方 */
async function onCardClick(t: TagVO) {
  if (!mergeMode.value) return
  if (picked.value.includes(t.id)) {
    picked.value = picked.value.filter(x => x !== t.id)
    return
  }
  picked.value.push(t.id)
  if (picked.value.length === 2) {
    const [fromId, toId] = picked.value
    await ElMessageBox.confirm(
      `把「${nameOf(fromId)}」合并到「${nameOf(toId)}」，前者会删除`,
      '确认合并',
      { confirmButtonText: '合并', cancelButtonText: '取消', type: 'warning' }
    )
    await post(`/tags/merge?fromId=${fromId}&toId=${toId}`)
    ElMessage.success('已合并')
    picked.value = []
    mergeMode.value = false
    load()
  }
}

onMounted(load)
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.head-actions { display: flex; gap: 8px; }
.merge-tip { padding: 12px 16px; font-size: var(--fs-sm); color: var(--c-text-sub); margin-bottom: 14px; display: flex; gap: 10px; flex-wrap: wrap; }

.tag-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 12px; }
.tag-card {
  padding: 14px 16px;
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: default;
}
.tag-card.picked { border-color: var(--c-brand); background: var(--brand-50); }
.tag-main { min-width: 0; flex: 1; }
.tag-main b { display: block; font-size: var(--fs-sm); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tag-main code { font-size: 10px; color: var(--c-muted); }
.tag-ops { display: flex; gap: 4px; opacity: 0; transition: var(--t-fast); }
.tag-card:hover .tag-ops { opacity: 1; }

.dialog-mask { position: fixed; inset: 0; z-index: 500; background: rgba(15,23,42,.45); display: grid; place-items: center; padding: 20px; }
.dialog { width: 460px; max-width: 100%; background: var(--c-surface); border-radius: var(--r-card); box-shadow: var(--shadow-3); overflow: hidden; }
.d-head { display: flex; align-items: center; justify-content: space-between; padding: 16px 22px; border-bottom: 1px solid var(--c-border-soft); }
.d-head h2 { font-size: var(--fs-md); }
.d-body { padding: 18px 22px; }
.d-foot { display: flex; justify-content: flex-end; gap: 8px; padding: 14px 22px; border-top: 1px solid var(--c-border-soft); }
.close { width: 30px; height: 30px; border-radius: 50%; border: 0; background: transparent; color: var(--c-muted); cursor: pointer; }
</style>
