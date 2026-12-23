package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDate;

@Data
public class LeaveCreateReq {
    /** 单课次请假时必填 */
    private Long lessonId;
    private Long clazzId;
    private LocalDate startDate;
    private LocalDate endDate;
    @NotBlank(message = "请假事由不能为空")
    @Size(max = 500, message = "事由最长 500 字")
    private String reason;
}
