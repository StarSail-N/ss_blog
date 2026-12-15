package com.starsail.modules.category.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starsail.modules.category.entity.Category;
import org.apache.ibatis.annotations.Mapper;

/**
 * 分类 Mapper。
 * 继承 BaseMapper 后自带 selectList / insert / updateById / deleteById / selectCount，
 * 只需额外声明「重算文章数」这一个自定义方法（SQL 写在 CategoryMapper.xml）。
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    /** 重算所有分类的文章数（冗余字段校准用） */
    void recalculateArticleCount();
}
