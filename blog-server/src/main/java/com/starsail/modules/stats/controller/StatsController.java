package com.starsail.modules.stats.controller;

import com.starsail.common.Result;
import com.starsail.modules.stats.service.StatsService;
import com.starsail.modules.stats.vo.StatsOverviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** 【Controller】统计接口：埋点公开上报，概览数据仅后台可读。 */
@Tag(name = "访问统计")
@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @Operation(summary = "页面浏览埋点（前台路由切换时自动调用）")
    @PostMapping("/pv")
    public Result<Void> pv(@RequestBody(required = false) Map<String, String> body,
                           HttpServletRequest req, HttpServletResponse resp) {
        String path = body == null ? "/" : body.getOrDefault("path", "/");
        statsService.recordPv(path, resolveVisitorId(req, resp));
        return Result.ok();
    }

    @Operation(summary = "统计概览（后台仪表盘）")
    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview() {
        return Result.ok(statsService.overview());
    }

    @Operation(summary = "访问趋势（后台图表）")
    @GetMapping("/trend")
    public Result<?> trend(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(statsService.trend(Math.min(Math.max(days, 1), 90)));
    }

    /** 取或创建匿名访客 ID（存 Cookie，仅用于 UV 去重，不采集身份信息） */
    private String resolveVisitorId(HttpServletRequest req, HttpServletResponse resp) {
        if (req.getCookies() != null) {
            for (Cookie c : req.getCookies()) {
                if ("vid".equals(c.getName())) return c.getValue();
            }
        }
        String vid = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        Cookie cookie = new Cookie("vid", vid);
        cookie.setMaxAge(365 * 24 * 3600);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        resp.addCookie(cookie);
        return vid;
    }
}
