package com.starsail.modules.theme.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.theme.entity.ThemeConfig;
import com.starsail.modules.theme.mapper.ThemeConfigMapper;
import com.starsail.modules.theme.service.ThemeAssetService;
import com.starsail.modules.theme.service.ThemeService;
import com.starsail.modules.theme.vo.ThemeAssetCheckVO;
import com.starsail.modules.theme.vo.ThemeConfigVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 【Service 实现类】主题配置。
 * 设计：整张表只有一行配置；JSON 字段用 Jackson 在 String 和 Map 之间转换。
 * 保存后清 Redis 缓存，前台下次请求拿到最新配置。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThemeServiceImpl implements ThemeService {

    private final ThemeConfigMapper mapper;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final ThemeAssetService themeAssetService;

    private static final String CACHE_KEY = "cache:theme";
    private static final java.time.Duration CACHE_TTL = java.time.Duration.ofHours(1);

    @Override
    public ThemeConfigVO getConfig() {
        // 读缓存：前台每次进页面都会请求 /theme/config；缓存只存整份 VO 的 JSON，
        // 写配置时 save() 删 key，所以后台保存后下一次请求立即拿到新值
        try {
            String cached = redis.opsForValue().get(CACHE_KEY);
            if (cached != null) {
                return objectMapper.readValue(cached, ThemeConfigVO.class);
            }
        } catch (Exception e) {
            log.warn("主题缓存读取失败，回落数据库: {}", e.getMessage());
        }
        ThemeConfig row = mapper.selectOne(Wrappers.<ThemeConfig>lambdaQuery().last("LIMIT 1"));
        if (row == null) return defaultConfig();
        ThemeConfigVO vo = new ThemeConfigVO();
        vo.setMode(row.getMode());
        vo.setBrandColor(row.getBrandColor());
        vo.setGlass(readJson(row.getGlassJson()));
        vo.setBackground(readJson(row.getBackgroundJson()));
        // 页脚配置是后加的列：老数据没有时给默认值，前端不用判空
        Map<String, Object> footer = readJson(row.getFooterJson());
        vo.setFooter(footer == null || footer.isEmpty() ? Map.of("divider", 0) : footer);
        try {
            redis.opsForValue().set(CACHE_KEY, objectMapper.writeValueAsString(vo), CACHE_TTL);
        } catch (Exception e) {
            log.warn("主题缓存写入失败: {}", e.getMessage());
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(ThemeConfigVO vo) {
        // 缺省字段兜底：直接 PUT 一个不完整对象时，不能把 JSON 列写成字符串 "null"
        if (vo.getMode() == null || vo.getMode().isBlank()) {
            vo.setMode("light");
        } else if (!java.util.Set.of("light", "dark", "system").contains(vo.getMode())) {
            throw new BizException(ResultCode.PARAM_ERROR, "mode 只能是 light / dark / system");
        }
        if (vo.getBrandColor() == null || vo.getBrandColor().isBlank()) {
            vo.setBrandColor("#4F46E5");
        }
        if (vo.getGlass() == null) {
            vo.setGlass(Map.of("preset", "medium", "scope", "global", "opacity", 72,
                    "blur", 14, "borderOpacity", 55, "mobileFallback", "opaque"));
        }
        if (vo.getBackground() == null) {
            vo.setBackground(Map.of("type", "none"));
        }
        // 保存前校验背景素材：后面页面读配置时每个 URL 都必须能落到真实文件上。
        // 主文件缺失但备份在的会被 verify 顺手恢复；连备份都没有则拒绝保存，避免"存了个死链"。
        if (vo.getBackground() != null) {
            List<String> urls = ThemeAssetService.urlsOf(vo.getBackground());
            if (!urls.isEmpty()) {
                ThemeAssetCheckVO check = themeAssetService.verify(urls);
                if (check.getLost() > 0) {
                    throw new BizException(ResultCode.PARAM_ERROR,
                            "有 " + check.getLost() + " 个背景素材文件丢失且无备份，请重新上传后再保存");
                }
            }
        }
        // 校验品牌色格式，防止非法值写进 CSS 变量
        if (vo.getBrandColor() != null && !vo.getBrandColor().matches("^#[0-9a-fA-F]{6}$")) {
            throw new BizException(ResultCode.PARAM_ERROR, "品牌色必须是 #RRGGBB 格式");
        }
        ThemeConfig row = mapper.selectOne(Wrappers.<ThemeConfig>lambdaQuery().last("LIMIT 1"));
        boolean insert = row == null;
        if (insert) row = new ThemeConfig();
        row.setMode(vo.getMode());
        row.setBrandColor(vo.getBrandColor());
        row.setGlassJson(writeJson(vo.getGlass()));
        row.setBackgroundJson(writeJson(vo.getBackground()));
        // null 会被写成字符串 "null"，所以缺省时补一份默认页脚配置
        row.setFooterJson(writeJson(vo.getFooter() == null ? Map.of("divider", 0) : vo.getFooter()));
        if (insert) mapper.insert(row); else mapper.updateById(row);
        redis.delete(CACHE_KEY);          // 与 getConfig 的读缓存对应：先写库再删，下一读自然重建
    }

    /** 默认配置：数据库没配置时用这套兜底，保证前台不白屏 */
    private ThemeConfigVO defaultConfig() {
        ThemeConfigVO vo = new ThemeConfigVO();
        vo.setMode("light");
        vo.setBrandColor("#4F46E5");
        vo.setGlass(Map.of("preset", "medium", "opacity", 70, "blur", 14, "borderOpacity", 55));
        vo.setBackground(Map.of("type", "none", "rotate", "fixed"));
        vo.setFooter(Map.of("divider", 0));
        return vo;
    }

    private Map<String, Object> readJson(String json) {
        if (json == null) return Map.of();
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            log.warn("主题 JSON 解析失败，使用空配置: {}", json);
            return Map.of();
        }
    }

    private String writeJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); }
        catch (Exception e) { throw new BizException(ResultCode.SERVER_ERROR, "配置序列化失败"); }
    }
}
