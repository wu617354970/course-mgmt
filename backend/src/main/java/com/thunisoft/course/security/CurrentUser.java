package com.thunisoft.course.security;

import lombok.Data;

@Data
public class CurrentUser {
    private Long userId;
    private String username;
    private String role;
    private Long teacherId;
    private Long studentId;

    public boolean isAdmin() { return "ADMIN".equals(role); }
    public boolean isTeacher() { return "TEACHER".equals(role); }
    public boolean isStudent() { return "STUDENT".equals(role); }
}
