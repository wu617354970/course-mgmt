package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class TeacherReq {
    @NotBlank(message = "姓名不能为空")
    private String name;
    private String phone;
    @NotBlank(message = "所属公司不能为空")
    private String company;
    private String status;
}
