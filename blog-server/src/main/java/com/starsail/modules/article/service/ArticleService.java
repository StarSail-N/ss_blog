package com.starsail.modules.article.service;

import com.starsail.common.PageResult;
import com.starsail.modules.article.dto.ArticleQuery;
import com.starsail.modules.article.dto.ArticleSaveRequest;
import com.starsail.modules.article.vo.ArticleDetailVO;
import com.starsail.modules.article.vo.ArticleListVO;

import java.util.List;

/** 【Service 接口】文章的读写。接口只描述"能做什么"，实现放在 impl 包。 */
public interface ArticleService {

    PageResult<ArticleListVO> page(ArticleQuery query);

    ArticleDetailVO detail(Long id, boolean countView);

    Long create(ArticleSaveRequest req);

    void update(Long id, ArticleSaveRequest req);

    void changeStatus(Long id, int status);

    void delete(Long id);

    /** 阅读量 +1（Redis 去重，30 分钟同一访客只算一次） */
    void incrView(Long id, String visitorId);

    /** 归档数据：全部已发布文章，前端按年月分组 */
    List<ArticleListVO> archives();

    /**
     * 点赞：同一访客同一天只算一次（Redis SETNX）。
     * @return 最新的点赞数
     */
    long like(Long id, String visitorId);
}
