package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class User {
    private Long id;
    private String username;
    private String passwordHash;
    private String role;
    private Long teacherId;
    private Long studentId;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
