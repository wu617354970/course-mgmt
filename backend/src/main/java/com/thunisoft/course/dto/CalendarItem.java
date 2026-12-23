package com.thunisoft.course.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** 日历里的一条记录 = 该学员某课次的考勤 */
@Data
public class CalendarItem {
    private Long lessonId;
    private Long clazzId;
    private String clazzName;
    private String teacherName;
    /** 授课老师所属公司 */
    private String teacherCompany;
    private Long courseTypeId;
    private String courseTypeName;
    private LocalDate lessonDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal deductHours;
    /** 该学员的考勤状态：PRESENT / ABSENT / LEAVE */
    private String status;
    /** 课次状态：SCHEDULED / DONE（CANCELLED 已在 SQL 中过滤） */
    private String lessonStatus;
}
