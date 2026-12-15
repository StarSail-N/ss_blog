package com.starsail.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;
import java.util.function.Function;

/**
 * 分页响应体。
 * 与 MyBatis-Plus 的 IPage 解耦：Controller 不把框架对象直接吐给前端，
 * 避免前端被框架字段（如 orders/optimizeCountSql）污染。
 */
@Data
public class PageResult<T> {
    private List<T> list;      // 当前页数据
    private long total;        // 总条数
    private long pageNum;      // 当前页码
    private long pageSize;     // 每页条数
    private long pages;        // 总页数，前端分页组件直接用

    /** 从 IPage 构造 */
    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.setList(page.getRecords());
        r.setTotal(page.getTotal());
        r.setPageNum(page.getCurrent());
        r.setPageSize(page.getSize());
        r.setPages(page.getPages());
        return r;
    }

    /** 从 IPage 构造并做 Entity → VO 转换（最常用） */
    public static <E, T> PageResult<T> of(IPage<E> page, Function<E, T> mapper) {
        PageResult<T> r = new PageResult<>();
        r.setList(page.getRecords().stream().map(mapper).toList());
        r.setTotal(page.getTotal());
        r.setPageNum(page.getCurrent());
        r.setPageSize(page.getSize());
        r.setPages(page.getPages());
        return r;
    }
}