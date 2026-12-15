package com.starsail.modules.theme.support;

import com.starsail.modules.theme.service.ThemeAssetService;
import com.starsail.modules.theme.service.ThemeService;
import com.starsail.modules.theme.vo.ThemeAssetCheckVO;
import com.starsail.modules.theme.vo.ThemeConfigVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动自检：主题配置引用的背景素材是否还在、备份是否完好。
 *
 * 为什么需要启动时做一次：
 * 背景文件丢失最常见的原因（换机器、清空 upload、磁盘迁移、误删）都发生在"重启前后"，
 * 这时候如果没有自检，用户只会在访问首页时看到背景没了，却不知道能不能恢复。
 * 启动自检 + 自动从备份恢复，把"事后排查"变成"开机自愈"。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ThemeAssetInitializer implements ApplicationRunner {

    private final ThemeService themeService;
    private final ThemeAssetService themeAssetService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            ThemeConfigVO cfg = themeService.getConfig();
            List<String> urls = ThemeAssetService.urlsOf(cfg.getBackground());
            if (urls.isEmpty()) {
                return;
            }
            ThemeAssetCheckVO r = themeAssetService.verify(urls);
            if (r.getLost() > 0) {
                log.warn("背景素材自检：{} 个丢失且无备份（{}），需要重新上传", r.getLost(), r.getSummary());
            } else if (r.getRestored() > 0 || r.getBackedUp() > 0) {
                log.warn("背景素材自检：{} 个从备份恢复，{} 个补齐备份（{}）",
                        r.getRestored(), r.getBackedUp(), r.getSummary());
            } else {
                log.info("背景素材自检：{}（{} 项）", r.getSummary(), r.getTotal());
            }
        } catch (Exception e) {
            // 自检失败不影响启动：前台 ThemeEngine 会兜底显示纯色
            log.warn("背景素材自检失败（已跳过）：{}", e.getMessage());
        }
    }
}
