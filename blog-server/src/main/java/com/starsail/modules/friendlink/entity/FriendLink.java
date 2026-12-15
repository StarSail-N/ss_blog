package com.starsail.modules.friendlink.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.starsail.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 【实体类】友情链接 —— 对应 friend_link 表。
 * 个人博客的"友链"是互相导流的老传统，也是站长的社交名片。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("friend_link")
public class FriendLink extends BaseEntity {
    private String name;         // 站点名
    private String url;          // 站点地址
    private String avatar;       // 站点头像 / 图标（可为空，前端降级成文字头像）
    private String description;  // 一句话介绍
    private Integer sort;        // 排序，越小越靠前
    private Integer visible;     // 1 展示 / 0 隐藏
}
