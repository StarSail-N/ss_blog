package com.starsail.modules.resource.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.common.Result;
import com.starsail.modules.resource.entity.ResourceCategory;
import com.starsail.modules.resource.mapper.ResourceCategoryMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 【Controller】资源分类：前台只读，后台可增删改（SecurityConfig 已拦成 ADMIN）。 */
@Tag(name = "资源分类")
@RestController
@RequestMapping("/api/v1/resource-categories")
@RequiredArgsConstructor
public class ResourceCategoryController {

    private final ResourceCategoryMapper mapper;

    @Operation(summary = "资源分类列表（公开）")
    @GetMapping
    public Result<List<ResourceCategory>> list() {
        return Result.ok(mapper.selectList(Wrappers.<ResourceCategory>lambdaQuery()
                .orderByAsc(ResourceCategory::getSort)));
    }

    @Operation(summary = "新增或更新资源分类（id 为空即新增）")
    @PostMapping
    public Result<Long> save(@RequestBody ResourceCategory category) {
        if (category.getId() == null) {
            mapper.insert(category);
        } else {
            mapper.updateById(category);
        }
        return Result.ok(category.getId());
    }

    @Operation(summary = "删除资源分类")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        mapper.deleteById(id);
        return Result.ok();
    }
}
