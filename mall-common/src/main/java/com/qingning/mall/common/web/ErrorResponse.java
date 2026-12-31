package com.qingning.mall.common.web;

/**
 * 所有业务服务对外统一的错误结构。
 */
public record ErrorResponse(int code, String message, long timestamp) {

    public static ErrorResponse of(int code, String message) {
        return new ErrorResponse(code, message, System.currentTimeMillis());
    }
}
