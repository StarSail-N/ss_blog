package com.starsail.common;

import lombok.Data;

/**
 * 统一响应包装。
 * 前端只需判断 code == 0 即成功，其余情况按 message 提示，不用关心 HTTP 状态码细节。
 *
 * @param <T> 业务数据类型
 */
@Data
public class Result<T> {

    private int code;           // 0 = 成功，其余为错误码
    private String message;     // 提示信息，可直接展示给用户
    private T data;             // 业务数据，出错时为 null
    private long timestamp;     // 服务端时间戳，便于前端排查时序问题

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    /** 成功并携带数据 */
    public static <T> Result<T> ok(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), "success", data);
    }

    /** 成功但无返回体（如删除接口） */
    public static <T> Result<T> ok() {
        return new Result<>(ResultCode.SUCCESS.getCode(), "success", null);
    }

    /** 业务失败，使用预定义错误码 */
    public static <T> Result<T> fail(ResultCode rc) {
        return new Result<>(rc.getCode(), rc.getMessage(), null);
    }

    /** 业务失败，自定义提示（用于参数校验等场景） */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}
