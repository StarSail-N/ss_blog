package com.starsail.modules.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * BaseMapper 已提供 insert/selectById/selectOne/updateById 等常用方法，
 * 简单 CRUD 不需要写任何 SQL。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}