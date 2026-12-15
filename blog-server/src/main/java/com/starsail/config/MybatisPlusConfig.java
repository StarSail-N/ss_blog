package com.starsail.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 插件配置。
 *
 * 注意：分页插件必须显式注册，否则 page() 查询不会真正分页（会一次查出全表），
 * 这是新手最常见的"数据量小时看不出问题"的坑。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // 分页插件：指定数据库类型，才能生成正确的 limit 语法
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(100L);        // 单页上限，防止前端传 pageSize=99999 拖垮数据库
        pagination.setOverflow(false);       // 页码超出总页数时返回空列表，而不是回到第一页
        interceptor.addInnerInterceptor(pagination);

        // 防全表更新/删除：拦截没有 where 条件的 update/delete，避免误操作
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());

        return interceptor;
    }
}
