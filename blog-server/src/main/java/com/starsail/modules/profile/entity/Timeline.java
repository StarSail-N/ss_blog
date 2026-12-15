package com.starsail.modules.profile.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 【实体类】成长时间线 —— 关于我页的"2024/2025/2026"经历列表。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("timeline")
public class Timeline extends BaseEntity {
    private String year;
    private String title;
    private String description;
    private Integer sort;
}
