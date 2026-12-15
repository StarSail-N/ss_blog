package com.starsail.modules.common;

import com.starsail.common.BizException;
import com.starsail.common.Result;
import com.starsail.common.ResultCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "探针", description = "验证基础设施是否正常，上线前可删除")
@RestController
@RequestMapping("/api/v1/ping")
public class PingController {

    @Operation(summary = "健康检查")
    @GetMapping
    public Result<Map<String, Object>> ping() {
        return Result.ok(Map.of("status", "UP", "app", "blog-server"));
    }

    @Operation(summary = "验证业务异常处理")
    @GetMapping("/biz-error")
    public Result<Void> bizError() {
        throw new BizException(ResultCode.NOT_FOUND, "这是一个业务异常示例");
    }

    @Operation(summary = "验证参数校验")
    @GetMapping("/validate")
    public Result<String> validate(@RequestParam String name) {
        if (name.isBlank()) {
            throw new BizException(ResultCode.PARAM_ERROR, "name 不能为空");
        }
        return Result.ok("hello " + name);
    }
}
