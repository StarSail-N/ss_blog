package com.starsail.modules.profile.vo;

import com.starsail.modules.profile.entity.Profile;
import com.starsail.modules.profile.entity.Project;
import com.starsail.modules.profile.entity.Skill;
import com.starsail.modules.profile.entity.Timeline;
import lombok.Data;
import java.util.List;

/** 【VO 视图对象】关于我页的全部数据 = 名片 + 技能 + 时间线 + 项目。 */
@Data
public class AboutVO {
    private Profile profile;
    private List<Skill> skills;
    private List<Timeline> timeline;
    private List<Project> projects;
}
