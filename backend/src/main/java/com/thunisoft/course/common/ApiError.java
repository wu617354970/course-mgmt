package com.thunisoft.course.common;

import lombok.Data;

/** 统一错误体：{code, message, details?}；成功不套信封 */
@Data
public class ApiError {
    private String code;
    private String message;
    private Object details;

    public ApiError(String code, String message, Object details) {
        this.code = code;
        this.message = message;
        this.details = details;
    }
}
