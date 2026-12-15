package com.starsail.modules.stats.vo;

import lombok.Data;
import java.util.List;
import java.util.Map;

/** 【VO】仪表盘统计概览 + 趋势数据。 */
@Data
public class StatsOverviewVO {
    private long todayPv;      // 今日浏览量
    private long todayUv;      // 今日独立访客
    private long totalPv;      // 累计浏览量
    private long totalUv;      // 累计访客
    private long articleCount; // 文章总数
    private long resourceCount;// 资源总数
    private List<Map<String, Object>> trend;  // 访问趋势（按天）
}
