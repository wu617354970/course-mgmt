package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Student {
    private Long id;
    private String name;
    private String phone;
    private String status;
    private BigDecimal totalHours;
    private BigDecimal remainHours;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
