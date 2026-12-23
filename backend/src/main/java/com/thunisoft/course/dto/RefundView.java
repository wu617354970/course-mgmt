package com.thunisoft.course.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 退费单视图（D34） */
@Data
public class RefundView {
    private Long id;
    private Long studentId;
    private String studentName;
    private Long courseTypeId;
    private String courseTypeName;
    private BigDecimal hours;
    private BigDecimal unitPrice;
    private BigDecimal amount;
    private String reason;
    /** PENDING / APPROVED / REJECTED */
    private String status;
    private Long applicantId;
    private String applicantName;
    private Long approverId;
    private String approverName;
    private LocalDateTime approvedAt;
    private String approveRemark;
    private LocalDateTime createdAt;
    /** 该包当前剩余课时（列表页给审批人做判断用） */
    private BigDecimal remainHours;
}
