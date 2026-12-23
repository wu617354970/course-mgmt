package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class CreateAccountReq {
    @NotBlank(message = "登录名不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_]{3,64}$", message = "登录名只能是 3~64 位字母/数字/下划线")
    private String username;

    @NotBlank(message = "初始密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 6~64 之间")
    private String password;
}
