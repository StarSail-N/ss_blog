package com.starsail.modules.profile.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.profile.entity.Skill;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【Mapper 数据访问层】Skill —— 继承 BaseMapper 后自带增删改查方法，
 * 不需要手写 SQL。Service 层通过它读写 skill 表。
 */
@Mapper
public interface SkillMapper extends BaseMapper<Skill> {
}
