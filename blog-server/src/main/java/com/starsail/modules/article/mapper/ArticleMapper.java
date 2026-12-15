package com.starsail.modules.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.starsail.modules.article.dto.ArticleQuery;
import com.starsail.modules.article.entity.Article;
import com.starsail.modules.article.vo.ArticleListVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 分页查询列表（不查 content，减少传输）。
     * 返回类型写 IPage<ArticleListVO>，MyBatis-Plus 分页插件才能正确拼 count 与 limit。
     */
    IPage<ArticleListVO> selectPageVO(IPage<?> page, @Param("q") ArticleQuery query);

    /** 查某篇文章的所有标签名 */
    List<String> selectTagNames(@Param("articleId") Long articleId);

    /** 批量查多篇文章的标签名（列表页用，避免 N+1） */
    List<ArticleTagRow> selectTagsByArticleIds(@Param("ids") List<Long> ids);

    /** 相邻文章：上一篇 / 下一篇 */
    ArticleListVO selectPrev(@Param("id") Long id, @Param("publishedAt") java.time.LocalDateTime publishedAt);

    ArticleListVO selectNext(@Param("id") Long id, @Param("publishedAt") java.time.LocalDateTime publishedAt);

    /** 归档：全部已发布文章（id + 标题 + 时间），前端按年月分组 */
    List<ArticleListVO> selectArchive();

    /** 点赞 +1（数据库原子自增，避免并发丢更新） */
    int incrLike(@Param("id") Long id);

    /**
     * 阅读量增量回写：view_count = view_count + delta。
     * 由定时任务把 Redis 里攒的增量刷进来，delta 可为任意正数。
     */
    int addViewCount(@Param("id") Long id, @Param("delta") long delta);

    /** 内部行对象：文章 ID + 标签名 */
    class ArticleTagRow {
        private Long articleId;
        private String tagName;

        public Long getArticleId() { return articleId; }

        public void setArticleId(Long articleId) { this.articleId = articleId; }

        public String getTagName() { return tagName; }

        public void setTagName(String tagName) { this.tagName = tagName; }
    }
}
