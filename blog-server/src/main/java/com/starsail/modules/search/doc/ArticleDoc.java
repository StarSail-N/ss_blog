package com.starsail.modules.search.doc;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 【ES 文档】文章索引结构 —— 与数据库 article 表是「两套模型」，不是一一照搬。
 *
 * 为什么单独建一个 Doc 而不是直接复用 Article 实体：
 * 1. 索引里要放"数据库里没有但检索需要"的字段，比如 categoryName、tags（DB 里是关联表）；
 * 2. 索引里不能放 content 之外的敏感/无用字段，模型边界清晰；
 * 3. 时间字段用 String 而不是 LocalDateTime —— elasticsearch-java 的 JacksonJsonpMapper
 *    默认没注册 JavaTimeModule，直接塞 LocalDateTime 会序列化失败，用字符串最稳。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArticleDoc {

    private Long id;
    private String title;
    private String summary;
    private String content;
    private String cover;
    private Long categoryId;
    private String categoryName;
    private List<String> tags;
    private Integer status;
    private Long viewCount;
    private Long likeCount;

    /** 格式固定为 yyyy-MM-dd HH:mm:ss，与 mapping 里的 date format 一一对应 */
    private String publishedAt;
}
