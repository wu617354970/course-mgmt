package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class CourseTypeReq {
    @NotBlank(message = "名称不能为空")
    private String name;
    @NotNull(message = "扣课时不能为空")
    @DecimalMin(value = "0.0", message = "扣课时不能为负")
    private BigDecimal deductHours;
    /** 课时单价（元/课时）；不传则视为 0（赠送/不收费） */
    @DecimalMin(value = "0.0", message = "单价不能为负")
    private BigDecimal unitPrice;
    private String remark;
    private String status;
}
