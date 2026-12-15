package com.starsail.modules.profile.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 【实体类】博主名片 —— 对应数据库 profile 表（一行数据）。
 * 首页的名片胶囊、关于我页的联系信息都读这张表。
 * 继承 BaseEntity 后自动拥有 id / createTime / updateTime / deleted 四个通用字段。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("profile")
public class Profile extends BaseEntity {
    private String name;      // 博主名，如"墨白"
    private String avatar;    // 头像相对路径
    private String bio;       // 一句话简介
    private String title;     // 身份头衔
    private String email;
    private String qq;
    private String wechat;
    private String github;
}
