package com.example.portfolio.common;

/**
 * 业务规则不满足时抛出，由全局异常处理转换为 400 响应。
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
