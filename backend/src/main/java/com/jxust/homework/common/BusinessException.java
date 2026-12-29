package com.jxust.homework.common;

/**
 * 业务异常：由全局异常处理器转换为统一响应体
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException(Result.BAD_REQUEST, message);
    }

    public static BusinessException unauthorized(String message) {
        return new BusinessException(Result.UNAUTHORIZED, message);
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException(Result.FORBIDDEN, message);
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(Result.NOT_FOUND, message);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(Result.CONFLICT, message);
    }
}