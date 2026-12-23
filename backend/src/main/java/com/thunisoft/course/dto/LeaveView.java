package com.thunisoft.course.dto;


import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 请假视图 */
@Data
public class LeaveView {
    private Long id;
    private Long studentId;
    private String studentName;
    private Long clazzId;
    private String clazzName;
    /** 班级授课老师所属公司 */
    private String teacherCompany;
    private Long lessonId;
    private LocalDate lessonDate;
    private LocalDate startDate;
    private LocalDate endDate;
    private String reason;
    private String status;
    private Long reviewerId;
    private String reviewerName;
    private LocalDateTime reviewedAt;
    private String reviewRemark;
    private LocalDateTime createdAt;
}
