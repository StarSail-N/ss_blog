package com.starsail.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置，对应 application.yml 的 blog.jwt。
 */
@Data
@Component
@ConfigurationProperties(prefix = "blog.jwt")
public class JwtProperties {
    /** 签名密钥，必须是 32 字节以上（HS256 要求），生产用环境变量注入 */
    private String secret;
    /** 有效期（天） */
    private int expireDays = 7;
}