package com.starsail.modules.profile.service;

import com.starsail.modules.profile.entity.Profile;
import com.starsail.modules.profile.entity.Project;
import com.starsail.modules.profile.entity.Skill;
import com.starsail.modules.profile.entity.Timeline;
import com.starsail.modules.profile.vo.AboutVO;
import com.starsail.modules.profile.vo.HomeCardVO;

/**
 * 【Service 接口】博主名片与"关于我"数据。
 * 前半部分是前台只读，后半部分（admin 相关）是后台可视化编辑。
 */
public interface ProfileService {

    /** 首页名片胶囊数据 */
    HomeCardVO card();

    /** 关于我页全部数据 */
    AboutVO about();

    // ---------------- 后台编辑 ----------------

    /** 后台一次性拿到 名片 + 技能 + 时间线 + 项目（1 个请求代替 4 个） */
    AboutVO adminDetail();

    /** 保存博主名片（没有就新建，业务上永远只保留一行） */
    void saveProfile(Profile profile);

    /** 技能：新增或修改（id 为空即新增） */
    Long saveSkill(Skill skill);

    void deleteSkill(Long id);

    /** 时间线：新增或修改 */
    Long saveTimeline(Timeline timeline);

    void deleteTimeline(Long id);

    /** 项目：新增或修改 */
    Long saveProject(Project project);

    void deleteProject(Long id);
}
