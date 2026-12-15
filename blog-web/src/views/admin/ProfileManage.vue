<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>个人信息</h1>
        <p>首页名片胶囊与「关于我」页面的全部数据都在这里维护</p>
      </div>
      <button class="btn btn-sm btn-primary" @click="saveCurrent">保存当前页</button>
    </div>

    <div class="tabs">
      <button
        v-for="t in tabs"
        :key="t.key"
        class="tab"
        :class="{ active: tab === t.key }"
        @click="tab = t.key"
      >{{ t.label }}</button>
    </div>

    <!-- ============ 名片 ============ -->
    <div v-if="tab === 'base'" class="card panel">
      <div class="base-grid">
        <div class="avatar-col">
          <span class="avatar-preview">
            <img v-if="profile.avatar" :src="profile.avatar" alt="" />
            <span v-else>{{ (profile.name || '墨').slice(0, 1) }}</span>
          </span>
          <label class="btn btn-sm">
            上传头像
            <input type="file" accept="image/*" hidden @change="onAvatar" />
          </label>
          <button v-if="profile.avatar" class="btn btn-sm btn-danger" @click="profile.avatar = ''">移除</button>
          <p class="tip">留空时前台会显示"名字首字"的文字头像</p>
        </div>

        <div class="fields">
          <div class="row-2">
            <div class="field"><label>名字</label><input v-model="profile.name" class="input" /></div>
            <div class="field"><label>身份头衔</label><input v-model="profile.title" class="input" placeholder="如：全栈开发工程师" /></div>
          </div>
          <div class="field"><label>一句话简介</label><input v-model="profile.bio" class="input" /></div>
          <div class="row-2">
            <div class="field"><label>邮箱</label><input v-model="profile.email" class="input" /></div>
            <div class="field"><label>GitHub</label><input v-model="profile.github" class="input" /></div>
          </div>
          <div class="row-2">
            <div class="field"><label>QQ</label><input v-model="profile.qq" class="input" /></div>
            <div class="field"><label>微信</label><input v-model="profile.wechat" class="input" /></div>
          </div>
        </div>
      </div>
    </div>

    <!-- ============ 技能 ============ -->
    <div v-if="tab === 'skill'" class="card panel">
      <div class="list-head">
        <h3>技能（首页右栏标签 + 关于页进度条）</h3>
        <button class="btn btn-sm" @click="addSkill">新增技能</button>
      </div>
      <div v-for="(s, i) in skills" :key="s.id ?? 'n' + i" class="row-item">
        <input v-model="s.name" class="input" placeholder="技能名" />
        <input v-model.number="s.percent" type="number" min="0" max="100" class="input narrow" placeholder="%" />
        <input v-model.number="s.sort" type="number" class="input narrow" placeholder="排序" />
        <button class="btn btn-sm" @click="saveSkill(s, i)">保存</button>
        <button class="btn btn-sm btn-danger" @click="delSkill(s, i)">删</button>
      </div>
      <p v-if="!skills.length" class="muted small">还没有技能</p>
    </div>

    <!-- ============ 时间线 ============ -->
    <div v-if="tab === 'timeline'" class="card panel">
      <div class="list-head">
        <h3>成长时间线</h3>
        <button class="btn btn-sm" @click="addTimeline">新增</button>
      </div>
      <div v-for="(t, i) in timeline" :key="t.id ?? 'n' + i" class="row-item col">
        <div class="row-2">
          <input v-model="t.year" class="input" placeholder="年份，如 2026" />
          <input v-model="t.title" class="input" placeholder="标题" />
        </div>
        <input v-model="t.description" class="input" placeholder="描述" />
        <div class="row-ops">
          <input v-model.number="t.sort" type="number" class="input narrow" placeholder="排序" />
          <button class="btn btn-sm" @click="saveTimeline(t, i)">保存</button>
          <button class="btn btn-sm btn-danger" @click="delTimeline(t, i)">删</button>
        </div>
      </div>
      <p v-if="!timeline.length" class="muted small">还没有时间线</p>
    </div>

    <!-- ============ 项目 ============ -->
    <div v-if="tab === 'project'" class="card panel">
      <div class="list-head">
        <h3>我的项目（关于我页微信下方）</h3>
        <button class="btn btn-sm" @click="addProject">新增</button>
      </div>
      <div v-for="(p, i) in projects" :key="p.id ?? 'n' + i" class="row-item col">
        <div class="row-2">
          <input v-model="p.name" class="input" placeholder="项目名" />
          <input v-model="p.url" class="input" placeholder="https://github.com/..." />
        </div>
        <input v-model="p.description" class="input" placeholder="一句话说明" />
        <div class="row-ops">
          <input v-model.number="p.sort" type="number" class="input narrow" placeholder="排序" />
          <button class="btn btn-sm" @click="saveProject(p, i)">保存</button>
          <button class="btn btn-sm btn-danger" @click="delProject(p, i)">删</button>
        </div>
      </div>
      <p v-if="!projects.length" class="muted small">还没有项目</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { del, get, post, put, upload } from '@/utils/request'
import type { AboutVO, ProjectItem, Skill, TimelineItem, UploadResult } from '@/api/types'

const tabs = [
  { key: 'base', label: '名片' },
  { key: 'skill', label: '技能' },
  { key: 'timeline', label: '时间线' },
  { key: 'project', label: '项目' }
]
const tab = ref('base')

const profile = reactive<any>({
  name: '', avatar: '', bio: '', title: '', email: '', qq: '', wechat: '', github: ''
})
const skills = ref<Skill[]>([])
const timeline = ref<TimelineItem[]>([])
const projects = ref<ProjectItem[]>([])

async function load() {
  const d = await get<AboutVO>('/profile/admin/detail').catch(() => null)
  if (!d) return
  Object.assign(profile, {
    id: d.profile?.id,
    name: d.profile?.name || '',
    avatar: d.profile?.avatar || '',
    bio: d.profile?.bio || '',
    title: (d.profile as any)?.title || '',
    email: d.profile?.email || '',
    qq: d.profile?.qq || '',
    wechat: d.profile?.wechat || '',
    github: d.profile?.github || ''
  })
  skills.value = d.skills || []
  timeline.value = d.timeline || []
  projects.value = d.projects || []
}

async function onAvatar(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  const res = await upload<UploadResult>('/upload/image', file, { category: 'avatar' })
  profile.avatar = res.url
  ElMessage.success('头像已上传，记得保存')
}

async function saveCurrent() {
  if (tab.value === 'base') {
    await put('/profile/admin/base', profile)
    ElMessage.success('名片已保存')
  } else if (tab.value === 'skill') {
    for (const s of skills.value) await post('/profile/admin/skill', s)
    ElMessage.success('技能已保存')
  } else if (tab.value === 'timeline') {
    for (const t of timeline.value) await post('/profile/admin/timeline', t)
    ElMessage.success('时间线已保存')
  } else {
    for (const p of projects.value) await post('/profile/admin/project', p)
    ElMessage.success('项目已保存')
  }
  load()
}

function addSkill() {
  skills.value.push({ id: undefined as any, name: '', percent: 80, sort: skills.value.length + 1 } as any)
}
async function saveSkill(s: Skill, i: number) {
  const id = await post<number>('/profile/admin/skill', s)
  skills.value[i].id = id
  ElMessage.success('已保存')
}
async function delSkill(s: Skill, i: number) {
  if (s.id) await del(`/profile/admin/skill/${s.id}`)
  skills.value.splice(i, 1)
}

function addTimeline() {
  timeline.value.push({ id: undefined as any, year: String(new Date().getFullYear()), title: '', description: '', sort: timeline.value.length + 1 } as any)
}
async function saveTimeline(t: TimelineItem, i: number) {
  const id = await post<number>('/profile/admin/timeline', t)
  timeline.value[i].id = id
  ElMessage.success('已保存')
}
async function delTimeline(t: TimelineItem, i: number) {
  if (t.id) await del(`/profile/admin/timeline/${t.id}`)
  timeline.value.splice(i, 1)
}

function addProject() {
  projects.value.push({ id: undefined as any, name: '', url: '', description: '', sort: projects.value.length + 1 } as any)
}
async function saveProject(p: ProjectItem, i: number) {
  const id = await post<number>('/profile/admin/project', p)
  projects.value[i].id = id
  ElMessage.success('已保存')
}
async function delProject(p: ProjectItem, i: number) {
  if (p.id) {
    await ElMessageBox.confirm('确认删除这个项目？', '删除', { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' })
    await del(`/profile/admin/project/${p.id}`)
  }
  projects.value.splice(i, 1)
}

onMounted(load)
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }

.tabs { display: flex; gap: 6px; margin-bottom: 14px; }
.tab {
  padding: 7px 16px;
  border-radius: 999px;
  border: 1px solid var(--c-border);
  background: transparent;
  font-size: var(--fs-sm);
  color: var(--c-text-sub);
  cursor: pointer;
  transition: var(--t-fast);
}
.tab.active { background: var(--c-brand); border-color: var(--c-brand); color: var(--brand-contrast); }

.panel { padding: 22px; }
.base-grid { display: grid; grid-template-columns: 180px minmax(0, 1fr); gap: 26px; }
.avatar-col { display: flex; flex-direction: column; align-items: center; gap: 8px; }
.avatar-preview {
  width: 96px;
  height: 96px;
  border-radius: 50%;
  overflow: hidden;
  display: grid;
  place-items: center;
  font-size: 34px;
  font-weight: 800;
  color: #fff;
  background: linear-gradient(135deg, var(--brand-400), var(--c-brand));
  margin-bottom: 6px;
}
.avatar-preview img { width: 100%; height: 100%; object-fit: cover; }
.tip { font-size: 11px; color: var(--c-muted); text-align: center; margin-top: 6px; line-height: 1.5; }

.row-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.list-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.list-head h3 { font-size: var(--fs-sm); }

.row-item { display: grid; grid-template-columns: 1fr 90px 90px auto auto; gap: 8px; align-items: center; margin-bottom: 8px; }
.row-item.col { grid-template-columns: 1fr; gap: 8px; padding-bottom: 12px; border-bottom: 1px dashed var(--c-border-soft); }
.row-ops { display: flex; gap: 8px; justify-content: flex-end; }
.narrow { width: 100%; }
.small { font-size: var(--fs-xs); }

@media (max-width: 820px) {
  .base-grid { grid-template-columns: 1fr; }
  .row-2 { grid-template-columns: 1fr; }
  .row-item { grid-template-columns: 1fr; }
}
</style>
