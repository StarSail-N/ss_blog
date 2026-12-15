package com.starsail.modules.user.controller;

import com.starsail.common.Result;
import com.starsail.modules.user.dto.AdminSaveRequest;
import com.starsail.modules.user.service.AdminAccountService;
import com.starsail.modules.user.vo.AdminVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 【Controller】管理员账号管理。
 *
 * 权限说明：/api/v1/** 在 SecurityConfig 里除白名单外都要求 ADMIN 角色，
 * 所以这里不需要额外注解，未登录访问统一 401。
 * 不提供删除接口：管理员账号是系统入口，误删会锁死后台；需要调整就改用户名/密码。
 */
@Tag(name = "管理员账号")
@RestController
@RequestMapping("/api/v1/admins")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    @Operation(summary = "管理员列表（不含密码）")
    @GetMapping
    public Result<List<AdminVO>> list() {
        return Result.ok(adminAccountService.list());
    }

    @Operation(summary = "新增管理员账号")
    @PostMapping
    public Result<Long> create(@RequestBody AdminSaveRequest req) {
        return Result.ok(adminAccountService.create(req));
    }

    @Operation(summary = "修改管理员用户名 / 密码 / 昵称")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody AdminSaveRequest req) {
        adminAccountService.update(id, req);
        return Result.ok();
    }
}
