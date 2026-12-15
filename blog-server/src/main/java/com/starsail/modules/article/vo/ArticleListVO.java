package com.starsail.modules.article.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 【VO】文章列表项 / 归档项。
 * 列表查询只取这些字段，不查 content（longtext）—— 最直接的性能优化。
 */
@Data
public class ArticleListVO {
    private Long id;
    private String title;
    private String summary;
    private String cover;
    private Long categoryId;
    private String categoryName;
    private List<String> tags;
    private Integer status;
    private Integer isTop;
    private Long viewCount;
    private Long likeCount;
    private LocalDateTime publishedAt;

    /**
     * ES 命中标题时的整条高亮标题（含 &lt;em&gt; 标签）；未命中或走数据库兜底时为 null。
     * 前端渲染前必须用 DOMPurify 白名单过一遍——索引内容里可能有历史脏数据。
     */
    private String highlightTitle;

    /** ES 命中时取的摘要/正文片段（含 &lt;em&gt; 标签），同样需要净化后再渲染 */
    private String highlightSnippet;
}
