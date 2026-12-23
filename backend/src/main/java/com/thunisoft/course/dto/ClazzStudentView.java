package com.thunisoft.course.dto;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 班级学员视图（含学员余额，供入班列表 / 应到名单使用） */
@Data
public class ClazzStudentView {
    private Long id;
    private Long clazzId;
    private Long studentId;
    private String name;
    private String phone;
    private String studentStatus;
    private BigDecimal totalHours;
    private BigDecimal remainHours;
    private LocalDateTime joinedAt;
    private LocalDateTime leftAt;
    private String status;
}
