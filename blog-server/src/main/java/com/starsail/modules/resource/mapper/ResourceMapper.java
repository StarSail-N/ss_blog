package com.starsail.modules.resource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.resource.entity.Resource;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 【Mapper】资源表读写 + 下载计数。 */
@Mapper
public interface ResourceMapper extends BaseMapper<Resource> {

    /** 下载计数 +delta（用 Redis 累加后批量回写，避免高并发行锁） */
    @Update("UPDATE resource SET download_count = download_count + #{delta} WHERE id = #{id}")
    void incrDownload(@Param("id") Long id, @Param("delta") long delta);
}
