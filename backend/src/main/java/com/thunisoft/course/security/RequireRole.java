package com.thunisoft.course.security;

import java.lang.annotation.*;

/** 标注在 Controller 类或方法上，限定可访问角色（ADMIN/TEACHER/STUDENT） */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {
    String[] value();
}
