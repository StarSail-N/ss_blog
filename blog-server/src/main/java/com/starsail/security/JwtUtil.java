package com.starsail.security;

import com.starsail.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 签发与解析。
 *
 * 注意 jjwt 0.12.x 与 0.9.x 的 API 差异很大：
 * - 0.9：Jwts.parser().setSigningKey(...).parseClaimsJws(...)
 * - 0.12：Jwts.parser().verifyWith(key).build().parseSignedClaims(...)
 * 网上大量教程还是旧写法，直接抄会编译不过。
 */
@Component
@RequiredArgsConstructor
public class JwtUtil {

    private final JwtProperties props;

    /** 由密钥字符串生成 HMAC-SHA 密钥对象（长度不足 32 字节会直接抛异常） */
    private SecretKey key() {
        return Keys.hmacShaKeyFor(props.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 签发 Token。
     * @param userId   管理员 ID
     * @param username 登录名
     */
    public String generate(Long userId, String username) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + Duration.ofDays(props.getExpireDays()).toMillis());
        return Jwts.builder()
                .id(UUID.randomUUID().toString())   // jti：用于登出黑名单
                .subject(username)                  // sub：主体
                .claim("uid", userId)               // 自定义声明
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key())                    // 0.12 会自动推断算法，无需显式传 HS256
                .compact();
    }

    /**
     * 解析 Token，失败返回 null（不抛异常，交给过滤器决定放行还是拒绝）。
     */
    public Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            return null;   // 过期、签名不符、格式错误统一返回 null
        }
    }

    /** 从 Claims 取用户 ID */
    public Long getUserId(Claims claims) {
        return claims.get("uid", Long.class);
    }

    /** 计算某 Token 的剩余有效期（毫秒），用于黑名单 TTL */
    public long remainMillis(Claims claims) {
        return Math.max(0, claims.getExpiration().getTime() - System.currentTimeMillis());
    }
}