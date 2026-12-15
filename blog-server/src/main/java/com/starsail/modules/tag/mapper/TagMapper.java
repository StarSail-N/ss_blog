package com.starsail.modules.tag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.tag.entity.Tag;
import com.starsail.modules.tag.vo.TagVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {

    /** 标签云：带文章数，按数量倒序（SQL 在 TagMapper.xml） */
    List<TagVO> selectCloud();
}
