package com.starsail.modules.user.dto;

import lombok.Data;

/**
 * 【DTO】管理员账号新增 / 修改请求。
 * 修改时：username 不传表示不改；password 留空表示不改密码（前端不显示旧密码）；
 * nickname 不传表示不改。
 */
@Data
public class AdminSaveRequest {
    /** 用户名：字母开头，3-30 位字母/数字/下划线 */
    private String username;
    /** 明文密码：6-64 位，入库前 BCrypt 加密，任何接口都不会回传 */
    private String password;
    /** 昵称（展示名） */
    private String nickname;
}
