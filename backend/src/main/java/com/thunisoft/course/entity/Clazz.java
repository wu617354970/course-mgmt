package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Clazz {
    private Long id;
    private String name;
    private Long courseTypeId;
    private Long teacherId;
    private BigDecimal deductHours;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
