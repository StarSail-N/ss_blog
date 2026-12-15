package com.starsail.common;

import lombok.Getter;

/**
 * 业务异常：主动抛出、可被用户理解的错误。
 * 与「系统异常」的区别：BizException 的 message 可以直接展示给用户，
 * 系统异常必须隐藏细节（避免泄露 SQL、类名、路径）。
 */
@Getter
public class BizException extends RuntimeException{

    private final int code;

    public BizException(ResultCode rc) {
        super(rc.getMessage());
        this.code = rc.getCode();
    }

    public BizException(ResultCode rc, String message) {
        super(message);
        this.code = rc.getCode();
    }
}
