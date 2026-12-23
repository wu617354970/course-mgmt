package com.thunisoft.course.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 学员某个课程包的视图（前端展示「数学小班 19 · 英语一对一 1」的依据） */
@Data
public class CourseHoursView {
    private Long id;
    private Long studentId;
    private String studentName;
    private Long courseTypeId;
    private String courseTypeName;
    /** 该课程默认扣课时，前端提示用 */
    private BigDecimal deductHours;
    private BigDecimal totalHours;
    private BigDecimal remainHours;
    /** 该课程当前挂牌单价（元/课时，取 course_type.unit_price） */
    private BigDecimal unitPrice;
    /** 该包累计充值金额 */
    private BigDecimal totalAmount;
    /** 到期日（D32）：NULL = 永久有效 */
    private LocalDate expireDate;
    /** 最近一次充值购买的有效期月数（D32）：NULL = 永久 */
    private Integer validMonths;
    /** 是否已过期（D32）：过期后 availableHours 归零、不可扣课时 */
    private Boolean expired;
    /** 距到期天数（D32）：NULL = 永久；负数表示已过期 */
    private Long daysToExpire;
    /** 当前可用课时（D32）：未过期 = remainHours，已过期 = 0 */
    private BigDecimal availableHours;
    /** 加权平均单价 = totalAmount / totalHours（totalHours=0 时回退到挂牌单价） */
    private BigDecimal avgPrice;
    /** 剩余折合金额 = remainHours × avgPrice（可为负 = 欠费） */
    private BigDecimal remainAmount;
    /** 紧凑摘要片段，如「数学小班 19」 */
    private String label;
}
