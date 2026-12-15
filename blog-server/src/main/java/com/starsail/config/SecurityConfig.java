package com.starsail.config;

import com.starsail.security.JwtAuthenticationFilter;
import com.starsail.security.RestAccessDeniedHandler;
import com.starsail.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Spring Security 6 配置。
 *
 * 与 Spring Security 5 的差异（面试高频）：
 * - WebSecurityConfigurerAdapter 已废弃，改为声明 SecurityFilterChain Bean
 * - antMatchers 改为 requestMatchers
 * - authorizeRequests 改为 authorizeHttpRequests
 * - 链式调用全部改为 lambda DSL
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final RestAuthenticationEntryPoint entryPoint;
    private final RestAccessDeniedHandler deniedHandler;

    /** 公开读接口白名单：前台所有 GET 都不需要登录 */
    private static final String[] PUBLIC_GET = {
            "/api/v1/articles/**", "/api/v1/categories/**", "/api/v1/tags/**",
            "/api/v1/resources/**", "/api/v1/resource-categories/**",
            "/api/v1/friend-links/**",
            "/api/v1/profile/**", "/api/v1/site/**", "/api/v1/theme/**",
            "/api/v1/search/**", "/api/v1/ping/**"
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 前后端分离 + JWT，不需要 CSRF token
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                // 不创建 Session，完全依赖 Token
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // 登录与接口文档
                        .requestMatchers("/api/v1/auth/login", "/doc.html", "/v1/api-docs/**",
                                "/webjars/**", "/favicon.ico").permitAll()
                        // 后台专用的 GET 必须放在白名单之前：路径通配符是"后来先匹配"，
                        // 若先命中 /articles/** 的 permitAll，草稿就会被未登录用户看到
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/articles/manage",
                                "/api/v1/profile/admin/**",
                                "/api/v1/friend-links/manage",
                                // 背景素材体检会触发"从备份恢复文件"，不能让外部匿名调用
                                "/api/v1/theme/background/check").hasRole("ADMIN")
                        // 前台公开读
                        .requestMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()
                        // 埋点、阅读计数、点赞不需要登录
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/stats/pv",
                                "/api/v1/articles/*/view",
                                "/api/v1/articles/*/like").permitAll()
                        // 其余 API 一律要求管理员
                        .requestMatchers("/api/v1/**").hasRole("ADMIN")
                        .anyRequest().permitAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)      // 未登录 → 401
                        .accessDeniedHandler(deniedHandler))       // 无权限 → 403
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** BCrypt 密码编码器：自带随机盐，同一密码每次生成的密文都不同 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * CORS：开发期放行本机的任意端口。
     * 用 allowedOriginPatterns 而不是 allowedOrigins，是因为前者支持端口通配
     * （Vite 开发 5173、preview 4173、换端口调试都能用）；生产同源经 Nginx，此项不生效也无害。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOriginPatterns(List.of("http://localhost:[*]", "http://127.0.0.1:[*]"));
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        cfg.setAllowCredentials(true);
        cfg.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}