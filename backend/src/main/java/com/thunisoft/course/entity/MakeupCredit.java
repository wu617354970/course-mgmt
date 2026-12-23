package com.thunisoft.course.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 补课凭证（D33）：学员请假落下的那一节课，挂一张可核销的额度。
 * 请假审批通过 → 生成 OPEN；补课登记时核销 → USED；请假被改判驳回 → VOID。
 */
@Data
public class MakeupCredit {
    private Long id;
    private Long studentId;
    private Long courseTypeId;
    /** 因哪节课请假而生成 */
    private Long sourceLessonId;
    private Long leaveRequestId;
    /** 可补课时（= 该课次扣课时） */
    private BigDecimal hours;
    /** OPEN / USED / VOID */
    private String status;
    private LocalDate expireDate;
    private Long usedLessonId;
    private LocalDateTime usedAt;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
