package com.starsail.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 开发期静态资源映射。
 * 生产环境由 Nginx 的 /static/ 直接映射 upload 目录，这个配置不会被用到。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${blog.storage.local-dir}")
    private String localDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // /static/xxx → ./upload/xxx，注意结尾必须带斜杠
        registry.addResourceHandler("/static/**")
                .addResourceLocations("file:" + localDir + "/");
    }
}