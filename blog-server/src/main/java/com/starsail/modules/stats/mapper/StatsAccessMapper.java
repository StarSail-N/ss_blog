package com.starsail.modules.stats.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.stats.entity.StatsAccess;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDate;

/** 【Mapper】访问统计 —— 除了基础 CRUD，还用注解写了两个统计 SQL。 */
@Mapper
public interface StatsAccessMapper extends BaseMapper<StatsAccess> {

    /**
     * 埋点落库：有则累加，没有则插入。
     * ON DUPLICATE KEY UPDATE 依赖 stat_date 唯一索引，避免并发插入重复日期。
     */
    @Insert("INSERT INTO stats_access (stat_date, pv, uv) VALUES (#{date}, #{pv}, #{uv}) " +
            "ON DUPLICATE KEY UPDATE pv = pv + #{pv}, uv = GREATEST(uv, #{uv})")
    void upsert(@Param("date") LocalDate date, @Param("pv") long pv, @Param("uv") long uv);

    /**
     * 定时同步用：把 Redis 里的「当天累计值」覆盖进数据库。
     *
     * 为什么不能用上面的 upsert：{@code pv = pv + #{pv}} 是累加语义，
     * 而 Redis 的 PV 本身就是当天累计值，反复同步会把它重复加上去。
     * 这里用 GREATEST 取较大值 —— 重跑任意多次结果都一样（幂等）。
     */
    @Insert("INSERT INTO stats_access (stat_date, pv, uv) VALUES (#{date}, #{pv}, #{uv}) " +
            "ON DUPLICATE KEY UPDATE pv = GREATEST(pv, #{pv}), uv = GREATEST(uv, #{uv})")
    void syncDaily(@Param("date") LocalDate date, @Param("pv") long pv, @Param("uv") long uv);

    /** 只统计某天之前的历史记录：今天的数据由 Redis 实时值代表，避免定时同步后再加一次重复 */
    @Select("SELECT IFNULL(SUM(pv), 0) FROM stats_access WHERE stat_date < #{before}")
    long sumPvBefore(@Param("before") LocalDate before);

    @Select("SELECT IFNULL(SUM(uv), 0) FROM stats_access WHERE stat_date < #{before}")
    long sumUvBefore(@Param("before") LocalDate before);
}
