package com.thunisoft.course.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 学员所在班级（含生效扣课时，供手工登记选班用） */
@Data
public class StudentClazzView {
    private Long clazzId;
    private String clazzName;
    private Long teacherId;
    private String teacherName;
    /** 授课老师所属公司 */
    private String teacherCompany;
    private BigDecimal deductHours;
    private Long courseTypeId;
    private String courseTypeName;
    private LocalDateTime joinedAt;
}
