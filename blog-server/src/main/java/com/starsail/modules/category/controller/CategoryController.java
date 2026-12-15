package com.starsail.modules.category.controller;

import com.starsail.common.Result;
import com.starsail.modules.category.dto.CategorySaveRequest;
import com.starsail.modules.category.entity.Category;
import com.starsail.modules.category.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 分类接口 */
@Tag(name = "分类")
@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "分类列表（公开）")
    @GetMapping
    public Result<List<Category>> list() {
        return Result.ok(categoryService.list());
    }

    @Operation(summary = "新增分类")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody CategorySaveRequest req) {
        return Result.ok(categoryService.create(req));
    }

    @Operation(summary = "编辑分类")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CategorySaveRequest req) {
        categoryService.update(id, req);
        return Result.ok();
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "重算分类文章数")
    @PostMapping("/recalculate")
    public Result<Void> recalculate() {
        categoryService.recalculate();
        return Result.ok();
    }
}
