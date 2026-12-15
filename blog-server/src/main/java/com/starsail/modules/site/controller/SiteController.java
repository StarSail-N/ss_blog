package com.starsail.modules.site.controller;

import com.starsail.common.Result;
import com.starsail.modules.site.entity.SiteConfig;
import com.starsail.modules.site.service.SiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 【Controller】站点内容接口：公开读 + 后台写。 */
@Tag(name = "站点内容")
@RestController
@RequestMapping("/api/v1/site")
@RequiredArgsConstructor
public class SiteController {

    private final SiteService siteService;

    @Operation(summary = "站点基本信息（供导航/页脚）")
    @GetMapping("/info")
    public Result<Map<String, String>> info() {
        return Result.ok(siteService.getPage("global"));
    }

    @Operation(summary = "某页内容（公开）")
    @GetMapping("/content/{pageCode}")
    public Result<Map<String, String>> content(@PathVariable String pageCode) {
        return Result.ok(siteService.getPage(pageCode));
    }

    @Operation(summary = "保存某页内容（后台）")
    @PutMapping("/content/{pageCode}")
    public Result<Void> save(@PathVariable String pageCode, @RequestBody Map<String, String> blocks) {
        siteService.savePage(pageCode, blocks);
        return Result.ok();
    }

    @Operation(summary = "站点配置（SEO / 备案 / 开关）")
    @GetMapping("/config")
    public Result<SiteConfig> config() {
        return Result.ok(siteService.getConfig());
    }

    @Operation(summary = "保存站点配置（后台）")
    @PutMapping("/config")
    public Result<Void> saveConfig(@RequestBody SiteConfig config) {
        siteService.saveConfig(config);
        return Result.ok();
    }
}
