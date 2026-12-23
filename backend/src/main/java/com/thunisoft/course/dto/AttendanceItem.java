package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class AttendanceItem {
    @NotNull(message = "studentId 不能为空")
    private Long studentId;
    @NotBlank(message = "考勤状态不能为空")
    private String status;
}
