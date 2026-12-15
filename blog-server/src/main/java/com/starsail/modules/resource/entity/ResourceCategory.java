package com.starsail.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 【实体类】资源分类 —— 开发工具/电子书籍/代码模板等。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("resource_category")
public class ResourceCategory extends BaseEntity {
    private String name;
    private Integer sort;
}
