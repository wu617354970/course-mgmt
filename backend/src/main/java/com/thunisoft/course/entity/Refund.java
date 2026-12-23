package com.thunisoft.course.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退费单（D34）。两步走：
 * 1. 申请（PENDING）—— 只落单、冻结「打算退多少」，不动账；
 * 2. 审批（APPROVED）—— 二次密码校验通过才执行：冲减课时包 + 写 REFUND 流水。
 * 这样财务随时能看到「已申请未执行」的敞口，而账面上不会出现「莫名其妙少了几课时」。
 */
@Data
public class Refund {
    private Long id;
    private Long studentId;
    private Long courseTypeId;
    private BigDecimal hours;
    /** 退款单价快照 = 该包加权均价（D31 口径延伸：涨价不影响退多少） */
    private BigDecimal unitPrice;
    private BigDecimal amount;
    private String reason;
    /** PENDING / APPROVED / REJECTED */
    private String status;
    private Long applicantId;
    private Long approverId;
    private LocalDateTime approvedAt;
    private String approveRemark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
