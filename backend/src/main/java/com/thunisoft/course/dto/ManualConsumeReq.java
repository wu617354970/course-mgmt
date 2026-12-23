package com.thunisoft.course.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** 手工课消登记（补课 / 临时课 / 事后补录），仅管理员 */
@Data
public class ManualConsumeReq {
    @NotNull(message = "班级不能为空")
    private Long clazzId;
    @NotNull(message = "上课日期不能为空")
    private LocalDate lessonDate;
    /** 不传默认 09:00:00 */
    private LocalTime startTime;
    /** 不传默认 10:00:00 */
    private LocalTime endTime;
    /** 不传则取班级扣课时，再退回上课类型默认值 */
    private BigDecimal deductHours;
    /** 不传则用班级默认老师 */
    private Long teacherId;
    /**
     * 用哪张补课凭证核销（D33）：传了就不再扣课时余额，凭证置 USED。
     * 语义 = 「补上之前请假落下的那节课」，不额外消耗课时。
     */
    private Long makeupCreditId;
    private String remark;
}
