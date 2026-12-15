package com.starsail.modules.stats.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.modules.article.entity.Article;
import com.starsail.modules.article.mapper.ArticleMapper;
import com.starsail.modules.resource.mapper.ResourceMapper;
import com.starsail.modules.stats.entity.StatsAccess;
import com.starsail.modules.stats.mapper.StatsAccessMapper;
import com.starsail.modules.stats.service.StatsService;
import com.starsail.modules.stats.vo.StatsOverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

/**
 * 【Service 实现类】访问统计。
 * 策略：PV 先写 Redis（快），定时再落库；UV 用 HyperLogLog 去重（省内存）。
 * 这里为了让你能立刻看到效果，查询时把 Redis 实时值和数据库历史值合并。
 */
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final String PV_KEY = "stats:pv:";
    private static final String UV_KEY = "stats:uv:";
    private final StatsAccessMapper statsMapper;
    private final ArticleMapper articleMapper;
    private final ResourceMapper resourceMapper;
    private final StringRedisTemplate redis;

    @Override
    public void recordPv(String path, String visitorId) {
        String day = LocalDate.now().toString();
        redis.opsForValue().increment(PV_KEY + day);          // PV 每次 +1
        redis.expire(PV_KEY + day, java.time.Duration.ofDays(3));   // 别让计数 key 永久堆积
        redis.opsForHyperLogLog().add(UV_KEY + day, visitorId); // UV 自动去重
        redis.expire(UV_KEY + day, java.time.Duration.ofDays(3));
    }

    @Override
    public StatsOverviewVO overview() {
        String day = LocalDate.now().toString();
        long todayPv = parse(redis.opsForValue().get(PV_KEY + day));
        long todayUv = redis.opsForHyperLogLog().size(UV_KEY + day);

        StatsOverviewVO vo = new StatsOverviewVO();
        vo.setTodayPv(todayPv);
        vo.setTodayUv(todayUv);
        // 关键：历史总和只取 stat_date < 今天。定时任务会把“今天的 Redis 累计值”同步成今天的行，
        // 如果 sumPv() 不排除今天，就会变成 DB(含今日) + Redis(今日) 重复计算
        vo.setTotalPv(statsMapper.sumPvBefore(LocalDate.now()) + todayPv);
        vo.setTotalUv(statsMapper.sumUvBefore(LocalDate.now()) + todayUv);
        vo.setArticleCount(articleMapper.selectCount(Wrappers.<Article>lambdaQuery()
                .eq(Article::getDeleted, 0)));
        vo.setResourceCount(resourceMapper.selectCount(null));
        List<Map<String, Object>> trend = trend(7);
        // 趋势图最后一天（今天）：DB 可能还没同步，用 Redis 实时值与 DB 取较大值
        Map<String, Object> todayPoint = trend.get(trend.size() - 1);
        todayPoint.put("pv", Math.max(((Number) todayPoint.get("pv")).longValue(), todayPv));
        todayPoint.put("uv", Math.max(((Number) todayPoint.get("uv")).longValue(), todayUv));
        vo.setTrend(trend);
        return vo;
    }

    @Override
    public List<Map<String, Object>> trend(int days) {
        LocalDate from = LocalDate.now().minusDays(days - 1L);
        List<StatsAccess> rows = statsMapper.selectList(Wrappers.<StatsAccess>lambdaQuery()
                .ge(StatsAccess::getStatDate, from)
                .orderByAsc(StatsAccess::getStatDate));
        Map<LocalDate, StatsAccess> map = new HashMap<>();
        for (StatsAccess r : rows) map.put(r.getStatDate(), r);

        // 补齐没有数据的日期为 0，否则前端折线图会断裂
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate d = from.plusDays(i);
            StatsAccess r = map.get(d);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", d.toString());
            item.put("pv", r == null ? 0 : r.getPv());
            item.put("uv", r == null ? 0 : r.getUv());
            list.add(item);
        }
        return list;
    }

    private long parse(String s) {
        if (s == null) return 0;
        try { return Long.parseLong(s); } catch (NumberFormatException e) { return 0; }
    }
}
