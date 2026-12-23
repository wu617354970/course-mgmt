package com.thunisoft.course.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 学员列表的「一个课时包一行」视图（D31）。
 *
 * 为什么不再用学员维度的一行：数学 1 课时和英语 1 课时的单价不同、余额不共享，
 * 相加出来的「累计充值 18 / 剩余合计 12」是没有业务含义的数字。
 */
@Data
public class PackageRowView {
    private Long studentId;
    private String studentName;
    private String phone;
    private String status;

    /** 该行对应的课程包；无包学员这一行 courseTypeId 为 null */
    private Long packageId;
    private Long courseTypeId;
    private String courseTypeName;
    /** 课程挂牌单价（元/课时） */
    private BigDecimal unitPrice;
    /** 每次扣课时 */
    private BigDecimal deductHours;

    private BigDecimal totalHours;
    private BigDecimal remainHours;
    private BigDecimal totalAmount;
    private BigDecimal avgPrice;
    private BigDecimal remainAmount;

    /** false = 该学员还没有这门课的课时包（列表里仍占一行，不让人凭空消失） */
    private Boolean hasPackage;
}
