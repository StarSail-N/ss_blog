package com.starsail.modules.friendlink.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.starsail.common.Result;
import com.starsail.modules.friendlink.entity.FriendLink;
import com.starsail.modules.friendlink.mapper.FriendLinkMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 【Controller】友情链接接口。
 *
 * 为什么这个模块没有 Service：
 *   业务只有"增删改查一张表"，没有任何编排逻辑与事务边界。
 *   加一层 Service 只是把 Mapper 的方法原样转发，属于过度设计。
 *   分层不是教条：有业务编排才需要 Service。
 */
@Tag(name = "友情链接")
@RestController
@RequestMapping("/api/v1/friend-links")
@RequiredArgsConstructor
public class FriendLinkController {

    private final FriendLinkMapper mapper;

    @Operation(summary = "前台友链列表（只返回展示中的）")
    @GetMapping
    public Result<List<FriendLink>> list() {
        return Result.ok(mapper.selectList(Wrappers.<FriendLink>lambdaQuery()
                .eq(FriendLink::getVisible, 1)
                .orderByAsc(FriendLink::getSort)));
    }

    @Operation(summary = "后台全部友链（含隐藏）")
    @GetMapping("/manage")
    public Result<List<FriendLink>> manage() {
        return Result.ok(mapper.selectList(Wrappers.<FriendLink>lambdaQuery()
                .orderByAsc(FriendLink::getSort)));
    }

    @Operation(summary = "新增或更新友链（id 为空即新增）")
    @PostMapping
    public Result<Long> save(@RequestBody FriendLink link) {
        if (link.getId() == null) {
            mapper.insert(link);
        } else {
            mapper.updateById(link);
        }
        return Result.ok(link.getId());
    }

    @Operation(summary = "删除友链")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        mapper.deleteById(id);
        return Result.ok();
    }
}
