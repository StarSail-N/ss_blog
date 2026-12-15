package com.starsail.modules.profile.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.modules.profile.entity.Profile;
import com.starsail.modules.profile.entity.Project;
import com.starsail.modules.profile.entity.Skill;
import com.starsail.modules.profile.entity.Timeline;
import com.starsail.modules.profile.mapper.ProfileMapper;
import com.starsail.modules.profile.mapper.ProjectMapper;
import com.starsail.modules.profile.mapper.SkillMapper;
import com.starsail.modules.profile.mapper.TimelineMapper;
import com.starsail.modules.profile.service.ProfileService;
import com.starsail.modules.profile.vo.AboutVO;
import com.starsail.modules.profile.vo.HomeCardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【Service 实现类】博主名片的业务编排。
 *
 * 职责：把多个 Mapper 查出来的数据"组装"成前端要的 VO。
 * Controller 只管收发参数，不碰这些细节 —— 这就是分层的意义。
 */
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    // 依赖注入：四个 Mapper 分别对应 profile / skill / timeline / project 四张表
    private final ProfileMapper profileMapper;
    private final SkillMapper skillMapper;
    private final TimelineMapper timelineMapper;
    private final ProjectMapper projectMapper;

    /** 组装首页名片：博主信息 + 技能名列表（按 sort 排序） */
    @Override
    public HomeCardVO card() {
        Profile p = profileMapper.selectOne(Wrappers.<Profile>lambdaQuery().last("LIMIT 1"));
        HomeCardVO vo = new HomeCardVO();
        if (p != null) {
            vo.setName(p.getName());
            vo.setAvatar(p.getAvatar());
            vo.setBio(p.getBio());
            vo.setEmail(p.getEmail());
            vo.setQq(p.getQq());
            vo.setWechat(p.getWechat());
            vo.setGithub(p.getGithub());
        }
        // 首页右栏只显示技能名，不显示熟练度。
        // distinct() 是为了兜底：万一历史数据里有重复技能，前台也不会出现一堆重复标签
        vo.setSkills(skillMapper.selectList(Wrappers.<Skill>lambdaQuery()
                        .orderByAsc(Skill::getSort))
                .stream().map(Skill::getName).distinct().toList());
        return vo;
    }

    /** 组装关于我页：名片 + 技能(带熟练度) + 时间线 + 项目，全部按 sort 排序 */
    @Override
    public AboutVO about() {
        AboutVO vo = new AboutVO();
        vo.setProfile(profileMapper.selectOne(Wrappers.<Profile>lambdaQuery().last("LIMIT 1")));
        vo.setSkills(skillMapper.selectList(Wrappers.<Skill>lambdaQuery().orderByAsc(Skill::getSort)));
        vo.setTimeline(timelineMapper.selectList(Wrappers.<Timeline>lambdaQuery().orderByAsc(Timeline::getSort)));
        vo.setProjects(projectMapper.selectList(Wrappers.<Project>lambdaQuery().orderByAsc(Project::getSort)));
        return vo;
    }

    // ==================== 后台编辑 ====================

    @Override
    public AboutVO adminDetail() {
        // 复用 about()：后台看到的顺序就是前台展示的顺序，避免两边不一致
        return about();
    }

    /**
     * 保存名片：业务上这张表只允许一行。
     * 有记录就按 id 更新，没有就插入 —— 前端不需要区分"新建/编辑"。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveProfile(Profile profile) {
        Profile exist = profileMapper.selectOne(Wrappers.<Profile>lambdaQuery().last("LIMIT 1"));
        if (exist == null) {
            profileMapper.insert(profile);
            return;
        }
        profile.setId(exist.getId());
        profileMapper.updateById(profile);
    }

    /**
     * 技能保存：id 为空 → 新增，否则修改。
     * 新增和修改合成一个方法，前端只需判断"有没有 id"，少写一套接口。
     */
    @Override
    public Long saveSkill(Skill skill) {
        if (skill.getId() == null) {
            skillMapper.insert(skill);
        } else {
            skillMapper.updateById(skill);
        }
        return skill.getId();
    }

    @Override
    public void deleteSkill(Long id) {
        skillMapper.deleteById(id);   // 逻辑删除：只把 deleted 置 1
    }

    @Override
    public Long saveTimeline(Timeline timeline) {
        if (timeline.getId() == null) {
            timelineMapper.insert(timeline);
        } else {
            timelineMapper.updateById(timeline);
        }
        return timeline.getId();
    }

    @Override
    public void deleteTimeline(Long id) {
        timelineMapper.deleteById(id);
    }

    @Override
    public Long saveProject(Project project) {
        if (project.getId() == null) {
            projectMapper.insert(project);
        } else {
            projectMapper.updateById(project);
        }
        return project.getId();
    }

    @Override
    public void deleteProject(Long id) {
        projectMapper.deleteById(id);
    }
}
