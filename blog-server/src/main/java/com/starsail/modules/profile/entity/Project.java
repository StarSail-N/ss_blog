package com.starsail.modules.profile.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 【实体类】我的项目 —— 关于我页微信下方横线后的项目区（名称 + 可点击地址）。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("project")
public class Project extends BaseEntity {
    private String name;
    private String url;         // 项目地址，前台做成可点击链接
    private String icon;
    private String description;
    private Integer sort;
}
