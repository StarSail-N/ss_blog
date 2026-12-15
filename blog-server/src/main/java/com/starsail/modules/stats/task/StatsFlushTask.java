package com.starsail.modules.stats.task;

import com.starsail.modules.article.mapper.ArticleMapper;
import com.starsail.modules.stats.mapper.StatsAccessMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 【定时任务】把 Redis 里的计数刷进数据库。
 *
 * 为什么要有这个类：
 *   阅读量、PV/UV 都是高频写。如果每次浏览都直接 UPDATE 数据库，
 *   一是每次都要行锁（同一篇热门文章会被串行化），二是数据库连接很快被打满。
 *   所以走「Redis 计数 → 定时批量落库」这条标准路子：
 *     Redis 负责扛并发 + 去重，数据库只做持久化，双方各干各擅长的。
 *
 * 幂等性设计（防重复累加）：
 *   1. 文章阅读量：先从 Redis 扣减增量，再写库。即使写库失败，最坏是丢几条计数，
 *      绝不会出现"刷新页面阅读量涨两次"。反过来先写库后扣减就会重复累加。
 *   2. 每日 PV/UV：数据库侧用 GREATEST(pv, 新值)，同步多少次结果都一样。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StatsFlushTask {

    private static final String VIEW_COUNT_KEY = "article:view:incr";
    private static final String PV_KEY = "stats:pv:";
    private static final String UV_KEY = "stats:uv:";
    /** 计数在 Redis 里保留 3 天，够定时任务慢慢刷，也不会无限堆积 */
    private static final Duration KEEP = Duration.ofDays(3);

    private final StringRedisTemplate redis;
    private final ArticleMapper articleMapper;
    private final StatsAccessMapper statsMapper;

    /**
     * 文章阅读量回写：每分钟一次。
     *
     * Redis 结构用的是 Hash（field = 文章 id，value = 待落库增量），
     * 而不是每篇文章一个 String key —— Hash 只有一个 key，scan/管理成本低得多。
     */
    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void flushArticleViews() {
        Map<Object, Object> entries = redis.opsForHash().entries(VIEW_COUNT_KEY);
        if (entries.isEmpty()) return;

        int ok = 0;
        for (Map.Entry<Object, Object> e : entries.entrySet()) {
            String field = String.valueOf(e.getKey());
            long delta = parse(e.getValue());
            if (delta <= 0) continue;
            try {
                // 先原子扣减 Redis：返回扣完之后的剩余值
                Long left = redis.opsForHash().increment(VIEW_COUNT_KEY, field, -delta);
                if (left != null && left <= 0) {
                    redis.opsForHash().delete(VIEW_COUNT_KEY, field);
                }
                articleMapper.addViewCount(Long.valueOf(field), delta);
                ok++;
            } catch (NumberFormatException ex) {
                // 脏数据（比如手工写进去的非法 field）直接丢掉，别让定时任务一直报错
                log.warn("阅读量回写跳过非法字段: {}", field);
                redis.opsForHash().delete(VIEW_COUNT_KEY, field);
            } catch (Exception ex) {
                log.error("阅读量回写失败 articleId={} delta={}", field, delta, ex);
            }
        }
        if (ok > 0) log.info("阅读量回写完成，共 {} 篇", ok);
    }

    /**
     * 每日 PV/UV 同步：每 5 分钟一次。
     *
     * 为什么要扫所有 key 而不是只处理今天：
     *   如果服务在 23:59 挂掉、00:10 才起来，昨天最后一个时间窗口的计数就再也没人处理了。
     *   扫全量 key（数量 = 天数，很小）可以把漏掉的旧日期一并补上。
     */
    @Scheduled(cron = "0 0/5 * * * ?")
    public void flushDailyStats() {
        Set<String> keys = scanKeys("stats:*-*");
        if (keys.isEmpty()) return;

        Set<String> days = new HashSet<>();
        for (String key : keys) {
            // stats:pv:2026-12-15 → 2026-12-15
            days.add(key.substring(key.lastIndexOf(':') + 1));
        }

        for (String day : days) {
            try {
                LocalDate date = LocalDate.parse(day);
                long pv = parse(redis.opsForValue().get(PV_KEY + day));
                long uv = redis.opsForHyperLogLog().size(UV_KEY + day);
                if (pv <= 0 && uv <= 0) continue;
                statsMapper.syncDaily(date, pv, uv);
                // 给 key 续上过期时间：同步过的数据在库里已经有了，Redis 里的只是缓存
                redis.expire(PV_KEY + day, KEEP);
                redis.expire(UV_KEY + day, KEEP);
            } catch (Exception ex) {
                log.warn("PV/UV 同步跳过 {}: {}", day, ex.getMessage());
            }
        }
    }

    /**
     * 用 SCAN 而不是 KEYS：KEYS 会一次性遍历整个库并阻塞 Redis 单线程，
     * 生产环境上是明确的禁用操作。SCAN 是游标式分批扫，不会卡住其他请求。
     */
    private Set<String> scanKeys(String pattern) {
        Set<String> keys = new HashSet<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(200).build();
        try (Cursor<String> cursor = redis.scan(options)) {
            while (cursor.hasNext()) keys.add(cursor.next());
        } catch (Exception ex) {
            log.warn("SCAN 失败: {}", ex.getMessage());
        }
        return keys;
    }

    private long parse(Object v) {
        if (v == null) return 0;
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
