package com.starsail.modules.user.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【VO】管理员账号展示信息 —— 刻意不含 password 字段。
 * 用 VO 而不是直接返回 User 实体，就是为了从结构上杜绝"把密文/密码哈希带出去"。
 */
@Data
public class AdminVO {
    private Long id;
    private String username;
    private String nickname;
    /** 最近一次登录时间 */
    private LocalDateTime lastLoginAt;
    /** 创建时间 */
    private LocalDateTime createTime;
}
