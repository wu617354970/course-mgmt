package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class ClazzReq {
    @NotBlank(message = "班级名称不能为空")
    private String name;
    @NotNull(message = "上课类型不能为空")
    private Long courseTypeId;
    @NotNull(message = "授课老师不能为空")
    private Long teacherId;
    /** 非空则覆盖类型默认扣课时 */
    private BigDecimal deductHours;
    private String status;
}
