package com.thunisoft.course.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 学员课时分账（D29）：一个学员 × 一门课程 = 一个课时包 */
@Data
public class StudentCourseHours {
    private Long id;
    private Long studentId;
    private Long courseTypeId;
    /** 该课程累计充值（会计口径，调账增加才变，扣课时不动；退费会冲减，D34） */
    private BigDecimal totalHours;
    /** 该课程剩余课时，允许为负 */
    private BigDecimal remainHours;
    /** 该课程累计充值金额（元）；加权平均单价 = totalAmount / totalHours（D31） */
    private BigDecimal totalAmount;
    /** 课时包到期日（D32）：NULL = 永久有效；到期后不可扣课时，但仍可退费 */
    private LocalDate expireDate;
    /** 最近一次充值购买的有效期月数（D32）：NULL = 永久 */
    private Integer validMonths;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
