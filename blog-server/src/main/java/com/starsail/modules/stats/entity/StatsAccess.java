package com.starsail.modules.stats.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

/** 【实体类】每日访问统计 —— 按天记录 PV（浏览量）和 UV（独立访客数）。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stats_access")
public class StatsAccess extends BaseEntity {
    private LocalDate statDate;
    private Long pv;
    private Long uv;
}
