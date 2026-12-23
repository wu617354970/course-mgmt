package com.thunisoft.course.entity;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class HourLedger {
    private Long id;
    private Long studentId;
    private Long courseTypeId;
    private BigDecimal changeHours;
    /** 本笔金额（元）：充值/正向调账为正，扣课时与冲正为 0（D31） */
    private BigDecimal amount;
    /** 本笔单价快照（元/课时），仅涉金额时非空 */
    private BigDecimal unitPrice;
    private BigDecimal balanceAfter;
    private String type;
    private Long lessonId;
    private Long attendanceId;
    private String remark;
    private Long operatorId;
    private LocalDateTime createdAt;
}
