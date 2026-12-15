package com.starsail.modules.site.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.site.entity.SiteContent;
import org.apache.ibatis.annotations.Mapper;

/** 【Mapper】站点内容表的读写（继承 BaseMapper 自带 CRUD）。 */
@Mapper
public interface SiteContentMapper extends BaseMapper<SiteContent> {
}
