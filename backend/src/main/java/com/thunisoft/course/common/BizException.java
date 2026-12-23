package com.thunisoft.course.common;

import org.springframework.http.HttpStatus;

/** 业务异常：code 为字符串错误码，message 为中文说明（对外直接返回） */
public class BizException extends RuntimeException {
    private final String code;
    private final HttpStatus status;
    private final Object details;

    public BizException(String code, HttpStatus status, String message) {
        this(code, status, message, null);
    }

    public BizException(String code, HttpStatus status, String message, Object details) {
        super(message);
        this.code = code;
        this.status = status;
        this.details = details;
    }

    public static BizException badRequest(String code, String message) {
        return new BizException(code, HttpStatus.BAD_REQUEST, message);
    }

    public static BizException notFound(String code, String message) {
        return new BizException(code, HttpStatus.NOT_FOUND, message);
    }

    public static BizException conflict(String code, String message) {
        return new BizException(code, HttpStatus.CONFLICT, message);
    }

    public static BizException forbidden(String code, String message) {
        return new BizException(code, HttpStatus.FORBIDDEN, message);
    }

    public static BizException unauthorized(String code, String message) {
        return new BizException(code, HttpStatus.UNAUTHORIZED, message);
    }

    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
    public Object getDetails() { return details; }
}
