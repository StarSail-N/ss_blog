package com.starsail.modules.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.article.entity.ArticleTag;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ArticleTagMapper extends BaseMapper<ArticleTag> {

    /**
     * 标签合并：把 from 标签的所有关联复制到 to 标签。
     * INSERT IGNORE 依赖 uk_article_tag 唯一键，自动跳过已存在的重复关联。
     */
    @Insert("""
        INSERT IGNORE INTO article_tag (article_id, tag_id)
        SELECT article_id, #{toId} FROM article_tag WHERE tag_id = #{fromId}
        """)
    void mergeRelation(@Param("fromId") Long fromId, @Param("toId") Long toId);
}
