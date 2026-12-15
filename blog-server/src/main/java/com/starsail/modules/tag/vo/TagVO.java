package com.starsail.modules.tag.vo;

import lombok.Data;

/** 标签展示对象：名称 + 文章数（前台标签云用） */
@Data
public class TagVO {
    private Long id;
    private String name;
    private String slug;
    /** 该标签下的已发布文章数 */
    private Long articleCount;
}
