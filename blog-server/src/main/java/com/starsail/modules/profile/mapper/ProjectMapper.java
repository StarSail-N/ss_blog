package com.starsail.modules.profile.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.profile.entity.Project;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【Mapper 数据访问层】Project —— 继承 BaseMapper 后自带增删改查方法，
 * 不需要手写 SQL。Service 层通过它读写 project 表。
 */
@Mapper
public interface ProjectMapper extends BaseMapper<Project> {
}
