package com.starsail.modules.resource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.resource.entity.ResourceCategory;
import org.apache.ibatis.annotations.Mapper;

/** 【Mapper】资源分类表 —— 简单 CRUD，直接用 BaseMapper。 */
@Mapper
public interface ResourceCategoryMapper extends BaseMapper<ResourceCategory> {
}
