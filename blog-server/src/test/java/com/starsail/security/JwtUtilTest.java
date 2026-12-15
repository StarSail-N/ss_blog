package com.starsail.security;

import com.starsail.config.JwtProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** JWT 签发/解析/防篡改单测（纯逻辑，不需要 Spring）。 */
class JwtUtilTest {

    private JwtUtil newUtil(int expireDays) {
        JwtProperties props = new JwtProperties();
        props.setSecret("0123456789abcdef0123456789abcdef");   // 32 字节，满足 HS256
        props.setExpireDays(expireDays);
        return new JwtUtil(props);
    }

    @Test
    void generate_and_parse_roundtrip() {
        JwtUtil util = newUtil(7);
        String token = util.generate(42L, "alice");

        Claims claims = util.parse(token);
        assertNotNull(claims);
        assertEquals("alice", claims.getSubject());
        assertEquals(42L, util.getUserId(claims));
        assertNotNull(claims.getId(), "必须带 jti 才能做登出黑名单");
        assertTrue(util.remainMillis(claims) > 0);
    }

    @Test
    void tampered_or_garbage_token_returns_null_instead_of_throwing() {
        JwtUtil util = newUtil(7);
        String token = util.generate(1L, "admin");
        String tampered = token.substring(0, token.length() - 3) + "abc";

        assertNull(util.parse(tampered));
        assertNull(util.parse("not-a-jwt"));
        assertNull(util.parse(""));
    }

    @Test
    void expireMillis_matches_configured_days() {
        JwtUtil util = newUtil(1);
        String token = util.generate(1L, "admin");
        long remain = util.remainMillis(util.parse(token));
        assertTrue(remain <= 24 * 3600 * 1000L && remain > 23 * 3600 * 1000L, "剩余有效期应接近 1 天，实际 " + remain);
    }
}
