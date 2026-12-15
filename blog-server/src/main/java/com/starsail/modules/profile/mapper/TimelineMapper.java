package com.starsail.modules.profile.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.profile.entity.Timeline;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【Mapper 数据访问层】Timeline —— 继承 BaseMapper 后自带增删改查方法，
 * 不需要手写 SQL。Service 层通过它读写 timeline 表。
 */
@Mapper
public interface TimelineMapper extends BaseMapper<Timeline> {
}
