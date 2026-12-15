package com.starsail.common;

import lombok.Getter;

/**
 * 错误码枚举。
 * 约定：0 成功；4xxxx 客户端问题；5xxxx 服务端问题。
 * 用枚举而不是散落的魔法数字，前端可以据此做差异化处理（如 40101 跳登录）。
 */
@Getter
public enum ResultCode {

    SUCCESS(0, "success"),
    PARAM_ERROR(40001, "参数校验失败"),
    UNAUTHORIZED(40101, "未登录或登录已过期"),
    FORBIDDEN(40301, "无权限访问"),
    NOT_FOUND(40401, "资源不存在"),
    CONFLICT(40901, "操作冲突"),
    FILE_TOO_LARGE(41301, "文件超出大小限制"),
    TOO_MANY_REQUESTS(42901, "请求过于频繁"),
    SERVER_ERROR(50001, "服务器开小差了，请稍后再试");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
