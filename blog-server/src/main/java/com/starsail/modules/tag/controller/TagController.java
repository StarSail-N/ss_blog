package com.starsail.modules.tag.controller;

import com.starsail.common.Result;
import com.starsail.modules.tag.dto.TagSaveRequest;
import com.starsail.modules.tag.service.TagService;
import com.starsail.modules.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 标签接口 */
@Tag(name = "标签")
@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @Operation(summary = "标签云（公开，带文章数）")
    @GetMapping
    public Result<List<TagVO>> cloud() {
        return Result.ok(tagService.cloud());
    }

    @Operation(summary = "新增标签")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody TagSaveRequest req) {
        return Result.ok(tagService.create(req));
    }

    @Operation(summary = "编辑标签")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody TagSaveRequest req) {
        tagService.update(id, req);
        return Result.ok();
    }

    @Operation(summary = "删除标签")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "合并标签")
    @PostMapping("/merge")
    public Result<Void> merge(@RequestParam Long fromId, @RequestParam Long toId) {
        tagService.merge(fromId, toId);
        return Result.ok();
    }
}
