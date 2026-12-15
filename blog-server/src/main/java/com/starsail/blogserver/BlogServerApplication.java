package com.starsail.blogserver;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 应用启动类。
 *
 * 【关键】@ComponentScan 为什么必须写：
 * 这个类在 com.starsail.blogserver 包，而 controller/config/service/security 等
 * 都在 com.starsail 的其他子包里（相对启动类是"兄弟包"而非"子包"）。
 * Spring Boot 默认只扫描启动类所在包及其子包——不写 @ComponentScan，
 * SecurityConfig 和所有 Controller 都不会被加载，接口会全部走默认 Basic 认证(401)。
 *
 * @EnableScheduling 开启定时任务（第 12 章统计落库用）
 * @MapperScan       扫描所有 Mapper 接口，省去逐個写 @Mapper
 */
@EnableScheduling
@SpringBootApplication
@ComponentScan("com.starsail")
@MapperScan("com.starsail.modules.**.mapper")
public class BlogServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlogServerApplication.class, args);
    }
}
