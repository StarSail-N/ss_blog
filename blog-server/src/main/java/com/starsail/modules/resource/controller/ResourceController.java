package com.starsail.modules.resource.controller;

import com.starsail.common.PageResult;
import com.starsail.common.Result;
import com.starsail.modules.resource.entity.Resource;
import com.starsail.modules.resource.service.ResourceService;
import com.starsail.modules.resource.vo.ResourceVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/** 【Controller】资源接口：浏览/下载公开，上传/删除仅后台。 */
@Tag(name = "资源广场")
@RestController
@RequestMapping("/api/v1/resources")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService service;

    @Value("${blog.storage.local-dir}")
    private String localDir;

    @Operation(summary = "资源列表")
    @GetMapping
    public Result<PageResult<ResourceVO>> page(
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "12") int pageSize) {
        return Result.ok(service.page(categoryId, keyword, pageNum, pageSize));
    }

    @Operation(summary = "上传资源（后台）")
    @PostMapping("/upload")
    public Result<Long> upload(@RequestParam("file") MultipartFile file,
                               @RequestParam(required = false) String name,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) Long categoryId) {
        return Result.ok(service.upload(file, name, description, categoryId));
    }

    @Operation(summary = "下载资源（计数）")
    @GetMapping("/{id}/download")
    public void download(@PathVariable Long id, HttpServletRequest req,
                         HttpServletResponse resp) throws Exception {
        Resource r = service.getById(id);
        service.incrDownload(id, visitorId(req, resp));

        Path file = Paths.get(localDir, r.getPath()).toAbsolutePath().normalize();
        if (!Files.exists(file)) {
            resp.sendError(404, "文件已丢失");
            return;
        }
        // 中文文件名必须 URL 编码，否则下载后乱码
        String encoded = URLEncoder.encode(
                r.getOriginalName() == null ? "download." + r.getExt() : r.getOriginalName(),
                StandardCharsets.UTF_8).replace("+", "%20");
        resp.setContentType("application/octet-stream");
        resp.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        resp.setContentLengthLong(Files.size(file));
        Files.copy(file, resp.getOutputStream());
        resp.flushBuffer();
    }

    @Operation(summary = "删除资源（后台）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.ok();
    }

    @Operation(summary = "修改资源信息（后台）")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Resource patch) {
        service.update(id, patch);
        return Result.ok();
    }

    private String visitorId(HttpServletRequest req, HttpServletResponse resp) {
        if (req.getCookies() != null) {
            for (Cookie c : req.getCookies()) if ("vid".equals(c.getName())) return c.getValue();
        }
        String vid = UUID.randomUUID().toString().substring(0, 16);
        Cookie cookie = new Cookie("vid", vid);
        cookie.setMaxAge(365 * 24 * 3600);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        resp.addCookie(cookie);
        return vid;
    }
}
