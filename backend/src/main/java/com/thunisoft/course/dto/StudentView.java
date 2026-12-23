package com.thunisoft.course.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 学员列表 / 详情的返回体：汇总字段 + 分课程课时包（D29） */
@Data
public class StudentView {
    private Long id;
    private String name;
    private String phone;
    private String status;
    /** 汇总：所有课程累计充值 */
    private BigDecimal totalHours;
    /** 汇总：所有课程剩余 */
    private BigDecimal remainHours;
    /** 紧凑摘要「数学小班 19 · 英语一对一 1」，无包时为「」 */
    private String hoursSummary;
    private List<CourseHoursView> packages = new ArrayList<>();
    private LocalDateTime createdAt;
}
