package com.starsail.blogserver;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 应用启动类。
 *
 * @EnableScheduling：开启定时任务，用于统计落库、阅读量回写（第 12 章）
 * @MapperScan：扫描 Mapper 接口，省去每个接口上写 @Mapper
 */
@EnableScheduling
//@MapperScan("com.mobai.blog.modules.**.mapper")
@SpringBootApplication
public class BlogServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlogServerApplication.class, args);
    }

}
