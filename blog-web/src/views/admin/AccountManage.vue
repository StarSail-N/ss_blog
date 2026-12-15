<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>管理员账号</h1>
        <p>新增后台管理员，或修改已有账号的用户名与密码；改动直接写入 user 表</p>
      </div>
      <button class="btn btn-sm btn-primary" @click="openCreate">新增管理员</button>
    </div>

    <div class="card panel">
      <div v-if="loading" class="muted">加载中…</div>
      <div v-else-if="!list.length" class="empty">
        <div class="empty-ico">♙</div>
        <h3>暂无管理员账号</h3>
        <p>点右上角「新增管理员」创建第一个</p>
      </div>

      <div v-else class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>用户名</th>
              <th>昵称</th>
              <th>最近登录</th>
              <th>创建时间</th>
              <th style="width: 96px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="a in list" :key="a.id">
              <td>
                <b>{{ a.username }}</b>
                <span v-if="isSelf(a)" class="badge">当前登录</span>
              </td>
              <td>{{ a.nickname || '—' }}</td>
              <td>{{ a.lastLoginAt ? formatDateTime(a.lastLoginAt) : '从未登录' }}</td>
              <td>{{ a.createTime ? formatDate(a.createTime) : '—' }}</td>
              <td>
                <button class="btn btn-sm" @click="openEdit(a)">修改</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <p class="tip">
        密码只保存 BCrypt 哈希，接口不会返回；修改用户名/密码后，旧 Token 在有效期内仍可用，需要强制下线请退出后重新登录。
      </p>
    </div>

    <!-- 新增 / 修改弹窗 -->
    <div v-if="dialog" class="modal-mask" @click.self="dialog = false">
      <div class="modal card">
        <header class="m-head">
          <h2>{{ editing ? '修改管理员' : '新增管理员' }}</h2>
          <button class="close" @click="dialog = false">✕</button>
        </header>

        <div class="m-body">
          <div class="field">
            <label>用户名</label>
            <input v-model="form.username" class="input" placeholder="字母开头，3-30 位字母/数字/下划线" autocomplete="off" />
          </div>
          <div class="field">
            <label>昵称</label>
            <input v-model="form.nickname" class="input" placeholder="展示名（可空，默认同用户名）" autocomplete="off" />
          </div>
          <div class="field">
            <label>{{ editing ? '新密码（留空则不修改）' : '初始密码' }}</label>
            <input v-model="form.password" class="input" type="password" placeholder="6-64 位" autocomplete="new-password" />
          </div>
          <p v-if="editing" class="m-tip">当前用户名：<b>{{ editing.username }}</b></p>
        </div>

        <footer class="m-foot">
          <button class="btn btn-sm" @click="dialog = false">取消</button>
          <button class="btn btn-sm btn-primary" :disabled="saving" @click="submit">
            {{ saving ? '保存中…' : '保存' }}
          </button>
        </footer>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { get, post, put } from '@/utils/request'
import { formatDate, formatDateTime } from '@/utils/format'
import type { AdminVO } from '@/api/types'

/**
 * 管理员账号管理页。
 * 对接：
 *   GET  /admins        列表（后端用 AdminVO 组装，永远不含 password）
 *   POST /admins        新增（username + password + nickname）
 *   PUT  /admins/{id}   修改（password 留空 = 不改）
 */
const list = ref<AdminVO[]>([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
/** 非空表示修改模式；同时记住原用户名，用于"当前登录"标记 */
const editing = ref<AdminVO | null>(null)

const form = reactive({ username: '', nickname: '', password: '' })

/** 当前浏览器登录的用户名（登录时后端返回，存在 localStorage） */
function currentUsername(): string {
  return (localStorage.getItem('username') || 'admin').trim()
}
function isSelf(a: AdminVO) {
  return a.username === currentUsername()
}

async function load() {
  loading.value = true
  try {
    list.value = (await get<AdminVO[]>('/admins').catch(() => [])) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = null
  form.username = ''
  form.nickname = ''
  form.password = ''
  dialog.value = true
}

function openEdit(a: AdminVO) {
  editing.value = a
  form.username = a.username
  form.nickname = a.nickname || ''
  form.password = ''          // 密码不回显，留空表示不改
  dialog.value = true
}

/** 前端先做一遍校验，错误提示更即时；后端仍然会再校验一次（不能只信前端） */
function validate(): string | null {
  const username = form.username.trim()
  if (!/^[a-zA-Z][a-zA-Z0-9_]{2,29}$/.test(username)) {
    return '用户名需以字母开头，3-30 位字母、数字或下划线'
  }
  if (!editing.value && !form.password) return '请填写初始密码'
  if (form.password && (form.password.length < 6 || form.password.length > 64)) {
    return '密码长度需为 6-64 位'
  }
  return null
}

async function submit() {
  const err = validate()
  if (err) { ElMessage.warning(err); return }

  saving.value = true
  try {
    const payload: Record<string, string> = {
      username: form.username.trim(),
      nickname: form.nickname.trim()
    }
    if (form.password) payload.password = form.password

    if (editing.value) {
      await put(`/admins/${editing.value.id}`, payload)
      ElMessage.success('已保存修改')
    } else {
      await post<number>('/admins', payload)
      ElMessage.success('管理员已创建，可用新账号登录')
    }
    dialog.value = false
    await load()
  } catch {
    // 错误提示由请求层统一弹出（如"用户名已存在"）
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.panel { padding: 22px; }
.table-wrap { overflow-x: auto; }
.table { width: 100%; border-collapse: collapse; font-size: var(--fs-sm); }
.table th {
  text-align: left;
  font-weight: 600;
  color: var(--c-muted);
  font-size: var(--fs-xs);
  padding: 10px 12px;
  border-bottom: 1px solid var(--c-border);
  white-space: nowrap;
}
.table td {
  padding: 12px;
  border-bottom: 1px solid var(--c-border-soft);
  color: var(--c-text-sub);
  white-space: nowrap;
}
.table td b { color: var(--c-text); }
.badge {
  margin-left: 8px;
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--brand-50);
  color: var(--c-brand);
  font-size: 11px;
}
.tip { margin-top: 14px; font-size: var(--fs-xs); color: var(--c-muted); line-height: 1.7; }

.modal-mask {
  position: fixed; inset: 0; z-index: 300;
  background: rgba(15, 23, 42, .45);
  display: grid; place-items: center;
  padding: 20px;
}
.modal { width: 100%; max-width: 440px; padding: 0; overflow: hidden; }
.m-head {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 20px; border-bottom: 1px solid var(--c-border-soft);
}
.m-head h2 { font-size: var(--fs-md); }
.close { border: none; background: none; color: var(--c-muted); font-size: 16px; cursor: pointer; }
.m-body { padding: 18px 20px; display: grid; gap: 14px; }
.m-tip { font-size: var(--fs-xs); color: var(--c-muted); }
.m-foot {
  display: flex; justify-content: flex-end; gap: 8px;
  padding: 14px 20px; border-top: 1px solid var(--c-border-soft);
}
</style>
