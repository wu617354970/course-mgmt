package com.thunisoft.course.dto;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** 课次视图（带班级名/老师名） */
@Data
public class LessonView {
    private Long id;
    private Long clazzId;
    private String clazzName;
    private Long teacherId;
    private String teacherName;
    /** 授课老师所属公司 */
    private String teacherCompany;
    private Long courseTypeId;
    private String courseTypeName;
    private LocalDate lessonDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal deductHours;
    private String status;
    private Integer rosterCount;
    private Integer markedCount;
}
