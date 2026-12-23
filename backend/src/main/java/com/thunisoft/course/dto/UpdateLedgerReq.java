package com.thunisoft.course.dto;


import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** 修改一笔课时流水。消耗类 hours 传正数，表示扣了多少课时 */
@Data
public class UpdateLedgerReq {
    @NotNull(message = "课时不能为空")
    private BigDecimal hours;
    /** 单价：充值、正向调账时使用 */
    private BigDecimal unitPrice;
    private String remark;
    /** 流水时间；充值时即缴费时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime occurredAt;
    /** 改到哪个课程包；消耗流水不允许改课程 */
    private Long courseTypeId;
    /** 手工课消可同时改上课日期与时段 */
    private LocalDate lessonDate;
    @JsonFormat(pattern = "HH:mm:ss")
    private LocalTime startTime;
    @JsonFormat(pattern = "HH:mm:ss")
    private LocalTime endTime;
}
