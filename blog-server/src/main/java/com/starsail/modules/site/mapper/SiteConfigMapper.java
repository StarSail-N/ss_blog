package com.starsail.modules.site.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.site.entity.SiteConfig;
import org.apache.ibatis.annotations.Mapper;

/** 【Mapper】站点配置。单表且无自定义 SQL，继承 BaseMapper 就够了。 */
@Mapper
public interface SiteConfigMapper extends BaseMapper<SiteConfig> {
}
