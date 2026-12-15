package com.starsail.modules.user.service;

import com.starsail.modules.user.dto.AdminSaveRequest;
import com.starsail.modules.user.vo.AdminVO;

import java.util.List;

/**
 * 【Service】管理员账号管理（后台"管理员账号"页使用）。
 *
 * 为什么单独一个接口而不是复用 AuthService：
 * AuthService 管的是"登录/登出"这条客人通道；账号管理是"已登录管理员对同类的增改"，
 * 两者的鉴权前提、校验规则、返回结构都不一样，混在一起会让登录逻辑越来越难读。
 */
public interface AdminAccountService {

    /** 账号列表（不返回密码字段） */
    List<AdminVO> list();

    /** 新增管理员账号，返回新账号 id */
    Long create(AdminSaveRequest req);

    /** 修改用户名 / 密码 / 昵称（传什么改什么，密码留空不改） */
    void update(Long id, AdminSaveRequest req);
}
