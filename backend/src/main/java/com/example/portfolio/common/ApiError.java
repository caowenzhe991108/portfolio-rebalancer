package com.example.portfolio.common;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 统一错误响应体，前端拦截器读取 message 字段直接提示。
 */
public record ApiError(int code, String message, String path, List<String> details, String timestamp) {

    public static ApiError of(int code, String message, String path) {
        return new ApiError(code, message, path, List.of(), OffsetDateTime.now().toString());
    }

    public static ApiError of(int code, String message, String path, List<String> details) {
        return new ApiError(code, message, path, details, OffsetDateTime.now().toString());
    }
}
