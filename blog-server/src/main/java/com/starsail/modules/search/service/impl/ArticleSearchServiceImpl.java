package com.starsail.modules.search.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.starsail.common.PageResult;
import com.starsail.modules.article.dto.ArticleQuery;
import com.starsail.modules.article.entity.Article;
import com.starsail.modules.article.entity.ArticleTag;
import com.starsail.modules.article.mapper.ArticleMapper;
import com.starsail.modules.article.mapper.ArticleTagMapper;
import com.starsail.modules.article.vo.ArticleListVO;
import com.starsail.modules.category.entity.Category;
import com.starsail.modules.category.mapper.CategoryMapper;
import com.starsail.modules.search.doc.ArticleDoc;
import com.starsail.modules.search.service.ArticleSearchService;
import com.starsail.modules.search.vo.SearchStatusVO;
import com.starsail.modules.tag.entity.Tag;
import com.starsail.modules.tag.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 搜索服务实现：Elasticsearch 主路径 + 数据库 LIKE 兜底。
 *
 * 三个设计决定，每个都有代价，写在注释里而不是藏在心里：
 *
 * 1. 为什么用 cjk_bigram 而不是 ik
 *    ik 是第三方插件，要在每个 ES 节点容器里装 zip 再重启，换机器得重来一遍。
 *    cjk_bigram 是 ES 内置 filter：配合 standard 分词器，中文被切成双字词（索引优化 → 索引/引优/优化），
 *    英文单词保持完整（spring 不会被切成 sp/pr/rin）。代价是"单字搜索"查不到（索引里没有单字词），
 *    所以关键词长度 < 2 时直接走数据库 LIKE —— 见 search() 开头的判断。
 *
 * 2. 为什么要熔断（circuitOpenUntil）
 *    ES 挂掉时每个请求都要等 connect timeout（3s）才失败。个人博客 QPS 虽低，
 *    但一次搜索转 3 秒圈是不可接受的。第一次失败后 60 秒内直接走数据库，
 *    把"故障"变成"降级"，代价只是搜索质量暂时变差。
 *
 * 3. 为什么同步索引失败只记日志不抛异常
 *    索引是"派生数据"，数据库才是唯一真相。发文时因为 ES 抖一下就返 500，
 *    等于让搜索子系统反向绑架核心业务。丢了索引可以一键重建（POST /search/rebuild）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleSearchServiceImpl implements ArticleSearchService {

    /** 索引名：带业务前缀，避免同一 ES 上多个项目撞名 */
    private static final String INDEX = "blog_article";

    /** 与 es/article-index.json 里的 date format 严格一致 */
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 单批 bulk 大小：太大请求体超限，太小往返次数多 */
    private static final int BULK_SIZE = 200;

    /** 熔断时长：ES 故障后多久允许重试 */
    private static final long CIRCUIT_OPEN_MS = 60_000L;

    /** volatile：多线程读写，保证可见性（写的是时间戳，不依赖原子性） */
    private volatile long circuitOpenUntil = 0L;

    /** 用 ObjectProvider 而不是直接注入：没配 ES 的环境（比如纯 DB 部署）不该启动失败 */
    private final ObjectProvider<ElasticsearchClient> clientProvider;
    private final ArticleMapper articleMapper;
    private final ArticleTagMapper articleTagMapper;
    private final TagMapper tagMapper;
    private final CategoryMapper categoryMapper;

    // ==================== 索引同步 ====================

    @Override
    public void save(Article article, List<String> tagNames) {
        if (article == null || article.getId() == null) {
            return;
        }
        if (!usable()) {
            return;   // ES 不可用时不同步，等下次重建索引统一补
        }
        try {
            String categoryName = null;
            if (article.getCategoryId() != null) {
                Category c = categoryMapper.selectById(article.getCategoryId());
                categoryName = c == null ? null : c.getName();
            }
            ArticleDoc doc = toDoc(article, tagNames == null ? List.of() : tagNames, categoryName);
            client().index(i -> i.index(INDEX).id(String.valueOf(article.getId())).document(doc));
        } catch (Exception e) {
            log.warn("同步 ES 索引失败, articleId={}, 原因={}", article.getId(), e.getMessage());
        }
    }

    @Override
    public void delete(Long id) {
        if (id == null || !usable()) {
            return;
        }
        try {
            client().delete(d -> d.index(INDEX).id(String.valueOf(id)));
        } catch (Exception e) {
            // 文档本来就不存在（比如草稿从未入索引）会抛 404，属于正常情况
            log.debug("删除 ES 文档未成功, articleId={}, 原因={}", id, e.getMessage());
        }
    }

    // ==================== 检索 ====================

    @Override
    public PageResult<ArticleListVO> search(String keyword, int pageNum, int pageSize) {
        if (keyword == null || keyword.isBlank()) {
            return emptyPage(pageNum, pageSize);
        }
        String kw = keyword.trim();
        int num = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 50);

        // 单字查询：cjk_bigram 索引里只有双字词，单字必然查不到，直接交给 LIKE
        if (kw.codePointCount(0, kw.length()) < 2) {
            return searchByDb(kw, num, size);
        }
        if (usable()) {
            try {
                PageResult<ArticleListVO> r = searchByEs(kw, num, size);
                // ES 零结果时用 LIKE 复核一次：
                // 唯一会"该有却没有"的场景是索引滞后（发文那一刻 ES 正好抖动），
                // 复核一次能把这类假空结果救回来；真的是没有，LIKE 也是 0，代价只是这一次查询多走一遍库。
                if (r.getTotal() == 0) {
                    PageResult<ArticleListVO> db = searchByDb(kw, num, size);
                    if (db.getTotal() > 0) {
                        log.warn("ES 未命中但数据库命中 {} 条，索引可能滞后，建议重建索引", db.getTotal());
                        return db;
                    }
                }
                return r;
            } catch (Exception e) {
                trip(e);
            }
        }
        return searchByDb(kw, num, size);
    }

    private PageResult<ArticleListVO> searchByEs(String kw, int num, int size) throws Exception {
        int from = (num - 1) * size;

        SearchResponse<ArticleDoc> resp = client().search(s -> s
                        .index(INDEX)
                        .from(from)
                        .size(size)
                        // 过滤在前、算分在后：status 用 filter 不参与算分，还能被缓存
                        .query(q -> q.bool(b -> b
                                .filter(f -> f.term(t -> t.field("status").value(Article.STATUS_PUBLISHED)))
                                // 字段加权：标题命中比正文命中更相关；tags 也参与算分
                                // AND 而非 OR：搜"数据库 优化"不该返回一堆只含"数据库"的文章
                                .must(m -> m.multiMatch(mm -> mm
                                        .query(kw)
                                        .fields("title^5", "summary^2", "tags^3", "content")
                                        .operator(Operator.And)
                                        .type(TextQueryType.BestFields)))))
                        .highlight(h -> h
                                .preTags("<em class=\"hl\">")
                                .postTags("</em>")
                                .fields("title", f -> f.numberOfFragments(0))   // 0 = 整段返回，标题不截断
                                .fields("summary", f -> f.numberOfFragments(1).fragmentSize(80))
                                .fields("content", f -> f.numberOfFragments(1).fragmentSize(100)))
                        .sort(o -> o.score(sc -> sc.order(SortOrder.Desc)))
                        .sort(o -> o.field(f -> f.field("publishedAt").order(SortOrder.Desc))),
                ArticleDoc.class);

        long total = resp.hits().total() == null ? 0 : resp.hits().total().value();
        List<ArticleListVO> list = resp.hits().hits().stream().map(this::toVO).toList();

        PageResult<ArticleListVO> r = new PageResult<>();
        r.setList(list);
        r.setTotal(total);
        r.setPageNum(num);
        r.setPageSize(size);
        r.setPages(size == 0 ? 0 : (total + size - 1) / size);
        return r;
    }

    /** 兜底检索：数据库 LIKE。质量差一点，但不会"搜索一挂整站跟着挂" */
    private PageResult<ArticleListVO> searchByDb(String kw, int num, int size) {
        ArticleQuery q = new ArticleQuery();
        q.setKeyword(kw);
        q.setStatus(Article.STATUS_PUBLISHED);
        IPage<ArticleListVO> page = articleMapper.selectPageVO(new Page<>(num, size), q);
        return PageResult.of(page);
    }

    // ==================== 索引维护 ====================

    @Override
    public synchronized long rebuildAll() {
        try {
            recreateIndex();

            List<Article> articles = articleMapper.selectList(Wrappers.<Article>lambdaQuery()
                    .eq(Article::getStatus, Article.STATUS_PUBLISHED));

            // 标签用「两次全表查询 + 内存拼装」，而不是每篇文章查一次（N+1）
            Map<Long, String> tagNameById = tagMapper.selectList(null).stream()
                    .collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));
            Map<Long, List<String>> tagsByArticle = new HashMap<>();
            for (ArticleTag at : articleTagMapper.selectList(null)) {
                String name = tagNameById.get(at.getTagId());
                if (name != null) {
                    tagsByArticle.computeIfAbsent(at.getArticleId(), k -> new ArrayList<>()).add(name);
                }
            }
            Map<Long, String> catNameById = categoryMapper.selectList(null).stream()
                    .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));

            List<ArticleDoc> docs = articles.stream()
                    .map(a -> toDoc(a, tagsByArticle.getOrDefault(a.getId(), List.of()),
                            catNameById.get(a.getCategoryId())))
                    .toList();

            for (int i = 0; i < docs.size(); i += BULK_SIZE) {
                List<ArticleDoc> chunk = docs.subList(i, Math.min(i + BULK_SIZE, docs.size()));
                BulkRequest.Builder bulk = new BulkRequest.Builder();
                for (ArticleDoc d : chunk) {
                    bulk.operations(op -> op.index(idx -> idx
                            .index(INDEX).id(String.valueOf(d.getId())).document(d)));
                }
                BulkResponse resp = client().bulk(bulk.build());
                if (resp.errors()) {
                    log.warn("批量索引部分失败，首批错误：{}", resp.items().get(0).error());
                }
            }

            // 刚写完立刻搜不到是经典"坑"：ES 默认 1 秒才 refresh
            client().indices().refresh(r -> r.index(INDEX));
            log.info("索引重建完成：{} 篇已发布文章 -> {}", docs.size(), INDEX);
            return docs.size();
        } catch (Exception e) {
            trip(e);
            throw new IllegalStateException("重建索引失败：" + e.getMessage(), e);
        }
    }

    /** 删除后按最新 mapping 重建（索引结构改了也能靠它一键修正） */
    private void recreateIndex() throws Exception {
        ElasticsearchClient c = client();
        if (c.indices().exists(e -> e.index(INDEX)).value()) {
            c.indices().delete(d -> d.index(INDEX));
        }
        try (Reader reader = new InputStreamReader(
                new ClassPathResource("es/article-index.json").getInputStream(), StandardCharsets.UTF_8)) {
            c.indices().create(cr -> cr.index(INDEX).withJson(reader));
            log.info("已按 es/article-index.json 创建索引 {}", INDEX);
        }
    }

    @Override
    public SearchStatusVO status() {
        SearchStatusVO vo = new SearchStatusVO();
        vo.setIndexName(INDEX);
        ElasticsearchClient c = clientProvider.getIfAvailable();
        if (c == null) {
            vo.setEngine("db");
            vo.setHealthy(false);
            vo.setMessage("未配置 Elasticsearch，使用数据库 LIKE 检索");
            return vo;
        }
        try {
            boolean exists = c.indices().exists(e -> e.index(INDEX)).value();
            long count = exists ? c.count(ct -> ct.index(INDEX)).count() : 0;
            vo.setEngine(exists && count > 0 ? "es" : "db");
            vo.setHealthy(true);
            vo.setDocCount(count);
            vo.setMessage(exists
                    ? "Elasticsearch 正常，索引内 " + count + " 篇文档"
                    : "Elasticsearch 已连接但索引不存在，执行一次重建索引即可");
        } catch (Exception e) {
            vo.setEngine("db");
            vo.setHealthy(false);
            vo.setMessage("Elasticsearch 不可达，已降级为数据库检索：" + e.getMessage());
        }
        return vo;
    }

    // ==================== 工具 ====================

    private ElasticsearchClient client() {
        ElasticsearchClient c = clientProvider.getIfAvailable();
        if (c == null) {
            throw new IllegalStateException("未配置 Elasticsearch");
        }
        return c;
    }

    /** 是否允许尝试 ES：有客户端 且 不在熔断窗口内 */
    private boolean usable() {
        return clientProvider.getIfAvailable() != null && System.currentTimeMillis() >= circuitOpenUntil;
    }

    private void trip(Exception e) {
        circuitOpenUntil = System.currentTimeMillis() + CIRCUIT_OPEN_MS;
        log.warn("ES 调用失败，{} 秒内降级为数据库检索：{}", CIRCUIT_OPEN_MS / 1000, e.getMessage());
    }

    private ArticleDoc toDoc(Article a, List<String> tagNames, String categoryName) {
        ArticleDoc d = new ArticleDoc();
        d.setId(a.getId());
        d.setTitle(a.getTitle());
        d.setSummary(a.getSummary());
        // 正文进索引前转纯文本：否则高亮片段会带出 "# 标题"、"**加粗**"、"[链接](url)" 这些标记，
        // 用户在搜索结果里看到的是 Markdown 源码而不是文章。代码块内容保留——那是要能搜到的。
        d.setContent(plain(a.getContent()));
        d.setCover(a.getCover());
        d.setCategoryId(a.getCategoryId());
        d.setCategoryName(categoryName);
        d.setTags(tagNames);
        d.setStatus(a.getStatus());
        d.setViewCount(a.getViewCount());
        d.setLikeCount(a.getLikeCount());
        d.setPublishedAt(a.getPublishedAt() == null ? null : TS.format(a.getPublishedAt()));
        return d;
    }

    /** Markdown → 纯文本（只为检索与高亮服务，不是渲染器） */
    private String plain(String md) {
        if (md == null || md.isBlank()) {
            return md;
        }
        return md
                // 首个 H1 往往是文章标题的重复。标题字段已单独参与检索（权重 ^5），
                // 留在正文里只会让搜索片段变成「标题 标题 正文…」的样子
                .replaceFirst("^\\s*#{1,6}\\s+[^\\n]*\\n?", "")
                .replaceAll("```[\\w-]*", " ")            // 围栏语言标记去掉，代码内容保留
                .replaceAll("`([^`]*)`", "$1")
                .replaceAll("!?\\[([^\\]]*)]\\([^)]*\\)", "$1")   // 图片/链接保留可见文字
                .replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", "")        // 其余标题井号
                .replaceAll("(?m)^\\s{0,3}>\\s?", "")             // 引用符号
                .replaceAll("(?m)^\\s{0,3}[-*+]\\s+", " ")        // 列表符号
                .replaceAll("[*_~]{1,3}", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private ArticleListVO toVO(Hit<ArticleDoc> hit) {
        ArticleDoc d = hit.source();
        ArticleListVO vo = new ArticleListVO();
        if (d == null) {
            vo.setId(Long.valueOf(hit.id()));
            return vo;
        }
        vo.setId(d.getId() != null ? d.getId() : Long.valueOf(hit.id()));
        vo.setTitle(d.getTitle());
        vo.setSummary(d.getSummary());
        vo.setCover(d.getCover());
        vo.setCategoryId(d.getCategoryId());
        vo.setCategoryName(d.getCategoryName());
        vo.setTags(d.getTags());
        vo.setStatus(d.getStatus());
        vo.setViewCount(d.getViewCount());
        vo.setLikeCount(d.getLikeCount());
        if (d.getPublishedAt() != null) {
            try {
                vo.setPublishedAt(LocalDateTime.parse(d.getPublishedAt(), TS));
            } catch (Exception ignored) {
                // 时间格式异常不影响列表渲染，宁可空着
            }
        }
        if (hit.highlight() != null) {
            vo.setHighlightTitle(firstFragment(hit.highlight(), "title"));
            String snippet = firstFragment(hit.highlight(), "summary");
            if (snippet == null) {
                snippet = firstFragment(hit.highlight(), "content");
            }
            vo.setHighlightSnippet(snippet);
        }
        return vo;
    }

    private String firstFragment(Map<String, List<String>> highlight, String field) {
        List<String> frags = highlight.get(field);
        return (frags == null || frags.isEmpty()) ? null : frags.get(0);
    }

    private PageResult<ArticleListVO> emptyPage(int num, int size) {
        PageResult<ArticleListVO> r = new PageResult<>();
        r.setList(List.of());
        r.setTotal(0);
        r.setPageNum(num);
        r.setPageSize(size);
        r.setPages(0);
        return r;
    }
}
