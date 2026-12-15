package com.starsail.modules.user.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.user.dto.LoginRequest;
import com.starsail.modules.user.entity.User;
import com.starsail.modules.user.mapper.UserMapper;
import com.starsail.modules.user.service.AuthService;
import com.starsail.modules.user.vo.LoginVO;
import com.starsail.security.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String FAIL_KEY = "login:fail:";
    private static final int MAX_FAIL = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(10);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    @Override
    public LoginVO login(LoginRequest req, String ip) {
        String failKey = FAIL_KEY + ip;

        // 1. 先看是否已被锁定（防爆破）
        String failCount = redisTemplate.opsForValue().get(failKey);
        if (failCount != null && Integer.parseInt(failCount) >= MAX_FAIL) {
            throw new BizException(ResultCode.TOO_MANY_REQUESTS, "密码错误次数过多，请 10 分钟后再试");
        }

        // 2. 查用户（逻辑删除已自动过滤）
        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, req.getUsername()));

        // 3. 校验密码。注意：用户不存在也走同一句错误提示，避免暴露"该用户名存在"
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            Long fails = redisTemplate.opsForValue().increment(failKey);
            if (fails != null && fails == 1) {
                redisTemplate.expire(failKey, LOCK_DURATION);   // 首次失败开始计时
            }
            throw new BizException(ResultCode.PARAM_ERROR, "用户名或密码错误");
        }

        // 4. 登录成功：清失败计数、记录最后登录时间
        redisTemplate.delete(failKey);
        User update = new User();
        update.setId(user.getId());
        update.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(update);

        String token = jwtUtil.generate(user.getId(), user.getUsername());
        log.info("管理员登录成功: {} from {}", user.getUsername(), ip);
        return new LoginVO(token, user.getNickname(), user.getAvatar());
    }

    @Override
    public void logout(String token) {
        Claims claims = jwtUtil.parse(token);
        if (claims == null || claims.getId() == null) {
            return;   // Token 本来就不合法，无需处理
        }
        // 把 jti 加入黑名单，TTL 设为 Token 剩余有效期，到期自动清理
        redisTemplate.opsForValue().set(
                "jwt:blacklist:" + claims.getId(), "1",
                Duration.ofMillis(jwtUtil.remainMillis(claims)));
    }
}