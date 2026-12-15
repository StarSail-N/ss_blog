package com.starsail.modules.stats.service;

import com.starsail.modules.stats.vo.StatsOverviewVO;
import java.util.List;
import java.util.Map;

/** 【Service 接口】访问统计。 */
public interface StatsService {
    void recordPv(String path, String visitorId);
    StatsOverviewVO overview();
    List<Map<String, Object>> trend(int days);
}
