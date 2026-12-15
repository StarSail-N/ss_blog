package com.starsail.modules.article.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.starsail.common.BizException;
import com.starsail.common.PageResult;
import com.starsail.common.ResultCode;
import com.starsail.modules.article.dto.ArticleQuery;
import com.starsail.modules.article.dto.ArticleSaveRequest;
import com.starsail.modules.article.entity.Article;
import com.starsail.modules.article.entity.ArticleTag;
import com.starsail.modules.article.mapper.ArticleMapper;
import com.starsail.modules.article.mapper.ArticleTagMapper;
import com.starsail.modules.article.service.ArticleService;
import com.starsail.modules.article.vo.ArticleDetailVO;
import com.starsail.modules.article.vo.ArticleListVO;
import com.starsail.modules.category.entity.Category;
import com.starsail.modules.category.mapper.CategoryMapper;
import com.starsail.modules.search.service.ArticleSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements ArticleService {

    private static final String VIEW_DEDUP_PREFIX = "view:dedup:";
    private static final String VIEW_COUNT_KEY = "article:view:incr";
    /** 点赞去重 key 前缀：同一天同一访客只算一次 */
    private static final String LIKE_DEDUP_PREFIX = "like:dedup:";

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final StringRedisTemplate redisTemplate;
    private final ArticleSearchService searchService;
    private final ArticleTagMapper articleTagMapper;

    @Override
    public PageResult<ArticleListVO> page(ArticleQuery q) {
        // pageSize 兜底，防止前端传超大值
        long size = Math.min(Math.max(q.getPageSize(), 1), 50);
        IPage<ArticleListVO> page = articleMapper.selectPageVO(
                new Page<>(Math.max(q.getPageNum(), 1), size), q);

        List<ArticleListVO> list = page.getRecords();
        if (!list.isEmpty()) {
            // 批量补标签，消除 N+1
            List<Long> ids = list.stream().map(ArticleListVO::getId).toList();
            Map<Long, List<String>> tagMap = articleMapper.selectTagsByArticleIds(ids).stream()
                    .collect(Collectors.groupingBy(
                            ArticleMapper.ArticleTagRow::getArticleId,
                            Collectors.mapping(ArticleMapper.ArticleTagRow::getTagName, Collectors.toList())));
            list.forEach(vo -> vo.setTags(tagMap.getOrDefault(vo.getId(), List.of())));
        }
        return PageResult.of(page);
    }

    @Override
    public ArticleDetailVO detail(Long id, boolean countView) {
        Article a = articleMapper.selectById(id);
        if (a == null) {
            throw new BizException(ResultCode.NOT_FOUND, "文章不存在或已删除");
        }
        ArticleDetailVO vo = new ArticleDetailVO();
        vo.setId(a.getId());
        vo.setTitle(a.getTitle());
        vo.setSummary(a.getSummary());
        vo.setContent(a.getContent());
        vo.setCover(a.getCover());
        vo.setCategoryId(a.getCategoryId());
        vo.setViewCount(a.getViewCount());
        vo.setLikeCount(a.getLikeCount() == null ? 0L : a.getLikeCount());
        vo.setPublishedAt(a.getPublishedAt());

        if (a.getCategoryId() != null) {
            Category c = categoryMapper.selectById(a.getCategoryId());
            vo.setCategoryName(c == null ? null : c.getName());
        }
        vo.setTags(articleMapper.selectTagNames(id));

        // 上下篇导航
        if (a.getPublishedAt() != null) {
            vo.setPrev(articleMapper.selectPrev(id, a.getPublishedAt()));
            vo.setNext(articleMapper.selectNext(id, a.getPublishedAt()));
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ArticleSaveRequest req) {
        Article a = new Article();
        applyRequest(a, req);
        if (req.getStatus() != null && req.getStatus() == Article.STATUS_PUBLISHED) {
            a.setPublishedAt(LocalDateTime.now());     // 首次发布才写时间
        }
        a.setViewCount(0L);
        articleMapper.insert(a);

        saveTags(a.getId(), req.getTagIds());
        syncSearch(a);                                 // 同步到 ES
        return a.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ArticleSaveRequest req) {
        Article old = articleMapper.selectById(id);
        if (old == null) {
            throw new BizException(ResultCode.NOT_FOUND, "文章不存在");
        }
        Article a = new Article();
        a.setId(id);
        applyRequest(a, req);

        // 草稿 → 发布：补发布时间；已发布过则保留原时间
        if (req.getStatus() != null && req.getStatus() == Article.STATUS_PUBLISHED
                && old.getPublishedAt() == null) {
            a.setPublishedAt(LocalDateTime.now());
        }
        articleMapper.updateById(a);

        saveTags(id, req.getTagIds());
        syncSearch(articleMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, int status) {
        Article old = articleMapper.selectById(id);
        if (old == null) {
            throw new BizException(ResultCode.NOT_FOUND, "文章不存在");
        }
        Article a = new Article();
        a.setId(id);
        a.setStatus(status);
        if (status == Article.STATUS_PUBLISHED && old.getPublishedAt() == null) {
            a.setPublishedAt(LocalDateTime.now());
        }
        articleMapper.updateById(a);

        if (status == Article.STATUS_PUBLISHED) {
            syncSearch(articleMapper.selectById(id));
        } else {
            searchService.delete(id);      // 下架/草稿从索引移除
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        articleMapper.deleteById(id);       // 逻辑删除
        searchService.delete(id);
    }

    /**
     * 阅读计数：Redis 去重 + INCR。
     * 真正落库由定时任务完成（第 12 章），这里不碰数据库，避免高并发行锁。
     */
    @Override
    public void incrView(Long id, String visitorId) {
        String dedupKey = VIEW_DEDUP_PREFIX + id + ":" + visitorId;
        Boolean first = redisTemplate.opsForValue().setIfAbsent(dedupKey, "1", Duration.ofMinutes(30));
        if (Boolean.TRUE.equals(first)) {
            redisTemplate.opsForHash().increment(VIEW_COUNT_KEY, String.valueOf(id), 1);
        }
    }

    /**
     * 归档：个人博客文章量级小（几百篇），一次性取回全部已发布文章的
     * 标题与时间，前端按「年 → 月」分组渲染，比按月发多次请求更简单。
     */
    @Override
    public List<ArticleListVO> archives() {
        return articleMapper.selectArchive();
    }

    /**
     * 点赞：先判断"今天是否已点过"，用 Redis SETNX + 当天过期的 key 做去重。
     * 真正 +1 交给数据库的 like_count = like_count + 1，保证并发下不丢更新。
     */
    @Override
    public long like(Long id, String visitorId) {
        Article a = articleMapper.selectById(id);
        if (a == null) {
            throw new BizException(ResultCode.NOT_FOUND, "文章不存在");
        }
        String key = LIKE_DEDUP_PREFIX + id + ":" + visitorId;
        // 过期时间设为当天结束，实现"每人每天一次"
        Duration ttl = Duration.between(LocalDateTime.now(),
                LocalDate.now().plusDays(1).atStartOfDay());
        if (ttl.isZero() || ttl.isNegative()) {
            ttl = Duration.ofSeconds(1);      // 零点边界兜底，避免 Redis 拒绝 0 过期时间
        }
        Boolean first = redisTemplate.opsForValue().setIfAbsent(key, "1", ttl);
        if (Boolean.TRUE.equals(first)) {
            articleMapper.incrLike(id);
        }
        // 重新查一次拿到最新值返回给前端（也可以在内存里 +1，取库更准）
        Article latest = articleMapper.selectById(id);
        return latest == null || latest.getLikeCount() == null ? 0L : latest.getLikeCount();
    }

    // ---------------- 私有方法 ----------------

    private void applyRequest(Article a, ArticleSaveRequest req) {
        a.setTitle(req.getTitle());
        a.setSummary(Optional.ofNullable(req.getSummary())
                .filter(s -> !s.isBlank())
                .orElseGet(() -> buildSummary(req.getContent())));
        a.setContent(req.getContent());
        a.setCover(req.getCover());
        a.setCategoryId(req.getCategoryId());
        a.setStatus(req.getStatus());
        a.setIsTop(req.getIsTop());
    }

    /** 摘要兜底：取正文前 120 字，去掉 Markdown 标记 */
    private String buildSummary(String content) {
        String plain = content.replaceAll("[#>*`\\-\\[\\]()!]", " ").replaceAll("\\s+", " ").trim();
        return plain.length() <= 120 ? plain : plain.substring(0, 120) + "…";
    }

    /**
     * 同步文章到搜索索引。
     * 当前是「数据库 LIKE」降级版，这里空实现即可；
     * 以后切 ES 时只改这里，发文主流程不用动。
     * try-catch 保证搜索失败不影响发文。
     */
    private void syncSearch(Article a) {
        try {
            searchService.save(a, articleMapper.selectTagNames(a.getId()));
        } catch (Exception e) {
            log.error("同步搜索索引失败, articleId={}", a.getId(), e);
        }
    }

    /** 标签全量覆盖：先删后插，简单可靠 */
    private void saveTags(Long articleId, List<Long> tagIds) {
        articleTagMapper.delete(Wrappers.<ArticleTag>lambdaQuery()
                .eq(ArticleTag::getArticleId, articleId));
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        // 去重，防止同一标签传两次导致唯一键冲突
        for (Long tagId : new LinkedHashSet<>(tagIds)) {
            ArticleTag at = new ArticleTag();
            at.setArticleId(articleId);
            at.setTagId(tagId);
            articleTagMapper.insert(at);
        }
    }
}