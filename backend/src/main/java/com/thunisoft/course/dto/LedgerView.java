package com.thunisoft.course.dto;


import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 课时流水视图 */
@Data
public class LedgerView {
    private Long id;
    private Long studentId;
    private String studentName;
    private Long courseTypeId;
    private String courseTypeName;
    private BigDecimal changeHours;
    private BigDecimal balanceAfter;
    /** 本笔金额（元）：充值/正向调账为正，扣课时与冲正为 0（D31） */
    private BigDecimal amount;
    /** 本笔单价快照（元/课时） */
    private BigDecimal unitPrice;
    private String type;
    private Long lessonId;
    private String remark;
    private String operatorName;
    private LocalDateTime createdAt;
    /** 关联课次日期，手工课消修改时回填 */
    private java.time.LocalDate lessonDate;
    private java.time.LocalTime startTime;
    private java.time.LocalTime endTime;
    /** CLASS=班级点名 MANUAL=手工登记 */
    private String lessonSource;
}
