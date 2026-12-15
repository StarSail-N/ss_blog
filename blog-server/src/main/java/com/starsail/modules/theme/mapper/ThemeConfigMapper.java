package com.starsail.modules.theme.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.theme.entity.ThemeConfig;
import org.apache.ibatis.annotations.Mapper;

/** 【Mapper】主题配置表读写。 */
@Mapper
public interface ThemeConfigMapper extends BaseMapper<ThemeConfig> {
}
