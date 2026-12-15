package com.starsail.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器。
 *
 * 关键设计：
 * 1. 继承 OncePerRequestFilter，保证一次请求只执行一次（转发时不重复）
 * 2. 解析失败时「不抛异常、不设置认证」，交给 EntryPoint 统一返回 401
 *    —— 若在这里抛异常，会被全局异常处理器接住返回 500，前端拿不到 401
 * 3. 登出后 Token 进 Redis 黑名单，这里要校验
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BLACKLIST_PREFIX = "jwt:blacklist:";

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            Claims claims = jwtUtil.parse(token);

            if (claims != null && !isBlacklisted(claims.getId())) {
                String username = claims.getSubject();
                Long uid = jwtUtil.getUserId(claims);

                // 角色固定为 ADMIN（单账号系统）。hasRole("ADMIN") 匹配的是 ROLE_ADMIN
                var auth = new UsernamePasswordAuthenticationToken(
                        username, uid, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        chain.doFilter(request, response);
    }

    /** 检查 jti 是否在登出黑名单中 */
    private boolean isBlacklisted(String jti) {
        return jti != null && Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + jti));
    }
}