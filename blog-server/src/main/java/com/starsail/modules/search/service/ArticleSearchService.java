package com.starsail.modules.search.service;

import com.starsail.common.PageResult;
import com.starsail.modules.article.entity.Article;
import com.starsail.modules.article.vo.ArticleListVO;
import com.starsail.modules.search.vo.SearchStatusVO;

import java.util.List;

/**
 * 文章搜索服务接口。
 *
 * 两套实现，接口不变：
 * - Elasticsearch 主路径（全文检索 + 相关度排序 + 高亮）
 * - 数据库 LIKE 兜底（ES 挂了 / 关键词只有一个字 / 未配置 ES）
 *
 * 调用方（文章模块）只知道"同步一下""搜一下"，不关心底层是谁。
 */
public interface ArticleSearchService {

    /** 新增/更新文章时同步索引 */
    void save(Article article, List<String> tagNames);

    /** 删除/下架文章时移除索引 */
    void delete(Long id);

    /** 全文检索 */
    PageResult<ArticleListVO> search(String keyword, int pageNum, int pageSize);

    /** 重建索引（后台）：删除旧索引 → 按最新 mapping 重建 → 全量灌入 */
    long rebuildAll();

    /** 当前检索引擎状态 */
    SearchStatusVO status();
}
