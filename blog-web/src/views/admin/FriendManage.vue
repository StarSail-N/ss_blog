<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>友情链接</h1>
        <p>友链是博客之间互相导流的老传统，前台 /friends 页展示</p>
      </div>
      <button class="btn btn-sm btn-primary" @click="openCreate">新增友链</button>
    </div>

    <div class="table-wrap card">
      <table>
        <thead>
          <tr>
            <th style="width: 60px">图标</th>
            <th style="width: 160px">站点名</th>
            <th>地址</th>
            <th>介绍</th>
            <th style="width: 70px">排序</th>
            <th style="width: 80px">显示</th>
            <th style="width: 120px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!list.length">
            <td colspan="7" class="empty-cell">还没有友链，点右上角新增</td>
          </tr>
          <tr v-for="l in list" :key="l.id">
            <td>
              <img v-if="l.avatar" class="fav" :src="l.avatar" alt="" />
              <span v-else class="fav fav-fallback">{{ l.name.slice(0, 1) }}</span>
            </td>
            <td><b>{{ l.name }}</b></td>
            <td><a class="link" :href="l.url" target="_blank" rel="noopener">{{ l.url }}</a></td>
            <td class="muted small">{{ l.description || '—' }}</td>
            <td>{{ l.sort ?? 0 }}</td>
            <td>
              <span class="badge" :class="l.visible ? 'green' : 'gray'">{{ l.visible ? '显示' : '隐藏' }}</span>
            </td>
            <td>
              <div class="ops">
                <button class="btn btn-sm" @click="openEdit(l)">编辑</button>
                <button class="btn btn-sm btn-danger" @click="remove(l)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="dialog" class="dialog-mask" @click.self="dialog = false">
      <div class="dialog">
        <header class="d-head"><h2>{{ form.id ? '编辑友链' : '新增友链' }}</h2><button class="close" @click="dialog = false">✕</button></header>
        <div class="d-body">
          <div class="field"><label>站点名</label><input v-model="form.name" class="input" placeholder="如：某某的博客" /></div>
          <div class="field"><label>站点地址</label><input v-model="form.url" class="input" placeholder="https://example.com" /></div>
          <div class="field"><label>介绍</label><input v-model="form.description" class="input" placeholder="一句话介绍对方" /></div>
          <div class="row-2">
            <div class="field"><label>排序</label><input v-model.number="form.sort" type="number" class="input" /></div>
            <div class="field">
              <label>前台显示</label>
              <select v-model.number="form.visible" class="select">
                <option :value="1">显示</option>
                <option :value="0">隐藏</option>
              </select>
            </div>
          </div>
          <div class="field">
            <label>图标（可选）</label>
            <div class="avatar-row">
              <span class="fav-preview">
                <img v-if="form.avatar" :src="form.avatar" alt="" />
                <span v-else>{{ (form.name || '?').slice(0, 1) }}</span>
              </span>
              <label class="btn btn-sm">
                上传图标
                <input type="file" accept="image/*" hidden @change="onAvatar" />
              </label>
              <button v-if="form.avatar" class="btn btn-sm btn-danger" @click="form.avatar = ''">移除</button>
            </div>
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
import { del, get, post, upload } from '@/utils/request'
import type { FriendLink, UploadResult } from '@/api/types'

const list = ref<FriendLink[]>([])
const dialog = ref(false)
const form = reactive<FriendLink>({ name: '', url: '', description: '', avatar: '', sort: 0, visible: 1 })

async function load() {
  list.value = (await get<FriendLink[]>('/friend-links/manage').catch(() => [])) || []
}

function openCreate() {
  Object.assign(form, { id: undefined, name: '', url: '', description: '', avatar: '', sort: list.value.length + 1, visible: 1 })
  dialog.value = true
}

function openEdit(l: FriendLink) {
  Object.assign(form, { ...l })
  dialog.value = true
}

async function onAvatar(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  const res = await upload<UploadResult>('/upload/image', file, { category: 'friend' })
  form.avatar = res.url
}

async function submit() {
  if (!form.name.trim() || !form.url.trim()) { ElMessage.warning('站点名和地址必填'); return }
  await post('/friend-links', form)
  ElMessage.success('已保存')
  dialog.value = false
  load()
}

async function remove(l: FriendLink) {
  await ElMessageBox.confirm(`删除友链「${l.name}」？`, '删除友链', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  })
  await del(`/friend-links/${l.id}`)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.table-wrap { padding: 6px 14px 10px; overflow-x: auto; }
table { width: 100%; border-collapse: collapse; font-size: var(--fs-sm); }
th { text-align: left; font-size: var(--fs-xs); color: var(--c-muted); font-weight: 600; padding: 12px 8px; border-bottom: 1px solid var(--c-border); white-space: nowrap; }
td { padding: 12px 8px; border-bottom: 1px solid var(--c-border-soft); }
tr:last-child td { border-bottom: 0; }
.fav { width: 28px; height: 28px; border-radius: 8px; object-fit: cover; }
.fav-fallback { display: grid; place-items: center; font-size: 12px; font-weight: 800; color: #fff; background: linear-gradient(135deg, var(--brand-400), var(--c-brand)); }
.link { color: var(--c-brand); font-size: var(--fs-xs); word-break: break-all; }
.small { font-size: var(--fs-xs); }
.empty-cell { text-align: center; color: var(--c-muted); padding: 40px 0; }
.ops { display: flex; gap: 5px; }

.dialog-mask { position: fixed; inset: 0; z-index: 500; background: rgba(15,23,42,.45); display: grid; place-items: center; padding: 20px; }
.dialog { width: 540px; max-width: 100%; background: var(--c-surface); border-radius: var(--r-card); box-shadow: var(--shadow-3); overflow: hidden; }
.d-head { display: flex; align-items: center; justify-content: space-between; padding: 16px 22px; border-bottom: 1px solid var(--c-border-soft); }
.d-head h2 { font-size: var(--fs-md); }
.d-body { padding: 18px 22px; }
.d-foot { display: flex; justify-content: flex-end; gap: 8px; padding: 14px 22px; border-top: 1px solid var(--c-border-soft); }
.close { width: 30px; height: 30px; border-radius: 50%; border: 0; background: transparent; color: var(--c-muted); cursor: pointer; }
.row-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.avatar-row { display: flex; align-items: center; gap: 10px; }
.fav-preview { width: 40px; height: 40px; border-radius: 10px; overflow: hidden; display: grid; place-items: center; background: var(--c-hover); font-weight: 800; color: var(--c-brand); }
.fav-preview img { width: 100%; height: 100%; object-fit: cover; }
</style>
