package com.thunisoft.course.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 补课凭证视图（D33）：学员档案页「待补课时」列表 */
@Data
public class MakeupCreditView {
    private Long id;
    private Long studentId;
    private String studentName;
    private Long courseTypeId;
    private String courseTypeName;
    private Long sourceLessonId;
    /** 来源课次日期（前端展示「11-05 英语一对一 请假」） */
    private LocalDate sourceLessonDate;
    private Long leaveRequestId;
    private BigDecimal hours;
    /** OPEN / USED / VOID */
    private String status;
    private LocalDate expireDate;
    /** 距失效天数：NULL = 无期限，负数 = 已失效 */
    private Long daysToExpire;
    private Long usedLessonId;
    private LocalDateTime usedAt;
    private String remark;
    private LocalDateTime createdAt;
}
