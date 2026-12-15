package com.starsail.modules.tag.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 标签实体 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("tag")
public class Tag extends BaseEntity {
    private String name;
    private String slug;
}
