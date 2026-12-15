package com.starsail.modules.theme.controller;

import com.starsail.common.Result;
import com.starsail.modules.theme.service.ThemeAssetService;
import com.starsail.modules.theme.service.ThemeService;
import com.starsail.modules.theme.vo.ThemeAssetCheckVO;
import com.starsail.modules.theme.vo.ThemeAssetVO;
import com.starsail.modules.theme.vo.ThemeConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** 【Controller】主题接口：所有人可读，只有管理员能改。 */
@Tag(name = "主题设置")
@RestController
@RequestMapping("/api/v1/theme")
@RequiredArgsConstructor
public class ThemeController {

    private final ThemeService themeService;
    private final ThemeAssetService themeAssetService;

    @Operation(summary = "获取当前主题配置（公开）")
    @GetMapping("/config")
    public Result<ThemeConfigVO> get() {
        return Result.ok(themeService.getConfig());
    }

    @Operation(summary = "保存主题配置（后台）")
    @PutMapping("/config")
    public Result<Void> save(@RequestBody ThemeConfigVO vo) {
        themeService.save(vo);
        return Result.ok();
    }

    @Operation(summary = "上传背景素材（后台）：归档到 theme/ 并同步备份")
    @PostMapping("/background")
    public Result<ThemeAssetVO> uploadBackground(@RequestParam("file") MultipartFile file,
                                                 @RequestParam(defaultValue = "image") String kind) {
        return Result.ok(themeAssetService.store(file, kind));
    }

    @Operation(summary = "检测背景素材（后台）：校验文件，缺失时自动从备份恢复")
    @GetMapping("/background/check")
    public Result<ThemeAssetCheckVO> checkBackground() {
        ThemeConfigVO cfg = themeService.getConfig();
        return Result.ok(themeAssetService.verify(ThemeAssetService.urlsOf(cfg.getBackground())));
    }
}
