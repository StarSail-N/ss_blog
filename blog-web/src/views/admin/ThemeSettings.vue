<template>
  <div>
    <div class="page-head row">
      <div>
        <h1>主题设置</h1>
        <p>改完即时预览，确认后点「保存并发布」全站生效</p>
      </div>
      <div class="head-actions">
        <button class="btn btn-sm" @click="resetAll">恢复默认</button>
        <button class="btn btn-sm btn-primary" :disabled="saving" @click="save">
          {{ saving ? '保存中…' : '保存并发布' }}
        </button>
      </div>
    </div>

    <div class="theme-grid">
      <!-- ================= 左：配置区 ================= -->
      <div class="config">

        <!-- ---------- 1. 明暗模式 ---------- -->
        <section class="card sec">
          <div class="sec-head">
            <h2>明暗模式</h2>
            <span class="hint">整站一次性切换，不存在只改一半的情况</span>
          </div>
          <div class="mode-list">
            <button
              v-for="m in modes"
              :key="m.value"
              class="mode-card"
              :class="{ active: form.mode === m.value }"
              @click="setMode(m.value)"
            >
              <!-- 用小块色板直观预览"全亮/全暗" -->
              <span class="swatch" :class="m.value">
                <i /><i /><i />
              </span>
              <b>{{ m.label }}</b>
              <small>{{ m.desc }}</small>
            </button>
          </div>
        </section>

        <!-- ---------- 2. 品牌色 ---------- -->
        <section class="card sec">
          <div class="sec-head">
            <h2>品牌色</h2>
            <span class="hint">系统会从这一个色推导出 7 级色阶，亮/暗各一套</span>
          </div>
          <div class="colors">
            <button
              v-for="c in presetColors"
              :key="c"
              class="dot"
              :style="{ background: c }"
              :class="{ active: form.brandColor.toLowerCase() === c.toLowerCase() }"
              :title="c"
              @click="pickColor(c)"
            />
            <label class="dot custom" :style="{ background: form.brandColor }">
              <input v-model="form.brandColor" type="color" @input="preview" />
            </label>
            <span class="color-code">{{ form.brandColor.toUpperCase() }}</span>
          </div>
        </section>

        <!-- ---------- 3. 毛玻璃 ---------- -->
        <section class="card sec">
          <div class="sec-head">
            <h2>容器毛玻璃</h2>
            <span class="hint">移动端与不支持的浏览器会自动降级为不透明</span>
          </div>

          <div class="row-2">
            <div class="field">
              <label>预设档位</label>
              <div class="seg">
                <button
                  v-for="p in presets"
                  :key="p.value"
                  :class="{ on: form.glass.preset === p.value }"
                  @click="usePreset(p.value)"
                >{{ p.label }}</button>
              </div>
            </div>
            <div class="field">
              <label>作用范围</label>
              <div class="seg">
                <button :class="{ on: form.glass.scope === 'global' }" @click="setScope('global')">全站统一</button>
                <button :class="{ on: form.glass.scope === 'local' }" @click="setScope('local')">仅卡片</button>
              </div>
            </div>
          </div>

          <div class="slider-row">
            <label>不透明度</label>
            <input v-model.number="form.glass.opacity" type="range" min="0" max="100" @input="preview" />
            <span>{{ form.glass.opacity }}%</span>
          </div>
          <div class="slider-row">
            <label>模糊半径</label>
            <input v-model.number="form.glass.blur" type="range" min="0" max="30" @input="preview" />
            <span>{{ form.glass.blur }}px</span>
          </div>
          <div class="slider-row">
            <label>边框亮度</label>
            <input v-model.number="form.glass.borderOpacity" type="range" min="0" max="100" @input="preview" />
            <span>{{ form.glass.borderOpacity }}%</span>
          </div>
        </section>

        <!-- ---------- 4. 页面背景 ---------- -->
        <section class="card sec">
          <div class="sec-head">
            <h2>页面背景</h2>
            <span class="hint">壁纸按 cover 铺满全屏——素材分辨率不够就会被放大发糊，先看下面的规格</span>
          </div>

          <div class="seg wide">
            <button :class="{ on: form.background.type === 'none' }" @click="setBgType('none')">纯色</button>
            <button :class="{ on: form.background.type === 'image' }" @click="setBgType('image')">图片壁纸</button>
            <button :class="{ on: form.background.type === 'video' }" @click="setBgType('video')">视频壁纸</button>
          </div>

          <!-- 规格与体检：写清"多大的素材才够铺满"，别等传完才发现糊 -->
          <div class="spec-box">
            <div class="spec-head">
              <b>铺满全屏需要多大？</b>
              <span>按「屏幕宽度 × 系统缩放」算，不是按浏览器窗口</span>
            </div>
            <ul>
              <li><b>图片壁纸</b>：至少 <b>1920 × 1080</b>；想细腻用 <b>2560 × 1440</b>（2K）或更高；16:9；JPG / WebP；单张建议 ≤ 10MB（上限 20MB）</li>
              <li><b>视频壁纸</b>：<b>1920 × 1080</b> 起，2K 屏用 <b>2560 × 1440</b>；MP4（H.264）；6–15 秒可循环；码率 8–12 Mbps；建议 ≤ 20MB（上限 200MB）</li>
              <li>
                <b>你的屏幕</b>：{{ screenSpec.text }} → 素材至少
                <b>{{ screenSpec.minW }} × {{ screenSpec.minH }}</b>
              </li>
              <li>「铺满裁切(cover)」会裁掉四周，主体放中间；「拉伸填满(fill)」会变形，不推荐</li>
            </ul>

            <!-- 素材归档与备份：文件存 upload/theme/，副本在 upload/theme-backup/，这里随时体检 -->
            <div class="asset-row">
              <div
                class="asset-sum"
                :class="{ bad: checkResult && checkResult.lost > 0, warn: checkResult && checkResult.restored > 0 }"
              >
                <template v-if="checking">正在检测背景素材…</template>
                <template v-else-if="checkResult">
                  {{ checkResult.summary }}
                  <span class="asset-path">目录 upload/theme/ · 备份 upload/theme-backup/</span>
                </template>
                <template v-else>尚未检测</template>
              </div>
              <button class="btn btn-sm" :disabled="checking" @click="refreshCheck(true)">
                {{ checking ? '检测中…' : '检测素材' }}
              </button>
            </div>
          </div>

          <template v-if="form.background.type !== 'none'">
            <!-- 当前背景预览 -->
            <div class="bg-current">
              <div class="bg-thumb">
                <video
                  v-if="form.background.type === 'video' && currentUrl"
                  :src="currentUrl" muted loop autoplay playsinline
                />
                <img v-else-if="currentUrl" :src="currentUrl" alt="" />
                <span v-else class="bg-empty">尚未选择背景</span>
              </div>
              <div class="bg-info">
                <p class="bg-url">{{ currentUrl || '—' }}</p>
                <div class="bg-btns">
                  <label class="btn btn-sm">
                    {{ uploading ? '上传中…' : '上传新背景' }}
                    <input
                      type="file"
                      hidden
                      :accept="form.background.type === 'video' ? 'video/*' : 'image/*'"
                      @change="onUpload"
                    />
                  </label>
                  <button v-if="currentUrl" class="btn btn-sm btn-danger" @click="removeCurrent">移除</button>
                </div>
              </div>
            </div>

            <!-- 壁纸库：多张时可每天轮换 -->
            <div v-if="form.background.urls.length" class="wallpapers">
              <div class="wall-title">壁纸库（{{ form.background.urls.length }}）</div>
              <div class="wall-list">
                <div
                  v-for="u in form.background.urls"
                  :key="u"
                  class="wall-item"
                  :class="{ active: u === form.background.url }"
                  @click="useWallpaper(u)"
                >
                  <img v-if="form.background.type === 'image'" :src="u" alt="" />
                  <video v-else :src="u" muted preload="metadata" />
                  <span class="del" title="删除" @click.stop="removeWallpaper(u)">×</span>
                </div>
              </div>
              <div class="field" style="margin-top: 10px">
                <label>切换方式</label>
                <div class="seg">
                  <button :class="{ on: form.background.rotate === 'fixed' }" @click="setRotate('fixed')">固定</button>
                  <button :class="{ on: form.background.rotate === 'daily' }" @click="setRotate('daily')">每天轮换</button>
                </div>
              </div>
            </div>

            <!-- 背景参数 -->
            <div class="row-2">
              <div class="field">
                <label>填充方式</label>
                <select v-model="form.background.fit" class="select" @change="preview">
                  <option value="cover">铺满裁切（cover）</option>
                  <option value="contain">完整显示（contain）</option>
                  <option value="fill">拉伸填满（fill）</option>
                </select>
              </div>
              <div class="field">
                <label>焦点位置</label>
                <select v-model="form.background.position" class="select" @change="preview">
                  <option value="center">居中</option>
                  <option value="top">顶部</option>
                  <option value="bottom">底部</option>
                </select>
              </div>
            </div>

            <div class="slider-row">
              <label>背景透明度</label>
              <input v-model.number="form.background.opacity" type="range" min="5" max="100" @input="preview" />
              <span>{{ form.background.opacity }}%</span>
            </div>
            <p class="slider-note">低于 50% 时壁纸会被页面底色冲淡（发灰发白）——不是图糊；想看原图质感请调到 80% 以上。</p>
            <div class="slider-row">
              <label>背景模糊</label>
              <input v-model.number="form.background.blur" type="range" min="0" max="30" @input="preview" />
              <span>{{ form.background.blur }}px</span>
            </div>
            <p class="slider-note">大于 0 会主动模糊整张背景；要清晰壁纸请保持 0。</p>
            <!-- 遮罩是"背景再花也能读正文"的保险，默认就给 45% -->
            <div class="slider-row">
              <label>可读性遮罩</label>
              <input v-model.number="form.background.mask" type="range" min="0" max="95" @input="preview" />
              <span>{{ form.background.mask }}%</span>
            </div>

            <template v-if="form.background.type === 'video'">
              <div class="row-2" style="margin-top: 6px">
                <label class="check"><input v-model="form.background.autoplay" type="checkbox" @change="preview" /> 自动播放</label>
                <label class="check"><input v-model="form.background.loop" type="checkbox" @change="preview" /> 循环播放</label>
              </div>
              <div class="slider-row">
                <label>音量</label>
                <input v-model.number="form.background.volume" type="range" min="0" max="100" @input="preview" />
                <span>{{ form.background.volume }}%</span>
              </div>
              <p class="warn">浏览器策略：非静音的视频无法自动播放，设为 0 才能进页面就播。</p>
            </template>
          </template>
        </section>

        <!-- ---------- 5. 页脚 ---------- -->
        <section class="card sec">
          <div class="sec-head">
            <h2>页脚</h2>
            <span class="hint">页脚与顶部导航使用同一套毛玻璃；这里只调它顶部的分隔线</span>
          </div>
          <div class="slider-row">
            <label>页脚分隔线</label>
            <input v-model.number="form.footer.divider" type="range" min="0" max="100" @input="preview" />
            <span>{{ form.footer.divider }}%</span>
          </div>
          <p class="slider-note">
            0% = 不显示横线（默认）；数值越大线条越明显。在深色或花哨主题下觉得页脚横线抢眼，就把它调低。
            页脚文案在「页面文案 → 全站 → 页脚版权文案」里改。
          </p>
        </section>
      </div>

      <!-- ================= 右：实时预览 ================= -->
      <aside class="preview">
        <div class="preview-title">实时预览</div>
        <div class="preview-stage">
          <div class="pv-bg" :style="previewBgStyle" />
          <div class="pv-card">
            <span class="pv-brand">品牌色</span>
            <h3>卡片标题</h3>
            <p>这是正文说明文字，用来观察对比度是否足够。</p>
            <div class="pv-tags"><span>Java</span><span>Vue3</span></div>
          </div>
        </div>
        <ul class="preview-tips">
          <li>切换明暗时，右上角与整站会同时变化</li>
          <li>背景透明度越低，正文越依赖"可读性遮罩"</li>
          <li>作用范围选"仅卡片"时，导航与侧栏保持不透明</li>
        </ul>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { get, upload } from '@/utils/request'
import { useThemeStore, DEFAULT_THEME, type ThemeConfig } from '@/stores/theme'
import type { ThemeAssetCheckVO, ThemeAssetVO } from '@/api/types'

const theme = useThemeStore()
const saving = ref(false)
const uploading = ref(false)

/** 表单是配置的深拷贝：改表单只影响预览，点保存才真正发布 */
const form = reactive<ThemeConfig>(JSON.parse(JSON.stringify(DEFAULT_THEME)))

/**
 * 当前屏幕信息：用来算"素材至少需要多大才能铺满"。
 * 注意是 screen（物理屏幕）× devicePixelRatio，不是 window.innerWidth：
 * 浏览器窗口可以随手拖小，但壁纸是按整块屏幕铺的。
 */
const screenInfo = ref({ w: 0, h: 0, dpr: 1 })
const screenSpec = computed(() => {
  const t = screenInfo.value
  if (!t.w || !t.h) return { text: '读取中…', minW: 2560, minH: 1440 }
  const physW = Math.round(t.w * t.dpr)
  const physH = Math.round(t.h * t.dpr)
  return {
    text: `${t.w}×${t.h}，缩放 ${t.dpr}x（物理 ${physW}×${physH}）`,
    minW: Math.max(1920, physW),
    minH: Math.max(1080, physH)
  }
})

/** 背景素材体检结果：是否有文件缺失、是否从备份恢复过 */
const checkResult = ref<ThemeAssetCheckVO | null>(null)
const checking = ref(false)

async function refreshCheck(notify = false) {
  checking.value = true
  try {
    const r = await get<ThemeAssetCheckVO>('/theme/background/check')
    checkResult.value = r
    if (notify) {
      if (r.lost > 0) ElMessage.warning(r.summary)
      else ElMessage.success(r.summary)
    }
  } catch {
    // 接口异常不打断页面编辑，状态区保持原样
  } finally {
    checking.value = false
  }
}

const modes = [
  { value: 'light' as const, label: '浅色', desc: '全站亮色' },
  { value: 'dark' as const, label: '深色', desc: '全站暗色' },
  { value: 'system' as const, label: '跟随系统', desc: '随系统设置' }
]

const presetColors = ['#4F46E5', '#0EA5E9', '#10B981', '#F59E0B', '#EF4444', '#8B5CF6', '#EC4899', '#0F172A']

const presets = [
  { value: 'off' as const, label: '无', opacity: 100, blur: 0, borderOpacity: 0 },
  { value: 'light' as const, label: '轻', opacity: 88, blur: 8, borderOpacity: 65 },
  { value: 'medium' as const, label: '中', opacity: 72, blur: 14, borderOpacity: 55 },
  { value: 'strong' as const, label: '强', opacity: 52, blur: 24, borderOpacity: 40 }
]

const currentUrl = computed(() => form.background.url)

/** 预览区背景：直接复用后台配置里的参数 */
const previewBgStyle = computed(() => {
  const bg = form.background
  if (bg.type === 'none' || !bg.url) return { background: 'var(--c-page)' }
  return {
    backgroundImage: bg.type === 'image' ? `url(${bg.url})` : 'none',
    backgroundSize: bg.fit,
    backgroundPosition: bg.position,
    opacity: (bg.opacity ?? 35) / 100,
    filter: bg.blur ? `blur(${bg.blur}px)` : 'none'
  }
})

/**
 * 把表单推给全局 store 做即时预览。
 * @param withMode 是否连"明暗模式"一起应用。
 *   进页面时传 false：只预览品牌色/毛玻璃/背景，不把当前访客的明暗设置强行改成站点默认值，
 *   否则管理员在深色模式下点进这个页面，页面会突然变亮。
 */
function applyPreview(withMode: boolean) {
  const next = JSON.parse(JSON.stringify(form)) as ThemeConfig
  if (!withMode) next.mode = theme.config.mode
  theme.config = next
  theme.apply()
}

// 模板里 @input="preview" 直接绑函数，不能带可选参数（会被当成 Event 传进来），
// 所以拆成两个：preview() 给表单交互用，applyPreview(false) 给进页面时用
function preview() {
  applyPreview(true)
}

function setMode(mode: ThemeConfig['mode']) {
  form.mode = mode
  preview()
}

function pickColor(c: string) {
  form.brandColor = c
  preview()
}

function usePreset(p: 'off' | 'light' | 'medium' | 'strong') {
  const preset = presets.find(x => x.value === p)!
  form.glass.preset = p
  form.glass.opacity = preset.opacity
  form.glass.blur = preset.blur
  form.glass.borderOpacity = preset.borderOpacity
  preview()
}

function setScope(scope: 'global' | 'local') {
  form.glass.scope = scope
  preview()
}

function setBgType(type: 'none' | 'image' | 'video') {
  form.background.type = type
  if (type !== 'none' && !form.background.url && form.background.urls.length) {
    form.background.url = form.background.urls[form.background.urls.length - 1]
  }
  // 视频默认加一点遮罩，保证文字可读
  if (type === 'video' && form.background.mask < 20) form.background.mask = 45
  preview()
}

function setRotate(rotate: 'fixed' | 'daily') {
  form.background.rotate = rotate
  preview()
}

function useWallpaper(url: string) {
  form.background.url = url
  preview()
}

function removeWallpaper(url: string) {
  form.background.urls = form.background.urls.filter(u => u !== url)
  if (form.background.url === url) form.background.url = form.background.urls[0] || ''
  preview()
}

function removeCurrent() {
  form.background.url = ''
  form.background.type = 'none'
  preview()
}

/** 上传前读图片真实像素：低于建议尺寸就提醒，避免"传完才发现全屏糊" */
function probeImage(file: File): Promise<{ w: number; h: number } | null> {
  return new Promise(resolve => {
    const url = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => { resolve({ w: img.naturalWidth, h: img.naturalHeight }); URL.revokeObjectURL(url) }
    img.onerror = () => { resolve(null); URL.revokeObjectURL(url) }
    img.src = url
  })
}

/** 视频同理：只读元数据里的 videoWidth/Height，不把整段视频加载进内存 */
function probeVideo(file: File): Promise<{ w: number; h: number } | null> {
  return new Promise(resolve => {
    const url = URL.createObjectURL(file)
    const v = document.createElement('video')
    v.preload = 'metadata'
    v.onloadedmetadata = () => {
      resolve(v.videoWidth && v.videoHeight ? { w: v.videoWidth, h: v.videoHeight } : null)
      URL.revokeObjectURL(url)
    }
    v.onerror = () => { resolve(null); URL.revokeObjectURL(url) }
    v.src = url
  })
}

/** 低于屏幕需要的最小尺寸就明确告诉管理员：实际多少、建议多少、为什么会糊 */
function warnIfLowRes(dims: { w: number; h: number } | null, what: string) {
  if (!dims) return
  const needW = screenSpec.value.minW
  const needH = screenSpec.value.minH
  if (dims.w < needW || dims.h < needH) {
    ElMessage({
      type: 'warning',
      duration: 6500,
      showClose: true,
      message: `${what}分辨率只有 ${dims.w}×${dims.h}，低于当前屏幕建议的 ${needW}×${needH}：全屏铺满时会被放大发糊，建议换更高清的素材`
    })
  }
}

/**
 * 上传背景素材：走主题专用接口（/theme/background）。
 * 后端把它归档到 upload/theme/ 并同步写一份到 upload/theme-backup/，
 * 之后哪怕主文件被误删，检测（或下次保存）都会从备份自动恢复。
 */
async function onUpload(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''                       // 清空，保证同一文件能重复选
  if (!file) return

  const isVideo = form.background.type === 'video'
  const maxMb = isVideo ? 200 : 20
  if (file.size > maxMb * 1024 * 1024) {
    ElMessage.error(`文件不能超过 ${maxMb}MB`)
    return
  }

  // 上传前先探测像素并提示（不阻止上传：尺寸不够可能是刻意选的效果图）
  const dims = await (isVideo ? probeVideo(file) : probeImage(file))
  warnIfLowRes(dims, isVideo ? '这个视频' : '这张图片')

  uploading.value = true
  try {
    const res = await upload<ThemeAssetVO>('/theme/background', file, { kind: isVideo ? 'video' : 'image' })
    form.background.urls = [...form.background.urls, res.url]
    form.background.url = res.url
    preview()
    const size = dims ? `，${dims.w}×${dims.h}` : ''
    ElMessage.success(`上传成功${size}，已归档并备份。记得点「保存并发布」`)
  } finally {
    uploading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    await theme.saveTheme(JSON.parse(JSON.stringify(form)))
    ElMessage.success('主题已发布，全站立即生效')
    refreshCheck()          // 保存后重新体检一次：此时新素材已进配置
    refreshCheck()          // 保存后重新体检一次：此时新素材已进配置
  } finally {
    saving.value = false
  }
}

async function resetAll() {
  await ElMessageBox.confirm('会恢复为默认亮色 + 中等毛玻璃，并清空背景设置', '恢复默认主题', {
    confirmButtonText: '确认恢复',
    cancelButtonText: '取消',
    type: 'warning'
  })
  Object.assign(form, JSON.parse(JSON.stringify(DEFAULT_THEME)))
  preview()
}

onMounted(async () => {
  // 先拿屏幕信息（规格提示里的"你的屏幕"依赖它）
  screenInfo.value = {
    w: window.screen?.width || window.innerWidth,
    h: window.screen?.height || window.innerHeight,
    dpr: window.devicePixelRatio || 1
  }
  const remote = await get<ThemeConfig>('/theme/config').catch(() => null)
  if (remote) {
    Object.assign(form, {
      ...JSON.parse(JSON.stringify(DEFAULT_THEME)),
      ...remote,
      glass: { ...DEFAULT_THEME.glass, ...(remote.glass || {}) },
      background: { ...DEFAULT_THEME.background, ...(remote.background || {}) },
      footer: { ...DEFAULT_THEME.footer, ...(remote.footer || {}) }
    })
    if (!Array.isArray(form.background.urls)) form.background.urls = []
    if (form.background.mask === undefined) form.background.mask = 45
  }
  // 关键：进入后台主题页时不要把表单里的 mode 推给全局，
  // 否则管理员在深色模式下点开这一页，整个后台会突然变亮
  applyPreview(false)
  // 进页面顺带体检一次：如果背景文件曾被误删，这里会从备份恢复并提示
  refreshCheck()
})
</script>

<style scoped>
.page-head.row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.head-actions { display: flex; gap: 8px; }

.theme-grid { display: grid; grid-template-columns: minmax(0, 1fr) 300px; gap: 20px; align-items: start; }

.sec { padding: 20px 22px; margin-bottom: 16px; }
.sec-head { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; margin-bottom: 16px; }
.sec-head h2 { font-size: var(--fs-md); }
.hint { font-size: var(--fs-xs); color: var(--c-muted); }

/* 明暗模式卡片 */
.mode-list { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.mode-card {
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  padding: 12px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: var(--t-fast);
  color: var(--c-text);
}
.mode-card:hover { border-color: var(--brand-400); }
.mode-card.active { border-color: var(--c-brand); background: var(--brand-50); }
.mode-card b { display: block; font-size: var(--fs-sm); margin-top: 8px; }
.mode-card small { display: block; font-size: var(--fs-xs); color: var(--c-muted); }

/* 小色板：直观表达"全亮 / 全暗" */
.swatch {
  display: flex;
  gap: 2px;
  height: 30px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid var(--c-border);
}
.swatch i { display: block; flex: 1; }
.swatch.light i:nth-child(1) { background: #f4f6fb; }
.swatch.light i:nth-child(2) { background: #ffffff; }
.swatch.light i:nth-child(3) { background: #e2e8f0; }
.swatch.dark i:nth-child(1) { background: #0b1220; }
.swatch.dark i:nth-child(2) { background: #111a29; }
.swatch.dark i:nth-child(3) { background: #23314a; }
.swatch.system i:nth-child(1) { background: #f4f6fb; }
.swatch.system i:nth-child(2) { background: #6b7280; }
.swatch.system i:nth-child(3) { background: #0b1220; }

/* 颜色 */
.colors { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.dot {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 2px solid var(--c-surface);
  box-shadow: 0 0 0 1px var(--c-border);
  cursor: pointer;
  padding: 0;
}
.dot.active { box-shadow: 0 0 0 2px var(--c-brand); }
.dot.custom { position: relative; overflow: hidden; }
.dot.custom input { position: absolute; inset: 0; opacity: 0; cursor: pointer; }
.color-code { font-size: var(--fs-xs); color: var(--c-muted); font-family: monospace; }

/* 分段按钮 */
.seg { display: inline-flex; border: 1px solid var(--c-border); border-radius: var(--r-sm); overflow: hidden; }
.seg.wide { display: grid; grid-template-columns: repeat(3, 1fr); width: 100%; margin-bottom: 14px; }
.seg button {
  border: 0;
  background: transparent;
  padding: 7px 14px;
  font-size: var(--fs-sm);
  color: var(--c-text-sub);
  cursor: pointer;
  transition: var(--t-fast);
}
.seg button.on { background: var(--c-brand); color: var(--brand-contrast); }

.row-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }

.slider-row {
  display: grid;
  grid-template-columns: 92px 1fr 56px;
  gap: 12px;
  align-items: center;
  margin-top: 12px;
  font-size: var(--fs-sm);
}
.slider-row label { color: var(--c-text-sub); }
.slider-row span { text-align: right; color: var(--c-muted); font-variant-numeric: tabular-nums; font-size: var(--fs-xs); }
input[type="range"] { width: 100%; accent-color: var(--c-brand); }

.check { display: inline-flex; align-items: center; gap: 7px; font-size: var(--fs-sm); color: var(--c-text-sub); }
.warn { margin-top: 8px; font-size: var(--fs-xs); color: var(--c-warning); }

/* 规格说明 + 素材体检 */
.spec-box {
  margin: 14px 0 6px;
  padding: 12px 14px;
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  background: var(--c-hover);
  font-size: var(--fs-xs);
  color: var(--c-text-sub);
  line-height: 1.8;
}
.spec-head { display: flex; align-items: baseline; gap: 8px; flex-wrap: wrap; margin-bottom: 4px; }
.spec-head b { color: var(--c-text); font-size: var(--fs-sm); }
.spec-head span { color: var(--c-muted); }
.spec-box ul { margin: 0; padding-left: 18px; }
.spec-box b { color: var(--c-text); font-weight: 600; }

.asset-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--c-border);
}
.asset-sum { flex: 1; min-width: 0; color: var(--c-text-sub); }
.asset-sum.warn { color: var(--c-warning); }
.asset-sum.bad { color: var(--c-danger, #dc2626); }
.asset-path { display: block; margin-top: 2px; font-size: 11px; color: var(--c-muted); }

.slider-note { margin: -4px 0 10px; font-size: var(--fs-xs); color: var(--c-muted); line-height: 1.55; }

/* 背景 */
.bg-current { display: flex; gap: 14px; align-items: center; margin-bottom: 14px; }
.bg-thumb {
  width: 160px;
  height: 96px;
  border-radius: var(--r-md);
  overflow: hidden;
  background: var(--c-hover);
  display: grid;
  place-items: center;
  flex: none;
}
.bg-thumb img, .bg-thumb video { width: 100%; height: 100%; object-fit: cover; }
.bg-empty { font-size: var(--fs-xs); color: var(--c-muted); }
.bg-info { min-width: 0; flex: 1; }
.bg-url { font-size: var(--fs-xs); color: var(--c-muted); word-break: break-all; margin-bottom: 10px; }
.bg-btns { display: flex; gap: 8px; flex-wrap: wrap; }

.wall-title { font-size: var(--fs-xs); color: var(--c-muted); margin-bottom: 8px; }
.wall-list { display: flex; gap: 8px; flex-wrap: wrap; }
.wall-item {
  position: relative;
  width: 78px;
  height: 50px;
  border-radius: var(--r-sm);
  overflow: hidden;
  border: 2px solid transparent;
  cursor: pointer;
}
.wall-item.active { border-color: var(--c-brand); }
.wall-item img, .wall-item video { width: 100%; height: 100%; object-fit: cover; }
.wall-item .del {
  position: absolute;
  top: 0;
  right: 0;
  width: 18px;
  height: 18px;
  display: grid;
  place-items: center;
  background: rgba(0, 0, 0, .55);
  color: #fff;
  font-size: 12px;
  line-height: 1;
}

/* 预览 */
.preview { position: sticky; top: 0; }
.preview-title { font-size: var(--fs-sm); color: var(--c-muted); margin-bottom: 10px; }
.preview-stage {
  position: relative;
  height: 260px;
  border-radius: var(--r-card);
  overflow: hidden;
  border: 1px solid var(--c-border);
  background: var(--c-page);
  display: grid;
  place-items: center;
  padding: 18px;
}
.pv-bg { position: absolute; inset: 0; }
.pv-card {
  position: relative;
  width: 100%;
  padding: 16px;
  border-radius: var(--r-md);
  background: var(--c-glass);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  box-shadow: var(--shadow-2);
}
.pv-brand {
  display: inline-block;
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--c-brand);
  color: var(--brand-contrast);
  margin-bottom: 8px;
}
.pv-card h3 { font-size: var(--fs-md); color: var(--c-text); }
.pv-card p { font-size: var(--fs-xs); color: var(--c-text-sub); margin-top: 4px; }
.pv-tags { display: flex; gap: 6px; margin-top: 10px; }
.pv-tags span {
  font-size: 11px;
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--brand-50);
  color: var(--c-brand);
}
.preview-tips { margin-top: 14px; display: grid; gap: 6px; }
.preview-tips li { font-size: var(--fs-xs); color: var(--c-muted); padding-left: 14px; position: relative; }
.preview-tips li::before { content: '·'; position: absolute; left: 4px; }

@media (max-width: 980px) {
  .theme-grid { grid-template-columns: 1fr; }
  .preview { position: static; }
  .mode-list { grid-template-columns: 1fr; }
  .row-2 { grid-template-columns: 1fr; }
}
</style>
