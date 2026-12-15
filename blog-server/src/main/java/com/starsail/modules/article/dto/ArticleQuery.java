package com.starsail.modules.article.dto;

import lombok.Data;

/**
 * 列表查询条件。所有字段都可空，空即不参与筛选。
 */
@Data
public class ArticleQuery {
    private long pageNum = 1;
    private long pageSize = 10;
    /** 分类 ID */
    private Long categoryId;
    /** 标签 ID */
    private Long tagId;
    /** 关键词（标题模糊匹配；后台可用） */
    private String keyword;
    /** 状态：前台固定传 1，后台可按需 */
    private Integer status;
    /** 是否只看置顶 */
    private Boolean topOnly;
}