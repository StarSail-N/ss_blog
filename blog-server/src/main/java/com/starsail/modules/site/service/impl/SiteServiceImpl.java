package com.starsail.modules.site.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.modules.site.entity.SiteContent;
import com.starsail.modules.site.mapper.SiteContentMapper;
import com.starsail.modules.site.service.SiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 【Service 实现类】站点内容。
 * 关键点：读的时候走 Redis 缓存（前台每次访问都要读），
 * 写的时候删缓存，保证后台改完前台立即看到新内容。
 */
@Service
@RequiredArgsConstructor
public class SiteServiceImpl implements SiteService {

    private static final String CACHE_PREFIX = "cache:site:content:";
    private final SiteContentMapper contentMapper;
    private final com.starsail.modules.site.mapper.SiteConfigMapper configMapper;
    private final StringRedisTemplate redis;

    @Override
    public Map<String, String> getPage(String pageCode) {
        String key = CACHE_PREFIX + pageCode;
        // 先查 Redis 缓存
        Map<Object, Object> cached = redis.opsForHash().entries(key);
        if (!cached.isEmpty()) {
            return cached.entrySet().stream().collect(Collectors.toMap(
                    e -> String.valueOf(e.getKey()), e -> String.valueOf(e.getValue())));
        }
        // 缓存没有 → 查数据库
        List<SiteContent> rows = contentMapper.selectList(Wrappers.<SiteContent>lambdaQuery()
                .eq(SiteContent::getPageCode, pageCode));
        Map<String, String> map = rows.stream().collect(Collectors.toMap(
                SiteContent::getBlockKey,
                c -> c.getBlockValue() == null ? "" : c.getBlockValue(),
                (a, b) -> b));
        if (!map.isEmpty()) {
            redis.opsForHash().putAll(key, map);
            redis.expire(key, Duration.ofHours(12));
        }
        return map;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void savePage(String pageCode, Map<String, String> blocks) {
        // 每个字段单独 upsert：只更新传进来的 key，不动其他字段
        for (Map.Entry<String, String> e : blocks.entrySet()) {
            SiteContent exist = contentMapper.selectOne(Wrappers.<SiteContent>lambdaQuery()
                    .eq(SiteContent::getPageCode, pageCode)
                    .eq(SiteContent::getBlockKey, e.getKey()));
            if (exist == null) {
                SiteContent row = new SiteContent();
                row.setPageCode(pageCode);
                row.setBlockKey(e.getKey());
                row.setBlockValue(e.getValue());
                contentMapper.insert(row);
            } else {
                SiteContent upd = new SiteContent();
                upd.setId(exist.getId());
                upd.setBlockValue(e.getValue());
                contentMapper.updateById(upd);
            }
        }
        // 删缓存 → 下次读会重新查库，用户立即看到改动
        redis.delete(CACHE_PREFIX + pageCode);
    }

    @Override
    public com.starsail.modules.site.entity.SiteConfig getConfig() {
        com.starsail.modules.site.entity.SiteConfig row =
                configMapper.selectOne(Wrappers.<com.starsail.modules.site.entity.SiteConfig>lambdaQuery().last("LIMIT 1"));
        if (row != null) return row;

        // 没有记录时给一份默认配置，前台不会因为 null 报错
        com.starsail.modules.site.entity.SiteConfig def = new com.starsail.modules.site.entity.SiteConfig();
        def.setSiteName("墨记 · Blog");
        def.setSiteSlogan("记录技术、分享资源、沉淀思考");
        def.setSiteUrl("");
        def.setContactEmail("");
        def.setIcp("");
        def.setSeoKeywords("个人博客,Java,Spring Boot,Vue3");
        def.setSeoDescription("一个记录技术、分享资源、沉淀思考的个人空间。");
        def.setFeatureFlags("{\"statsEnabled\":true,\"maintenance\":false}");
        return def;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveConfig(com.starsail.modules.site.entity.SiteConfig config) {
        com.starsail.modules.site.entity.SiteConfig exist =
                configMapper.selectOne(Wrappers.<com.starsail.modules.site.entity.SiteConfig>lambdaQuery().last("LIMIT 1"));
        if (exist == null) {
            configMapper.insert(config);
            return;
        }
        config.setId(exist.getId());
        configMapper.updateById(config);
    }
}
