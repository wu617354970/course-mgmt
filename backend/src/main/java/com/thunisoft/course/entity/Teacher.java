package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Teacher {
    private Long id;
    private String name;
    private String phone;
    /** 所属公司/机构 */
    private String company;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
