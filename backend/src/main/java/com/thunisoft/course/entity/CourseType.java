package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class CourseType {
    private Long id;
    private String name;
    private BigDecimal deductHours;
    /** 课时单价（元/课时），充值时默认取此价（D31） */
    private BigDecimal unitPrice;
    private String remark;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
