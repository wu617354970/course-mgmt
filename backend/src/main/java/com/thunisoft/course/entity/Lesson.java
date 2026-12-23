package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Lesson {
    private Long id;
    private Long clazzId;
    private Long teacherId;
    private Long courseTypeId;
    private LocalDate lessonDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal deductHours;
    private String status;
    /** CLASS=班级课次；MANUAL=个人补课/补录 */
    private String source;
    /** MANUAL 课次所属学员；CLASS 为空 */
    private Long ownerStudentId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
