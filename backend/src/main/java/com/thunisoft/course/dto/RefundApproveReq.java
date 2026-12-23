package com.thunisoft.course.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/** 退费审批（D34）：必须二次校验当前操作人的登录密码，防止「自己点一下钱就出去了」 */
@Data
public class RefundApproveReq {
    @NotBlank(message = "请再次输入登录密码以确认退费")
    private String confirmPassword;
    private String remark;
}
