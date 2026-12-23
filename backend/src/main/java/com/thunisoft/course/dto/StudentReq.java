package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class StudentReq {
    @NotBlank(message = "姓名不能为空")
    private String name;
    private String phone;
    private String status;
}
