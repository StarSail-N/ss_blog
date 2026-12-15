package com.starsail.modules.article.controller;

import com.starsail.common.PageResult;
import com.starsail.common.Result;
import com.starsail.modules.article.dto.ArticleQuery;
import com.starsail.modules.article.dto.ArticleSaveRequest;
import com.starsail.modules.article.entity.Article;
import com.starsail.modules.article.service.ArticleService;
import com.starsail.modules.article.vo.ArticleDetailVO;
import com.starsail.modules.article.vo.ArticleListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * 【Controller 控制层】文章接口。
 *
 * 前台（GET）全部公开，后台（POST/PUT/PATCH/DELETE）由 SecurityConfig 统一拦成 ADMIN。
 * Controller 里不写业务判断，只做：接参数 → 调 Service → 包 Result。
 */
@Tag(name = "文章", description = "文章查询与后台管理")
@RestController
@RequestMapping("/api/v1/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    @Operation(summary = "前台文章列表（仅已发布）")
    @GetMapping
    public Result<PageResult<ArticleListVO>> list(ArticleQuery query) {
        query.setStatus(Article.STATUS_PUBLISHED);      // 前台强制只看已发布，防止草稿泄露
        return Result.ok(articleService.page(query));
    }

    @Operation(summary = "后台文章列表（全部状态）")
    @GetMapping("/manage")
    public Result<PageResult<ArticleListVO>> manage(ArticleQuery query) {
        return Result.ok(articleService.page(query));
    }

    @Operation(summary = "归档（按年月的文章索引）")
    @GetMapping("/archives")
    public Result<List<ArticleListVO>> archives() {
        return Result.ok(articleService.archives());
    }

    @Operation(summary = "文章详情")
    @GetMapping("/{id}")
    public Result<ArticleDetailVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.detail(id, false));
    }

    @Operation(summary = "阅读计数（30 分钟内同一访客只计一次）")
    @PostMapping("/{id}/view")
    public Result<Void> view(@PathVariable Long id, HttpServletRequest request, HttpServletResponse response) {
        articleService.incrView(id, resolveVisitorId(request, response));
        return Result.ok();
    }

    @Operation(summary = "点赞（同一访客每天一次），返回最新点赞数")
    @PostMapping("/{id}/like")
    public Result<Long> like(@PathVariable Long id, HttpServletRequest request, HttpServletResponse response) {
        return Result.ok(articleService.like(id, resolveVisitorId(request, response)));
    }

    @Operation(summary = "新建文章")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody ArticleSaveRequest req) {
        return Result.ok(articleService.create(req));
    }

    @Operation(summary = "更新文章")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ArticleSaveRequest req) {
        articleService.update(id, req);
        return Result.ok();
    }

    @Operation(summary = "发布/下架/转草稿")
    @PatchMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam int status) {
        articleService.changeStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除文章")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return Result.ok();
    }

    /**
     * 取访客 ID：优先读 Cookie，没有就生成一个并写回。
     *
     * 为什么一定要写回浏览器：
     *   以前只 return 不写 Cookie，导致每次请求都是新 ID，
     *   Redis 去重永远命中不了，阅读量会被刷，点赞也能无限点。
     */
    private String resolveVisitorId(HttpServletRequest request, HttpServletResponse response) {
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if ("vid".equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                    return c.getValue();
                }
            }
        }
        String vid = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        Cookie cookie = new Cookie("vid", vid);
        cookie.setMaxAge(365 * 24 * 3600);
        cookie.setPath("/");
        response.addCookie(cookie);
        return vid;
    }
}
