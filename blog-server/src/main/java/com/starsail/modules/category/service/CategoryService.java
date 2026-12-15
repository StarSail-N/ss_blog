package com.starsail.modules.category.service;

import com.starsail.modules.category.dto.CategorySaveRequest;
import com.starsail.modules.category.entity.Category;

import java.util.List;

/** 分类服务接口（实现类在 impl 包） */
public interface CategoryService {

    /** 全部分类（按 sort 升序） */
    List<Category> list();

    /** 新增分类，返回主键 */
    Long create(CategorySaveRequest req);

    /** 编辑分类 */
    void update(Long id, CategorySaveRequest req);

    /** 删除分类；分类下还有文章时拒绝删除 */
    void delete(Long id);

    /** 重算分类文章数 */
    void recalculate();
}
