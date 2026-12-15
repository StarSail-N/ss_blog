package com.starsail.modules.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user")
public class User extends BaseEntity {
    private String username;
    /** BCrypt 密文，绝不能返回给前端 */
    private String password;
    private String nickname;
    private String avatar;
    private LocalDateTime lastLoginAt;
}