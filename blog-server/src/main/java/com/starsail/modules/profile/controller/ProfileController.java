package com.starsail.modules.profile.controller;

import com.starsail.common.Result;
import com.starsail.modules.profile.service.ProfileService;
import com.starsail.modules.profile.vo.AboutVO;
import com.starsail.modules.profile.vo.HomeCardVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 【Controller 控制层】暴露名片数据接口，全部是公开读（无需登录）。 */
@Tag(name = "博主信息")
@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @Operation(summary = "首页名片胶囊数据")
    @GetMapping("/card")
    public Result<HomeCardVO> card() {
        return Result.ok(profileService.card());
    }

    @Operation(summary = "关于我页全部数据")
    @GetMapping("/about")
    public Result<AboutVO> about() {
        return Result.ok(profileService.about());
    }

    @Operation(summary = "技术标签（首页右栏）")
    @GetMapping("/skills")
    public Result<java.util.List<String>> skills() {
        return Result.ok(profileService.card().getSkills());
    }
}
