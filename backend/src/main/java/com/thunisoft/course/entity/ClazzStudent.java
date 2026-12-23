package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class ClazzStudent {
    private Long id;
    private Long clazzId;
    private Long studentId;
    private LocalDateTime joinedAt;
    private LocalDateTime leftAt;
    private String status;
}
