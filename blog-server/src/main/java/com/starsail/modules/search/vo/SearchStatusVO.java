package com.starsail.modules.search.vo;

import lombok.Data;

/**
 * 【VO】搜索能力自述 —— 给前端和运维看的"当前用的是哪套引擎、索引里有多少文档"。
 *
 * 为什么要暴露这个：搜索有两套实现（ES / DB LIKE 兜底），
 * 页面上一句"当前为降级检索"能省掉半夜排查"为什么搜得慢"的时间。
 */
@Data
public class SearchStatusVO {
    /** es = 走 Elasticsearch；db = 降级为数据库 LIKE */
    private String engine;
    /** ES 是否可用（配置了地址且能连上） */
    private boolean healthy;
    /** 索引名 */
    private String indexName;
    /** 索引内文档数 */
    private long docCount;
    /** 人类可读的说明 */
    private String message;
}
