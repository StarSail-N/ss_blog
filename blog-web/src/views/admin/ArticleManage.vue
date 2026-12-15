<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>文章管理</h1>
        <p>共 {{ total }} 篇 · 草稿与下架文章不会出现在前台</p>
      </div>
      <div class="head-actions">
        <button class="btn btn-sm" :disabled="rebuilding" @click="rebuildIndex">
          {{ rebuilding ? '重建中…' : '重建搜索索引' }}
        </button>
        <button class="btn btn-sm btn-primary" @click="openCreate">写文章</button>
      </div>
    </div>

    <!-- 筛选 -->
    <div class="toolbar card">
      <input v-model="query.keyword" class="input" placeholder="搜索标题 / 摘要" @keyup.enter="reload" />
      <select v-model="query.status" class="select" @change="reload">
        <option :value="undefined">全部状态</option>
        <option :value="1">已发布</option>
        <option :value="0">草稿</option>
        <option :value="2">已下架</option>
      </select>
      <select v-model="query.categoryId" class="select" @change="reload">
        <option :value="undefined">全部分类</option>
        <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
      </select>
      <button class="btn btn-sm" @click="reload">查询</button>
    </div>

    <!-- 列表 -->
    <div class="table-wrap card">
      <table>
        <thead>
          <tr>
            <th>标题</th>
            <th style="width: 90px">分类</th>
            <th style="width: 80px">状态</th>
            <th style="width: 70px">阅读</th>
            <th style="width: 100px">发布时间</th>
            <th style="width: 220px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!list.length">
            <td colspan="6" class="empty-cell">暂无文章，点右上角「写文章」开始</td>
          </tr>
          <tr v-for="a in list" :key="a.id">
            <td>
              <div class="t-title">
                <span v-if="a.isTop" class="badge orange">置顶</span>
                {{ a.title }}
              </div>
              <div class="t-sub">{{ a.summary || '—' }}</div>
            </td>
            <td>{{ a.categoryName || '—' }}</td>
            <td><span class="badge" :class="statusClass(a.status)">{{ statusText(a.status) }}</span></td>
            <td>{{ a.viewCount }}</td>
            <td class="t-sub">{{ formatDate(a.publishedAt) }}</td>
            <td>
              <div class="ops">
                <button class="btn btn-sm" @click="openEdit(a.id)">编辑</button>
                <button class="btn btn-sm" @click="toggleStatus(a)">{{ a.status === 1 ? '下架' : '发布' }}</button>
                <button class="btn btn-sm" @click="toggleTop(a)">{{ a.isTop ? '取消置顶' : '置顶' }}</button>
                <button class="btn btn-sm btn-danger" @click="remove(a)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="pager">
        <button class="btn btn-sm" :disabled="query.pageNum <= 1" @click="go(query.pageNum - 1)">上一页</button>
        <span>{{ query.pageNum }} / {{ Math.max(1, pages) }}</span>
        <button class="btn btn-sm" :disabled="query.pageNum >= pages" @click="go(query.pageNum + 1)">下一页</button>
      </div>
    </div>

    <!-- 编辑弹窗 -->
    <div v-if="dialog" class="dialog-mask" @click.self="dialog = false">
      <div class="dialog">
        <header class="d-head">
          <h2>{{ form.id ? '编辑文章' : '写文章' }}</h2>
          <button class="close" @click="dialog = false">✕</button>
        </header>

        <div class="d-body">
          <div class="field">
            <label>标题</label>
            <input v-model="form.title" class="input" placeholder="给文章起个准确的标题" />
          </div>

          <div class="row-3">
            <div class="field">
              <label>分类</label>
              <select v-model="form.categoryId" class="select">
                <option :value="undefined">不分类</option>
                <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
              </select>
            </div>
            <div class="field">
              <label>状态</label>
              <select v-model="form.status" class="select">
                <option :value="0">草稿</option>
                <option :value="1">发布</option>
                <option :value="2">下架</option>
              </select>
            </div>
            <div class="field">
              <label>置顶</label>
              <select v-model="form.isTop" class="select">
                <option :value="0">否</option>
                <option :value="1">是</option>
              </select>
            </div>
          </div>

          <div class="field">
            <label>标签</label>
            <div class="tag-select">
              <button
                v-for="t in tags"
                :key="t.id"
                type="button"
                class="tag-pill"
                :class="{ plain: !formTagIds.includes(t.id) }"
                @click="toggleTag(t.id)"
              >{{ t.name }}</button>
              <span v-if="!tags.length" class="muted small">还没有标签，先去「标签」页创建</span>
            </div>
          </div>

          <div class="field">
            <label>封面图（可选）</label>
            <div class="cover-row">
              <div class="cover-thumb">
                <img v-if="form.cover" :src="form.cover" alt="" />
                <span v-else>无封面</span>
              </div>
              <label class="btn btn-sm">
                上传封面
                <input type="file" accept="image/*" hidden @change="onCover" />
              </label>
              <button v-if="form.cover" class="btn btn-sm btn-danger" @click="form.cover = ''">移除</button>
            </div>
          </div>

          <div class="field">
            <label>摘要（留空自动截取正文前 120 字）</label>
            <textarea v-model="form.summary" class="textarea" rows="2" />
          </div>

          <div class="field">
            <label>正文（Markdown）</label>
            <MarkdownEditor v-model="form.content" :height="380" />
          </div>
        </div>

        <footer class="d-foot">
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { del, get, patch, post, put, upload } from '@/utils/request'
import { formatDate } from '@/utils/format'
import MarkdownEditor from '@/components/MarkdownEditor.vue'
import type { ArticleListVO, Category, PageResult, TagVO, UploadResult } from '@/api/types'

const list = ref<ArticleListVO[]>([])
const categories = ref<Category[]>([])
const tags = ref<TagVO[]>([])
const total = ref(0)
const pages = ref(1)

/**
 * 重建搜索索引：删旧索引 → 按最新 mapping 重建 → 全量灌已发布文章。
 * 什么时候用：换了 ES 机器、改了 mapping、索引被清、搜索莫名搜不到旧文章。
 */
const rebuilding = ref(false)
async function rebuildIndex() {
  rebuilding.value = true
  try {
    const n = await post<number>('/search/rebuild')
    ElMessage.success(`索引重建完成，共 ${n ?? 0} 篇已发布文章`)
  } catch {
    // 失败信息由请求层统一提示（可能是 ES 未启动）
  } finally {
    rebuilding.value = false
  }
}
const saving = ref(false)
const dialog = ref(false)

const query = reactive<{ pageNum: number; pageSize: number; keyword: string; status?: number; categoryId?: number }>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: undefined,
  categoryId: undefined
})

/** 表单字段与后端 ArticleSaveRequest 对齐 */
const form = reactive<any>({
  id: undefined, title: '', summary: '', content: '', cover: '',
  categoryId: undefined, status: 0, isTop: 0
})
const formTagIds = ref<number[]>([])

const statusText = (s?: number) => (s === 1 ? '已发布' : s === 2 ? '已下架' : '草稿')
const statusClass = (s?: number) => (s === 1 ? 'green' : s === 2 ? 'orange' : 'gray')

async function load() {
  const params: Record<string, unknown> = { pageNum: query.pageNum, pageSize: query.pageSize }
  if (query.keyword) params.keyword = query.keyword
  if (query.status !== undefined && query.status !== null) params.status = query.status
  if (query.categoryId) params.categoryId = query.categoryId
  const data = await get<PageResult<ArticleListVO>>('/articles/manage', params).catch(() => null)
  list.value = data?.list || []
  total.value = data?.total || 0
  pages.value = data?.pages || 1
}

function reload() { query.pageNum = 1; load() }
function go(p: number) { query.pageNum = p; load() }

function openCreate() {
  Object.assign(form, {
    id: undefined, title: '', summary: '', content: '', cover: '',
    categoryId: undefined, status: 0, isTop: 0
  })
  formTagIds.value = []
  dialog.value = true
}

async function openEdit(id: number) {
  const a = await get<any>(`/articles/${id}`).catch(() => null)
  if (!a) return
  Object.assign(form, {
    id: a.id, title: a.title, summary: a.summary || '', content: a.content || '',
    cover: a.cover || '', categoryId: a.categoryId ?? undefined,
    status: a.status ?? 0, isTop: a.isTop ?? 0
  })
  // 详情接口返回标签名，需要映射回 tagId 才能回填选中态
  formTagIds.value = (a.tags || [])
    .map((name: string) => tags.value.find(t => t.name === name)?.id)
    .filter((x: number | undefined): x is number => !!x)
  dialog.value = true
}

function toggleTag(id: number) {
  formTagIds.value = formTagIds.value.includes(id)
    ? formTagIds.value.filter(x => x !== id)
    : [...formTagIds.value, id]
}

async function onCover(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  const res = await upload<UploadResult>('/upload/image', file, { category: 'cover' })
  form.cover = res.url
  ElMessage.success('封面上传成功')
}

async function submit() {
  if (!form.title.trim()) { ElMessage.warning('请填写标题'); return }
  if (!form.content.trim()) { ElMessage.warning('正文不能为空'); return }
  saving.value = true
  try {
    const payload = { ...form, tagIds: formTagIds.value }
    if (form.id) await put(`/articles/${form.id}`, payload)
    else await post('/articles', payload)
    ElMessage.success('已保存')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(a: ArticleListVO) {
  const next = a.status === 1 ? 2 : 1
  await patch(`/articles/${a.id}/status?status=${next}`)
  ElMessage.success(next === 1 ? '已发布' : '已下架')
  load()
}

/** 置顶没有单独接口，复用更新接口把 isTop 改掉 */
async function toggleTop(a: ArticleListVO) {
  const d = await get<any>(`/articles/${a.id}`)
  await put(`/articles/${a.id}`, {
    title: d.title,
    summary: d.summary,
    content: d.content,
    cover: d.cover,
    categoryId: d.categoryId,
    status: d.status,
    isTop: a.isTop ? 0 : 1,
    tagIds: (d.tags || []).map((n: string) => tags.value.find(t => t.name === n)?.id).filter(Boolean)
  })
  ElMessage.success('已更新置顶状态')
  load()
}

async function remove(a: ArticleListVO) {
  await ElMessageBox.confirm(`确认删除《${a.title}》？`, '删除文章', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  })
  await del(`/articles/${a.id}`)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  const [c, t] = await Promise.all([
    get<Category[]>('/categories').catch(() => []),
    get<TagVO[]>('/tags').catch(() => [])
  ])
  categories.value = c || []
  tags.value = t || []
  load()
})
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.head-actions { display: flex; gap: 8px; flex-wrap: wrap; }

.toolbar { display: grid; grid-template-columns: 1fr 140px 140px auto; gap: 10px; padding: 12px; margin-bottom: 14px; }
@media (max-width: 760px) { .toolbar { grid-template-columns: 1fr; } }

.table-wrap { padding: 6px 12px 12px; overflow-x: auto; }
table { width: 100%; min-width: 820px; border-collapse: collapse; font-size: var(--fs-sm); }
th {
  text-align: left; font-weight: 600; font-size: var(--fs-xs);
  color: var(--c-muted); padding: 12px 10px;
  border-bottom: 1px solid var(--c-border); white-space: nowrap;
}
td { padding: 12px 10px; border-bottom: 1px solid var(--c-border-soft); vertical-align: top; }
tr:last-child td { border-bottom: 0; }
.t-title { font-weight: 600; color: var(--c-text); display: flex; align-items: center; gap: 6px; }
.t-sub { font-size: var(--fs-xs); color: var(--c-muted); margin-top: 3px; max-width: 380px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.empty-cell { text-align: center; color: var(--c-muted); padding: 40px 0; }
.ops { display: flex; gap: 5px; flex-wrap: wrap; }

.dialog-mask {
  position: fixed; inset: 0; z-index: 500;
  background: rgba(15, 23, 42, .45);
  display: grid; place-items: center; padding: 20px;
}
.dialog {
  width: 860px; max-width: 100%; max-height: 92dvh;
  display: flex; flex-direction: column;
  background: var(--c-surface); border-radius: var(--r-card);
  box-shadow: var(--shadow-3); overflow: hidden;
}
.d-head { display: flex; align-items: center; justify-content: space-between; padding: 16px 22px; border-bottom: 1px solid var(--c-border-soft); }
.d-head h2 { font-size: var(--fs-md); }
.d-body { padding: 18px 22px; overflow-y: auto; }
.d-foot { display: flex; justify-content: flex-end; gap: 8px; padding: 14px 22px; border-top: 1px solid var(--c-border-soft); }
.close { width: 30px; height: 30px; border-radius: 50%; border: 0; background: transparent; color: var(--c-muted); cursor: pointer; }
.close:hover { background: var(--c-hover); }

.row-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.tag-select { display: flex; flex-wrap: wrap; gap: 6px; }
.cover-row { display: flex; align-items: center; gap: 10px; }
.cover-thumb {
  width: 96px; height: 60px; border-radius: var(--r-sm); overflow: hidden;
  background: var(--c-hover); display: grid; place-items: center;
  font-size: var(--fs-xs); color: var(--c-muted);
}
.cover-thumb img { width: 100%; height: 100%; object-fit: cover; }
.small { font-size: var(--fs-xs); }

@media (max-width: 720px) { .row-3 { grid-template-columns: 1fr; } }
</style>
