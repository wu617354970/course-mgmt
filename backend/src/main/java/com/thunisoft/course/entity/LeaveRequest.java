package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class LeaveRequest {
    private Long id;
    private Long studentId;
    private Long clazzId;
    private Long lessonId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String reason;
    private String status;
    private Long reviewerId;
    private LocalDateTime reviewedAt;
    private String reviewRemark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
