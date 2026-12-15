package com.starsail.modules.category.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.common.BizException;
import com.starsail.common.ResultCode;
import com.starsail.modules.article.entity.Article;
import com.starsail.modules.article.mapper.ArticleMapper;
import com.starsail.modules.category.dto.CategorySaveRequest;
import com.starsail.modules.category.entity.Category;
import com.starsail.modules.category.mapper.CategoryMapper;
import com.starsail.modules.category.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final ArticleMapper articleMapper;

    @Override
    public List<Category> list() {
        return categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CategorySaveRequest req) {
        Long exists = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getSlug, req.getSlug()));
        if (exists > 0) {
            throw new BizException(ResultCode.CONFLICT, "别名已被占用：" + req.getSlug());
        }
        Category c = new Category();
        c.setName(req.getName());
        c.setSlug(req.getSlug());
        c.setDescription(req.getDescription());
        c.setSort(req.getSort());
        c.setArticleCount(0);
        categoryMapper.insert(c);
        return c.getId();
    }

    @Override
    public void update(Long id, CategorySaveRequest req) {
        Category c = new Category();
        c.setId(id);
        c.setName(req.getName());
        c.setSlug(req.getSlug());
        c.setDescription(req.getDescription());
        c.setSort(req.getSort());
        categoryMapper.updateById(c);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // 有文章的分类不允许直接删：否则文章变成"无分类孤儿"
        Long count = articleMapper.selectCount(Wrappers.<Article>lambdaQuery()
                .eq(Article::getCategoryId, id));
        if (count > 0) {
            throw new BizException(ResultCode.CONFLICT,
                    "该分类下还有 " + count + " 篇文章，请先移动或删除");
        }
        categoryMapper.deleteById(id);
    }

    /**
     * 重算所有分类的文章数（兜底校准）。
     * 一条 UPDATE ... JOIN 聚合搞定，比循环 update 快一个数量级。
     */
    @Override
    public void recalculate() {
        categoryMapper.recalculateArticleCount();
    }
}