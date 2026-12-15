package com.starsail.modules.profile.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 【实体类】技能 —— 首页右栏的技术标签 + 关于我页的技能进度条，共用这张表。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("skill")
public class Skill extends BaseEntity {
    private String name;      // 技能名，如 Java
    private Integer percent;  // 熟练度 0-100，关于我页画进度条用
    private Integer sort;     // 排序，越小越靠前
}
