package com.starsail.modules.friendlink.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.friendlink.entity.FriendLink;
import org.apache.ibatis.annotations.Mapper;

/** 【Mapper】友情链接。简单单表操作，直接继承 BaseMapper 即可，不用写 XML。 */
@Mapper
public interface FriendLinkMapper extends BaseMapper<FriendLink> {
}
