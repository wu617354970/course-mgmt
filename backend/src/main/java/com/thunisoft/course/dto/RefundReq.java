package com.thunisoft.course.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/** 退费申请（D34）：只落单，不动账 */
@Data
public class RefundReq {
    @NotNull(message = "课程不能为空")
    private Long courseTypeId;
    @NotNull(message = "退费课时不能为空")
    private BigDecimal hours;
    @NotBlank(message = "退费原因必填")
    private String reason;
}
