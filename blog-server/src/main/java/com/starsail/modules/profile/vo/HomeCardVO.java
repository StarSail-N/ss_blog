package com.starsail.modules.profile.vo;

import lombok.Data;
import java.util.List;

/** 【VO 视图对象】首页名片胶囊需要的全部数据 = 博主信息 + 技能标签。 */
@Data
public class HomeCardVO {
    private String name;
    private String avatar;
    private String bio;
    private String email;
    private String qq;
    private String wechat;
    private String github;
    private List<String> skills;   // 只取技能名，首页右栏展示
}
