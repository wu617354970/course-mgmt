package com.thunisoft.course.dto;


import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 充课时 / 调账共用：hours 为正表示增加，调账时可为负；courseTypeId 指定充哪个课程包（D29） */
@Data
public class HoursReq {
    @NotNull(message = "课程不能为空")
    private Long courseTypeId;
    /** 充值单价（元/课时）：不传则取课程挂牌单价（D31） */
    private BigDecimal unitPrice;
    @NotNull(message = "课时数不能为空")
    private BigDecimal hours;
    /** 本次购买的有效期月数（D32）：不传 = 12 个月；传 0 = 永久有效；仅充值时生效 */
    private Integer validMonths;
    private String remark;
    /** 缴费时间：不传则取当前时间；补录历史缴费时可指定过去的时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime paidAt;
}
