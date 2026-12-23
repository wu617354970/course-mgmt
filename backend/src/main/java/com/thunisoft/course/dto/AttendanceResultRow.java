package com.thunisoft.course.dto;


import lombok.Data;
import java.math.BigDecimal;

@Data
public class AttendanceResultRow {
    private Long studentId;
    private String status;
    private BigDecimal deductHours;
    private BigDecimal remainHoursAfter;
    private boolean changed;
}
