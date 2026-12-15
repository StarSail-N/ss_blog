# 个人博客系统 · 架构设计文档

> **版本 V1.0** ｜ 2026-12-15 ｜ 状态：已实现并通过自测

---

## 1. 全局视角

### 1.1 业务定位与角色

| 角色           | 核心诉求                             | 系统能力                                                     |
| -------------- | ------------------------------------ | ------------------------------------------------------------ |
| 访客           | 阅读、搜索、下载资源、看归档         | 前台 10 个页面，公开只读接口                                 |
| 作者（管理员） | 不改代码维护内容与外观               | 后台 13 个页面：文章/分类/标签/资源/友链/个人信息/页面文案/主题/站点配置/账号/统计 |
| 运维（同一人） | 一台小机器跑得动、可备份、出错能自愈 | Docker 中间件 + Nginx + systemd，降级与自检机制              |

**边界**：单作者博客；不做注册/评论/多租户/微服务；不引入消息队列与分布式事务。

### 1.2 系统上下文（C4-L1）

```
                     ┌────────────────────────────────────┐
  浏览器（访客/作者） │  单页应用 blog-web（Vue 3 + Vite）   │
                     └───────────────┬────────────────────┘
                                     │ HTTPS: /api/**  /static/**  /assets/**
                            ┌────────▼─────────┐
                            │ Nginx（生产）/    │ 生产：静态托管 + 反代 + upload 直出
                            │ Vite proxy（开发）│
                            └────────┬─────────┘
                                     │
                     ┌───────────────▼───────────────────────┐
                     │ Spring Boot 3 单体 blog-server :8080   │
                     │ security → modules → storage           │
                     └──┬───────────┬──────────────┬──────────┘
                        │           │              │
                   MySQL 8      Redis 7        ES 8.11
                   唯一真相     计数/去重/缓存   文章检索（可降级 LIKE）
```

### 1.3 运行拓扑

| 环境     | 前端                                                      | 后端                                                | 中间件                                     |
| -------- | --------------------------------------------------------- | --------------------------------------------------- | ------------------------------------------ |
| 本地开发 | `npm run dev` :5173（代理 /api、/static → 8080）          | `java -cp "target/classes;$(cat cp.txt)" ...` :8080 | `docker compose up -d`：mysql / redis / es |
| 本地验收 | `npm run preview` :4173（同样代理）                       | 同上                                                | 同上                                       |
| 生产     | `dist/` 由 Nginx 托管，`try_files $uri $uri/ /index.html` | jar + systemd，`--spring.profiles.active=prod`      | 同机 Docker；3306/6379/9200 不对公网       |

### 1.4 非功能需求与设计响应

| 非功能需求       | 设计手段                                                     | 现状              |
| ---------------- | ------------------------------------------------------------ | ----------------- |
| 发布不中断       | 搜索/素材是派生能力：同步失败只记日志；ES 熔断 60s 后走 LIKE；启动自检修复索引/备份 | ✅                 |
| 首页快           | 主题/文案 Redis 缓存；列表 SQL 不查长正文；前端分包 + 不变资源长缓存 | ✅                 |
| 高并发计数不锁库 | 阅读/点赞/PV/UV 走 Redis 去重与计数，定时任务批量幂等落库    | ✅                 |
| 单机低成本       | 单体 + 2C4G；ES 512MB 堆；2G 机器可不装 ES                   | ✅                 |
| 安全             | JWT + 黑名单、IP 限流、上传白名单/魔数、DOMPurify、路径穿越校验、生产无默认密码 | ✅（见 10.2 遗留） |
| 可维护           | 模块化、统一 Result/异常、DTO/VO 隔离、文档互链              | ✅（短板见 10.2）  |

### 1.5 技术选型与取舍

| 技术                        | 选它                                                         | 不选替代品                                                   |
| --------------------------- | ------------------------------------------------------------ | ------------------------------------------------------------ |
| Spring Boot 3.2 + JDK 17    | 安全/事务/Web 开箱即用                                       | 微服务框架对个人项目过度设计                                 |
| MyBatis-Plus 3.5            | 单表零 SQL；分页/逻辑删除/自动填充内置；复杂 SQL 可 XML/注解 | JPA 复杂查询可控性差；纯 MyBatis 样板多                      |
| MySQL 8                     | 事务、成熟运维                                               | PostgreSQL 亦可（JSON 更强），但部署习惯性稍弱               |
| Redis 7                     | SETNX 去重、INCR、HyperLogLog、缓存、限流、黑名单            | 全放 MySQL 会行锁/性能塌                                     |
| ES 8.11 + 内置 `cjk_bigram` | 中文双字词 + 英文整词、BM25、高亮、零插件                    | ik 要装插件绑版本；ngram 把英文切碎；代价：单字查不到 → LIKE 兜底 |
| Vue 3 + Pinia + Vite + TS   | 组合式 API、构建快、类型约束                                 | 前台不用 UI 库：手写令牌体系形成差异化视觉；后台用 Element Plus 提升表单效率 |
| DOMPurify + markdown-it     | Markdown/高亮必须过滤                                        | 直接 v-html 是 XSS 入口                                      |
| 本地磁盘 Storage            | 单机零依赖、SHA-256 秒传                                     | 接口已抽象，需要时替换 OSS 实现                              |

---

## 2. 逻辑架构

### 2.1 分层与依赖规则

```
请求 → JwtAuthenticationFilter → Controller → Service 接口 → ServiceImpl → Mapper → MySQL/Redis/ES
                                                            └→ StorageService / ArticleSearchService / ThemeAssetService
响应 ← Result{code,message,data} ← GlobalExceptionHandler（BizException / 参数校验 / 兜底）
```

| 层         | 允许                                    | 禁止                             |
| ---------- | --------------------------------------- | -------------------------------- |
| Controller | 入参绑定、@Valid、调 Service、包 Result | 业务分支、直调 Mapper、拼复杂 VO |
| Service    | 业务规则、事务、缓存、索引同步、拼 VO   | 返回 Result；吞异常              |
| Mapper     | SQL（XML / 注解）                       | 业务判断                         |
| Entity     | 表映射（继承 BaseEntity）               | 直接返回前端                     |
| VO/DTO     | VO 无敏感字段；DTO 带校验               | 与 Entity 混用                   |

**依赖规则**：模块内 controller→service→mapper；跨模块由 Service 注入 Service/Mapper；无循环依赖（`mvn compile` + `@SpringBootTest contextLoads` 通过验证）。

### 2.2 后端模块清单

| 模块             | 职责                                                  | 关键类                                                       | 依赖                    |
| ---------------- | ----------------------------------------------------- | ------------------------------------------------------------ | ----------------------- |
| `common`         | 统一响应/分页/错误码/异常/Ping                        | `Result`,`PageResult`,`ResultCode`,`GlobalExceptionHandler`  | —                       |
| `config`         | Security、CORS、静态映射、MP 插件、自动填充、JWT 配置 | `SecurityConfig`,`WebMvcConfig`,`MybatisPlusConfig`          | security                |
| `security`       | JWT 签发解析、过滤器、401/403 处理器                  | `JwtUtil`,`JwtAuthenticationFilter`                          | Redis                   |
| `storage`        | 存储抽象 + 本地实现（SHA-256、扩展名纠偏、路径防护）  | `StorageService`,`LocalStorageServiceImpl`                   | —                       |
| `article`        | CRUD/状态机/归档/上下篇/阅读/点赞/标签关联            | `ArticleController`,`ArticleServiceImpl`,`ArticleMapper.xml` | redis、search、category |
| `category` `tag` | 分类/标签 CRUD、重算文章数、标签合并（INSERT IGNORE） | `CategoryServiceImpl`,`TagServiceImpl`                       | article_tag             |
| `resource`       | 资源上传/秒传/下载计数/分类                           | `ResourceServiceImpl`                                        | storage、redis          |
| `site`           | 文案 KV + Redis 缓存；site_config 单行                | `SiteServiceImpl`                                            | redis                   |
| `theme`          | 主题配置缓存；背景素材归档/备份/自愈                  | `ThemeServiceImpl`,`ThemeAssetServiceImpl`,`ThemeAssetInitializer` | redis、storage          |
| `profile`        | 一主多从（基础/技能/时间线/项目），card/about 聚合    | `ProfileServiceImpl`                                         | —                       |
| `friendlink`     | 友链（故意无 Service，纯转发）                        | `FriendLinkController`                                       | —                       |
| `search`         | 索引映射/写入/检索/高亮/重建/降级                     | `ArticleSearchServiceImpl`,`SearchIndexInitializer`          | ES、redis               |
| `stats`          | PV/UV 记录、概览/趋势、定时落库                       | `StatsServiceImpl`,`StatsFlushTask`                          | redis                   |
| `upload`         | 通用上传白名单（不含 svg）                            | `UploadController`                                           | storage                 |
| `user`           | 登录/登出/当前用户；管理员账号增改                    | `AuthServiceImpl`,`AdminAccountServiceImpl`                  | redis、security         |

> 规模：main Java **114** 个文件；test Java **5** 个文件（19 个单测 + 1 个上下文加载测试）。

### 2.3 横切机制

| 机制     | 实现                                                         | 要点                                                      |
| -------- | ------------------------------------------------------------ | --------------------------------------------------------- |
| 统一响应 | `Result<T>{code,message,data,timestamp}`                     | HTTP 状态码只承载鉴权语义（401/403），业务结果看 `code`   |
| 错误码   | `0 / 40001 参数 / 40101 未认证 / 40301 无权限 / 40401 不存在 / 40901 冲突 / 41301 过大 / 42901 频繁 / 50001 服务异常` | `ResultCode` 枚举                                         |
| 逻辑删除 | `@TableLogic deleted`                                        | MP 所有查询自动追加 `deleted=0`                           |
| 自动填充 | `MetaObjectHandlerImpl`                                      | insert 填 create/updateTime，update 填 updateTime         |
| 分页     | `MybatisPlusInterceptor` + `PageResult{list,total,pageNum,pageSize,pages}` | Service 端把 pageSize 夹在 1..50                          |
| 事务     | `@Transactional(rollbackFor = Exception.class)`              | 只包数据库写；ES/Redis 派生动作放最后（失败不回滚主流程） |
| 参数校验 | `@Valid` + Jakarta Validation；业务规则手写（如用户名正则/密码长度） | 校验失败统一 40001                                        |
| 时间     | `LocalDateTime`；Jackson ISO 字符串；ES 索引用 `yyyy-MM-dd HH:mm:ss` 字符串 | 前端 `formatDate/formatDateTime`                          |

---

## 3. 数据架构

### 3.1 ER 概览（17 表）

```
article 1─N article_tag N─1 tag        category 1─N article
category 1─N resource       resource_category 1─N resource
profile(1行) 1─N skill / timeline / project
site_config(1行)        site_content(page_code + block_key KV)        friend_link
theme_config(1行: mode/brand_color/glass_json/background_json/footer_json)
stats_access(stat_date 唯一)          user(username 唯一, BCrypt)
```

### 3.2 表设计规范

- 字符集 `utf8mb4 / utf8mb4_0900_ai_ci`；公共列 `id/create_time/update_time/deleted`。
- **单行表**：`site_config`、`theme_config` 取 `LIMIT 1`，无记录返回默认配置。
- **KV 表**：`site_content(page_code, block_key, deleted)` 唯一；加文案不改表。站点图标即 `global.site_icon`。
- **JSON 列**：主题三块配置（glass/background/footer）用 JSON，加参不改表；服务端读时补默认值，保存时 null 不落 `"null"` 字符串。
- **索引**：`article(status, published_at, is_top)`、`article_tag` 唯一键 `(article_id, tag_id)`、`user.uk_username`、`stats_access.stat_date` 唯一。
- **逻辑删除唯一键**：带 `deleted` 列参与唯一约束（只容忍一次删除，见 10.2 遗留 #3）。
- **迁移**：`db/schema.sql`（全量）+ `seed.sql`（重置式种子）+ `migration/V2__*.sql / V3__*.sql`（幂等增量）。

### 3.3 数据流与读写分离策略

| 数据            | 写入路径                                                   | 读取路径                               | 一致性                                       |
| --------------- | ---------------------------------------------------------- | -------------------------------------- | -------------------------------------------- |
| 文章正文/元信息 | Controller → Service → Mapper                              | 列表不查 content；详情查单行           | 强一致（库）                                 |
| 搜索索引        | 发文/改文/上下架/删除 → `ArticleSearchService.save/delete` | `/search` → ES，异常/单字→MySQL LIKE   | 最终一致（启动自检 + 后台重建 + 零结果复核） |
| 阅读/点赞       | Redis 去重/计数 + SQL 原子自增                             | 详情读 DB                              | 计数落库最终一致（每 60s 增量）              |
| PV/UV           | Redis INCR / HyperLogLog                                   | overview = 历史库(不含今日)+Redis 今日 | 定时每 5min `GREATEST` 幂等同步              |
| 站点文案/主题   | 写库 + 删缓存                                              | 读 Redis 缓存，miss 回源并回填         | 写后失效（cache-aside）                      |

---

## 4. 接口与安全架构

### 4.1 REST 约定

- 前缀 `/api/v1`；资源名词复数：`/articles`、`/categories`、`/admins`；管理视图 `/articles/manage`、`/friend-links/manage`。
- 分页参数 `pageNum/pageSize`；返回 `PageResult`。错误响应仍 HTTP 200，业务码在 body（认证失败例外 401）。
- 幂等：点赞/去重 SETNX、PV `GREATEST`、标签合并 `INSERT IGNORE`、上传 SHA-256 秒传。
- 主要接口数：认证 4、账号 3、文章 10、分类/标签各 4、资源 6、站点 6、主题 4、个人 8、友链 4、上传 2、搜索 3、统计 3。

### 4.2 鉴权矩阵（SecurityConfig 顺序敏感）

```
1) OPTIONS /**                          permitAll
2) POST /auth/login、接口文档            permitAll
3) 后台 GET（必须在白名单前！）           hasRole(ADMIN)
   /articles/manage、/profile/admin/**、/friend-links/manage、/theme/background/check
4) PUBLIC_GET 白名单（文章/分类/标签/资源/资源分类/友链/个人/站点/主题配置/搜索/status/ping）
5) 公开 POST：/stats/pv、/articles/*/view、/articles/*/like
6) 其余 /api/v1/**                       hasRole(ADMIN)
```

- **JWT**：`sub=username`、`uid`、`jti`、7 天过期；过滤器解析失败不抛异常，交 EntryPoint → 401/40101；`/logout` 把 `jti` 写黑名单（TTL=剩余有效期）。
- **登录限流**：Redis `login:fail:{ip}`，5 次锁 10 分钟；用户不存在与密码错误返回同一文案。
- **管理员密码**：BCrypt 入库；`AdminVO` 永不返回 password；用户名唯一（DB `uk_username` + 服务查重→40901）。
- **上传**：扩展名白名单（不含 svg：同源 SVG 可执行脚本）+ 大小限制（图 20MB / 视频 200MB）+ Storage 层扩展名校验与 `startsWith(base)` 路径防护；存储文件名 `uuid.ext`，扩展名按文件头纠偏。
- **XSS**：Markdown 渲染 DOMPurify；搜索高亮只放行 `<em>`，无高亮走插值；后台表单输入输出走 Vue 转义。
- **CORS**：开发放行 `http://localhost:[*]`；生产同源由 Nginx 反代，无需跨域（建议通过配置项收敛，见 10.2）。

### 4.3 缓存 Key 清单

| Key                             | 类型          | TTL                    | 写入方                            | 失效方          |
| ------------------------------- | ------------- | ---------------------- | --------------------------------- | --------------- |
| `cache:site:content:{pageCode}` | Hash          | 12h                    | `SiteServiceImpl.getPage`         | `savePage` 删除 |
| `cache:theme`                   | String(JSON)  | 1h                     | `ThemeServiceImpl.getConfig`      | `save` 删除     |
| `stats:pv:{yyyy-MM-dd}`         | String INCR   | 3d（每次写续期）       | `StatsServiceImpl.recordPv`       | 过期            |
| `stats:uv:{yyyy-MM-dd}`         | HyperLogLog   | 3d                     | 同上                              | 过期            |
| `article:view:incr`             | Hash(id→增量) | 无（任务清理空 field） | 阅读去重首次                      | 定时扣减后删除  |
| `view:dedup:{id}:{vid}`         | String        | 30min                  | 阅读                              | 过期            |
| `like:dedup:{id}:{vid}`         | String        | 至次日零点             | 点赞                              | 过期            |
| `res:dl:dedup:{id}:{vid}`       | String        | 30min                  | 资源下载                          | 过期            |
| `resource:dl:incr`              | Hash(id→增量) | —                      | 资源下载（待接定时任务，见 10.2） | —               |
| `login:fail:{ip}`               | String        | 10min（首次失败起）    | 登录失败                          | 登录成功删除    |
| `jwt:blacklist:{jti}`           | String        | Token 剩余             | 登出                              | 过期            |

---

## 5. 搜索与主题设计

### 5.1 全文检索

- **映射**：`resources/es/article-index.json`，`standard + cjk_bigram + lowercase`；`shards=1, replicas=0`（单节点避免 yellow）；字段 title/summary/content(纯文本)/tags(keyword)/status/publishedAt。
- **写入**：`ArticleServiceImpl.syncSearch` → `toDoc` 把 Markdown 转纯文本并去掉首个 H1（否则片段是"标题 标题 正文"且带 `##`）→ 按业务 id upsert。异常只记日志。
- **查询**：`bool{filter: status=1, must: multiMatch(title^5,summary^2,tags^3,content, operator=AND)}` + highlight（标题整段、摘要正文各取 1 片段）+ 排序 `_score desc, publishedAt desc`。
- **韧性**：单字(码点<2)直走 MySQL LIKE；异常熔断 60s；ES 0 结果时 LIKE 复核（救索引滞后）。`GET /search/status` 暴露 engine/healthy/docCount，前端显示状态标签。
- **重建**：删索引 → 建映射 → 两次全表查询拼装 tags/category（避免 N+1）→ 200/批 bulk → `refresh()`。

### 5.2 主题系统与背景素材

- **令牌**：`styles/variables.css` 亮/暗两套完整令牌；`stores/theme.ts` load→normalize→apply（写 `data-theme`、品牌色 7 级、玻璃变量、`--footer-divider`、meta theme-color）；访客偏好 `blog_theme_pref` 优先于站点默认 `mode`。
- **品牌色阶**：`utils/color.ts::brandScale` 纯函数由单主色推导 7 级（亮往白、暗往深底），改一个色值全站联动。
- **背景层**：`ThemeEngine.vue` 固定 `z-index:-2`；图片/视频 `object-fit: cover`，opacity/blur/fit/position/mask 可配；媒体 `@error` 隐藏退回纯色。
- **素材闭环**：上传走 `POST /theme/background`（kind=image|video）→ 魔数嗅探类型并纠偏扩展名 → `upload/theme/{image|video}/yyyy/MM/` → 同步复制到 `upload/theme-backup/同相对路径`；`GET /theme/background/check` 逐项 probe（存在/普通文件/可读/非空/魔数）→ 主缺备在自动恢复、主在备缺补备份；`ThemeAssetInitializer` 启动自检；`ThemeServiceImpl.save` 保存前校验（丢失且无备份拒绝保存）。
- **毛玻璃**：`.glass/.capsule/.card/.nav/.app-footer` 统一 `background: var(--c-glass)` + `backdrop-filter: blur(var(--glass-blur))`（只写标准属性，构建自动补前缀）；移动端降级不透明。
- **页脚**：仅版权声明；`footer.divider` 0-100 控制顶部分隔线（`color-mix(..., transparent)`，0% 无横线）。

---

## 6. 前端架构

### 6.1 分层

```
views (页面：front 10 / admin 13 / Login)
   │ 只做：取数、状态、渲染、表单
layouts (FrontLayout / AdminLayout)：导航/页脚/侧栏骨架
stores (theme / site)：跨页面状态与 DOM 副作用（CSS 变量、favicon）
theme/ThemeEngine.vue：全局背景层
router：路由表 + requiresAuth 守卫 + scrollBehavior
utils：request（拦截器/拆包/401）、markdown、color、format
api/types.ts：所有 VO/DTO 类型
styles：variables.css（令牌）+ base.css（组件类）
```

### 6.2 前后端契约

- `request.ts`：baseURL `/api/v1`；请求自动带 `Authorization: Bearer`；响应 `code!==0` 统一 ElMessage + reject；HTTP 401 清 token/username 并跳登录带 redirect；`upload()` 用 FormData（不手写 Content-Type）。
- 静态资源 `/static/...`：开发由 Vite 代理、生产由 Nginx alias 到 upload 目录。
- 路由守卫：`meta.requiresAuth` 且无 token → `/login?redirect=...`；登录成功存 `token` 与 `username`。
- 降级：`site.load()/theme.load()` 失败用代码内默认值；页面请求 `.catch(() => 默认值)`；图标加载失败降级首字色块。

---

## 7. 关键流程

### 7.1 登录与鉴权

```
POST /auth/login → 查限流计数 → 查 user(Bcrypt.matches) → 失败+1 / 成功清计数+写 lastLoginAt
→ JwtUtil.generate(uid, username) → 前端存 token+username → 后续请求过滤 → parse + 黑名单检查 → SecurityContext(ROLE_ADMIN)
```

### 7.2 发文 → 检索 → 前台

```
POST /articles(@Valid) → Service 事务: upsert article + 覆盖 article_tag → syncSearch(ES 异常只记日志)
→ 前台列表 GET /articles(status=1, 不查 content) → 详情 GET /{id} → 上下篇/标签
→ 搜索 GET /search → ES multiMatch+高亮 → 失败熔断→LIKE；单字→LIKE
```

### 7.3 阅读 / 点赞 / 定时落库

```
阅读: Cookie vid(不存在则 Set-Cookie 写回) → SETNX view:dedup 30min → HINCRBY article:view:incr
点赞: SETNX like:dedup (次日零点过期) → SQL like_count=like_count+1
StatsFlushTask: 60s 扫描 Hash 先扣减再 addViewCount；5min 扫 stats:*-* → 按日 syncDaily(GREATEST)
overview: 历史库 stat_date<今日 + Redis 今日（避免重复累加）；trend 最后一点取 max
```

### 7.4 主题保存与素材自愈

```
上传背景 → POST /theme/background → 魔数校验 → theme/ + theme-backup/ 双写 → 返回 VO
保存主题 → PUT /theme/config → 校验 footer/mode/品牌色 → verify 素材(丢则恢复/缺备份则补) → 写库 → DEL cache:theme
前台 → GET /theme/config(命中缓存) → normalize → apply → CSS 变量切换
启动 → ThemeAssetInitializer 自检 → 日志；SearchIndexInitializer 空索引自动灌
```

---

## 8. 质量与测试架构

| 层级               | 工具                                              | 覆盖内容                                                     | 结果                   |
| ------------------ | ------------------------------------------------- | ------------------------------------------------------------ | ---------------------- |
| 编译/类型          | `mvn compile`、`npm run build`（vue-tsc + vite）  | 全量 Java/TS/Vue 类型与模板                                  | 通过                   |
| 后端单元测试       | JUnit 5 + Mockito（`mvn test`）                   | 账号规则 8、素材自愈 4、JWT 3、存储 4、上下文 1              | **20/20**              |
| 接口契约与前端冒烟 | `npm run test:smoke`（puppeteer-core）            | 6 个公开接口 + 6 个 401 + 登录/无密码字段 + 23 路由×2 视口巡检 + 页脚/归档结构 | **20/20**（46 页面项） |
| 人工/回归清单      | 权限矩阵、接口反例（重名、弱口令、非法地址、SVG） | 关键负向用例                                                 | 通过                   |

**测试原则**：纯逻辑与自愈逻辑用无容器单测；跨进程契约用 HTTP；渲染与布局问题用无头浏览器；不对接真实外网。

---

## 9. 部署与运维设计

- **产物**：后端 `mvn -DskipTests clean package` → jar（生产用环境变量 `DB_PASSWORD/JWT_SECRET`，`application-prod.yml` 无默认口令）；前端 `npm run build` → `dist/`。
- **目录**：`/opt/blog/{server,web,upload,db,: .env,docker-compose.yml}`；`upload/` 含 `theme/` 与 `theme-backup/`，需纳入备份。
- **Nginx**：SPA 回退、`/api` 反代、`/static` alias、`client_max_body_size 210m`、`/assets` 长缓存、HTTPS（certbot）。
- **运行时**：systemd `Restart=always`、`EnvironmentFile`、`-Xmx512m`；ES `ES_JAVA_OPTS=-Xms512m -Xmx512m`、`vm.max_map_count=262144`。
- **运维动作**：`GET /search/status`、`GET /theme/background/check`、后台「重建搜索索引」；备份 `upload/` + MySQL；日志走 `journalctl`。
- **发布流程**：本地测试 → 部署 → 重启 → 冒烟脚本回归（把 SMOKE_API/SMOKE_WEB 指向线上即可）。

---

## 10. 可扩展性分析

### 10.1 已经预留的扩展缝

| 扩展点                      | 当前实现                                            | 换实现需要改什么                                             | 提醒                                                         |
| --------------------------- | --------------------------------------------------- | ------------------------------------------------------------ | ------------------------------------------------------------ |
| 存储 `StorageService`       | LocalStorageServiceImpl                             | 新增 OSS 实现 + 配置切换，业务零改（Controller/Service 只依赖接口） | 需保留 `store(file, category, extOverride)` 语义；删除需幂等 |
| 搜索 `ArticleSearchService` | ES + LIKE 兜底                                      | 换其它引擎实现接口即可（save/delete/search/rebuildAll/status） | 不要绕过接口直接注入 ES client                               |
| 文案 KV `site_content`      | key-value + Redis cache-aside                       | 加文案只加种子/后台一行；FIELDS 前端加映射                   | 直接改 SQL 后要 `DEL cache:site:content:{page}`              |
| 主题 JSON 列                | glass/background/footer                             | 加字段改 VO/DEFAULT_THEME 与 normalize，后端缺省回填         | 务必同步改 `ThemeServiceImpl.save` 的 null 兜底，避免写 `"null"` |
| 模块化包                    | 13 个 package，每个模块内 controller/service/mapper | 新业务复制模块骨架 → 在 SecurityConfig 按角色归类            | 新后台 GET 必须在 PUBLIC_GET 之前声明                        |
| 前端令牌                    | variables.css 双套令牌 + brandScale                 | 换品牌/主题只改令牌与色阶算法                                | 组件禁止硬编码颜色，必须走 `var(--c-*)`                      |

### 10.2 逐层短板与风险

**后端**

| #    | 位置                      | 现状                                                         | 影响                                 | 建议（优先级）                                               |
| ---- | ------------------------- | ------------------------------------------------------------ | ------------------------------------ | ------------------------------------------------------------ |
| 1    | Service 层                | 12 个 ServiceImpl 各自写分页夹取、异常、事务模板，无基类     | 新增模块样板多、口径易不一致         | P2：抽 `BaseService`/`PageSupport` 小工具，不引入重型框架    |
| 2    | `AdminAccountServiceImpl` | 改密码/改用户名后旧 JWT 仍有效至 7 天；无删除/停用接口       | 账号被盗后改密不能立即踢下线         | P1：user 表加 `token_version`，签发/校验比对；P2：增加停用与删除（保护最后一个管理员） |
| 3    | 唯一键设计                | 逻辑删除参与 `uk_username`/标签唯一键，同名只能删一次；`tag` 逻辑删除后同名重建会冲突 | 运营反复改名/删建受限                | P1：迁移为「删除时间戳」或仅未删唯一索引方案；P0：生产 `user` 表已建 `uk_username` 唯一索引 |
| 4    | ES 同步                   | 发文事务内同步 ES（失败只记日志），索引与库最终一致          | 极端时刻索引滞后，搜索可能暂时缺文档 | P1：引入事务提交后事件 + 本地重试表/定时扫增量；当前已有零结果 LIKE 复核与一键重建，可接受 |
| 5    | 上传安全                  | 已移除 svg、校验魔数与白名单；但 Nginx 若把 `/static` 配成同源执行环境仍需限制 | 文件型内容风险                       | P1：Nginx 对 `/static` 加 `X-Content-Type-Options: nosniff` 与 CSP sandbox；图片上传可按需加 `thumbnailator` 压缩（依赖已引入但未启用） |
| 6    | 删除文件                  | 资源删除只删记录，`upload/` 文件不清理；主题更换后旧壁纸残留在 backup | 磁盘只增不减                         | P2：孤儿文件清理定时任务 + 备份保留 N 天                     |
| 7    | 统计                      | `resource:dl:incr` 只有 Redis Hash 计数，没有定时落库任务（下载数展示可能只读库字段） | 资源下载数不实时/不持久              | P1：参考 `StatsFlushTask` 增加 `resource:dl` 回写；或下载时直接 SQL 原子 +1 |
| 8    | CORS                      | `allowedOriginPatterns("http://localhost:[*]")` 写死开发环境 | 生产非同源部署时需改代码             | P1：改为配置项 `blog.cors.allowed-origins`（默认 localhost） |
| 9    | 测试                      | 覆盖核心规则与自愈；文章/统计/搜索复杂 SQL 未写单测（依赖上下文测试） | 重构文章模块回归成本高               | P1：用 Testcontainers 或 H2+MyBatis 测试分页/归档 SQL；搜索用内存桩 |
| 10   | 可观测                    | 无 traceId/请求日志切面；定时任务只有 info；无指标           | 线上定位慢                           | P2：MDC traceId 过滤器 + 慢 SQL 日志；埋点 Prometheus/Actuator |

**前端**

| #    | 位置          | 现状                                                         | 影响                       | 建议                                                         |
| ---- | ------------- | ------------------------------------------------------------ | -------------------------- | ------------------------------------------------------------ |
| 1    | 打包体积      | `echarts` 独立 chunk 1.1MB（仅后台统计页用），靠懒加载不阻塞前台 | 后台首访下载大             | P2：ECharts 按需注册组件（折线/柱状）或用轻量图表；已 manualChunks 可继续优化 |
| 2    | 类型/校验     | 接口类型仅 TS 编译期，无运行时 schema 校验                   | 后端字段变动可能运行期空白 | P2：关键读接口加 zod/valibot 校验，或生成 OpenAPI 类型       |
| 3    | 状态          | 无全局 loading/错误边界组件，各页手写 skeleton/empty         | 新页面样板多               | P2：抽 `useAsync` 组合式函数 + 统一空态/骨架组件             |
| 4    | 长列表        | 归档/文章列表一次性渲染                                      | 文章过千后 DOM 多          | P2：分页或虚拟滚动（`vue-virtual-scroller`）                 |
| 5    | Token 存储    | localStorage（XSS 可读）                                     | 若出现 XSS 可窃取          | P1：配合 CSP 与短期 token / 刷新机制；当前单管理员+DOMPurify 已将风险压低 |
| 6    | 主题 SSR/首屏 | 首屏防闪白依赖 `loadFromCache` 前置；FOUC 靠内联脚本思想     | 弱网仍有极小闪烁           | P2：把主题缓存内联进 `index.html` 预执行                     |
