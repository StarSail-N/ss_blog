package com.starsail.modules.article.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 【VO】文章详情：正文 + 标签 + 上下篇 + 互动数据。 */
@Data
public class ArticleDetailVO {
    private Long id;
    private String title;
    private String summary;
    private String content;          // Markdown 原文，前端渲染
    private String cover;
    private Long categoryId;
    private String categoryName;
    private List<String> tags;
    private Long viewCount;
    private Long likeCount;
    private LocalDateTime publishedAt;
    /** 上下篇，供详情页导航（本项目不做评论区，用导航承接阅读流） */
    private ArticleListVO prev;
    private ArticleListVO next;
}
