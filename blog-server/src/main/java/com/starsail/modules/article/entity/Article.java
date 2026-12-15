package com.starsail.modules.article.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("article")
public class Article extends BaseEntity {

    /** 文章状态常量，避免业务代码里出现魔法数字 */
    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_PUBLISHED = 1;
    public static final int STATUS_OFFLINE = 2;

    private String title;
    private String summary;
    private String content;
    private String cover;
    private Long categoryId;
    private Integer status;
    private Integer isTop;
    private Long viewCount;
    private Long likeCount;
    private LocalDateTime publishedAt;
}