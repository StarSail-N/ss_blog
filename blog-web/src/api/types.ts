/** 【TypeScript 类型】与后端 VO / Result 一一对应，全项目复用 */

/** 后端统一分页返回 */
export interface PageResult<T> {
  list: T[]
  total: number
  pageNum: number
  pageSize: number
  pages: number
}

export interface Category {
  id: number
  name: string
  slug: string
  description?: string
  articleCount: number
  sort?: number
}

export interface TagVO {
  id: number
  name: string
  slug: string
  articleCount: number
}

/** 搜索引擎自述：es = 全文检索，db = 数据库 LIKE 兜底 */
export interface SearchStatusVO {
  engine: 'es' | 'db'
  healthy: boolean
  indexName: string
  docCount: number
  message: string
}

export interface ArticleListVO {
  id: number
  title: string
  summary?: string
  cover?: string
  categoryId?: number
  categoryName?: string
  tags?: string[]
  status?: number
  isTop?: number
  viewCount: number
  likeCount?: number
  publishedAt?: string
  /** ES 命中标题时的整条高亮标题（含 <em>），走数据库兜底时为 undefined */
  highlightTitle?: string
  /** ES 命中时取的摘要/正文片段（含 <em>） */
  highlightSnippet?: string
}

export interface ArticleDetailVO extends ArticleListVO {
  content: string
  prev?: ArticleListVO
  next?: ArticleListVO
}

export interface ResourceCategory {
  id: number
  name: string
  sort?: number
}

export interface ResourceVO {
  id: number
  name: string
  description?: string
  categoryId?: number
  ext: string
  size: number
  url: string
  thumbPath?: string
  downloadCount: number
  createTime?: string
}

export interface HomeCardVO {
  name: string
  avatar?: string
  bio?: string
  email?: string
  qq?: string
  wechat?: string
  github?: string
  skills: string[]
}

export interface Skill { id: number; name: string; percent: number; sort?: number }
export interface TimelineItem { id: number; year: string; title: string; description?: string; sort?: number }
export interface ProjectItem { id: number; name: string; url: string; description?: string; icon?: string; sort?: number }

export interface AboutVO {
  profile: HomeCardVO & { title?: string; id?: number }
  skills: Skill[]
  timeline: TimelineItem[]
  projects: ProjectItem[]
}

export interface FriendLink {
  id?: number
  name: string
  url: string
  avatar?: string
  description?: string
  sort?: number
  visible?: number
}

export interface LoginVO {
  token: string
  nickname: string
  avatar?: string
}

export interface UploadResult {
  url: string
  path: string
  size: number
  name: string
  ext: string
}

/** 主题背景素材上传结果：比通用上传多了备份路径、SHA-256 与有效性 */
export interface ThemeAssetVO extends UploadResult {
  backupPath?: string
  sha256?: string
  valid: boolean
}

export interface ThemeAssetCheckItem {
  url: string
  file?: string
  backup?: string
  exists: boolean
  readable: boolean
  backupExists: boolean
  restored: boolean
  backedUp: boolean
  valid: boolean
  lost: boolean
  size: number
  external?: boolean
  reason?: string | null
}

export interface ThemeAssetCheckVO {
  total: number
  ok: number
  restored: number
  backedUp: number
  lost: number
  summary: string
  items: ThemeAssetCheckItem[]
}


/** 管理员账号（后台「管理员账号」页）：不含密码字段 */
export interface AdminVO {
  id: number
  username: string
  nickname?: string
  lastLoginAt?: string
  createTime?: string
}
