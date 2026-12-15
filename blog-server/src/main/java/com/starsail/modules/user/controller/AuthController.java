package com.starsail.modules.user.controller;

import com.starsail.common.Result;
import com.starsail.modules.user.dto.LoginRequest;
import com.starsail.modules.user.service.AuthService;
import com.starsail.modules.user.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "认证", description = "管理员登录与退出")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest req, HttpServletRequest request) {
        // 取真实客户端 IP（经 Nginx 后要用 X-Forwarded-For）
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        } else {
            ip = ip.split(",")[0].trim();
        }
        return Result.ok(authService.login(req, ip));
    }

    @Operation(summary = "当前登录信息")
    @GetMapping("/me")
    public Result<Map<String, Object>> me(Authentication authentication) {
        // 不能再用 @RequestAttribute("username")：JwtAuthenticationFilter 把用户名放进了
        // SecurityContext 的 principal，并没有请求属性，原来那样写永远拿到 null 再回落 "admin"
        String username = authentication == null ? null : authentication.getName();
        return Result.ok(Map.of("username", username == null ? "" : username));
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authService.logout(header.substring(7));
        }
        return Result.ok();
    }
}
