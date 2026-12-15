package com.starsail.modules.profile.controller;

import com.starsail.common.Result;
import com.starsail.modules.profile.entity.Profile;
import com.starsail.modules.profile.entity.Project;
import com.starsail.modules.profile.entity.Skill;
import com.starsail.modules.profile.entity.Timeline;
import com.starsail.modules.profile.service.ProfileService;
import com.starsail.modules.profile.vo.AboutVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 【Controller】个人信息后台管理。
 *
 * 路径特意用 /profile/admin/**：
 *   - SecurityConfig 里 /api/v1/profile/** 是公开 GET，
 *     但公开规则只对 GET 生效，这里的写操作依然要求 ADMIN；
 *   - 用 admin 前缀让接口语义更清晰，一眼看出这是后台专用。
 */
@Tag(name = "博主信息（后台）")
@RestController
@RequestMapping("/api/v1/profile/admin")
@RequiredArgsConstructor
public class ProfileAdminController {

    private final ProfileService profileService;

    @Operation(summary = "一次性获取名片 + 技能 + 时间线 + 项目")
    @GetMapping("/detail")
    public Result<AboutVO> detail() {
        return Result.ok(profileService.adminDetail());
    }

    @Operation(summary = "保存博主名片")
    @PutMapping("/base")
    public Result<Void> saveProfile(@RequestBody Profile profile) {
        profileService.saveProfile(profile);
        return Result.ok();
    }

    @Operation(summary = "保存技能（id 为空新增）")
    @PostMapping("/skill")
    public Result<Long> saveSkill(@RequestBody Skill skill) {
        return Result.ok(profileService.saveSkill(skill));
    }

    @Operation(summary = "删除技能")
    @DeleteMapping("/skill/{id}")
    public Result<Void> deleteSkill(@PathVariable Long id) {
        profileService.deleteSkill(id);
        return Result.ok();
    }

    @Operation(summary = "保存时间线（id 为空新增）")
    @PostMapping("/timeline")
    public Result<Long> saveTimeline(@RequestBody Timeline timeline) {
        return Result.ok(profileService.saveTimeline(timeline));
    }

    @Operation(summary = "删除时间线")
    @DeleteMapping("/timeline/{id}")
    public Result<Void> deleteTimeline(@PathVariable Long id) {
        profileService.deleteTimeline(id);
        return Result.ok();
    }

    @Operation(summary = "保存项目（id 为空新增）")
    @PostMapping("/project")
    public Result<Long> saveProject(@RequestBody Project project) {
        return Result.ok(profileService.saveProject(project));
    }

    @Operation(summary = "删除项目")
    @DeleteMapping("/project/{id}")
    public Result<Void> deleteProject(@PathVariable Long id) {
        profileService.deleteProject(id);
        return Result.ok();
    }
}
