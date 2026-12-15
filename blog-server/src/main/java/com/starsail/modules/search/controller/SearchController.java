package com.starsail.modules.search.controller;

import com.starsail.common.PageResult;
import com.starsail.common.Result;
import com.starsail.modules.article.vo.ArticleListVO;
import com.starsail.modules.search.service.ArticleSearchService;
import com.starsail.modules.search.vo.SearchStatusVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 搜索接口 */
@Tag(name = "搜索")
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final ArticleSearchService searchService;

    @Operation(summary = "文章全文检索")
    @GetMapping
    public Result<PageResult<ArticleListVO>> search(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        if (keyword == null || keyword.isBlank()) {
            return Result.ok(new PageResult<>());
        }
        return Result.ok(searchService.search(keyword.trim(), pageNum, pageSize));
    }

    @Operation(summary = "重建索引（后台，需登录）")
    @PostMapping("/rebuild")
    public Result<Long> rebuild() {
        return Result.ok(searchService.rebuildAll());
    }

    @Operation(summary = "搜索引擎状态（前台可读，用于提示是否降级）")
    @GetMapping("/status")
    public Result<SearchStatusVO> status() {
        return Result.ok(searchService.status());
    }
}
