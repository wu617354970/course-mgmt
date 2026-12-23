package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Attendance {
    private Long id;
    private Long lessonId;
    private Long studentId;
    private String status;
    private Long markedBy;
    private LocalDateTime markedAt;
}
