package com.thunisoft.course.controller;

import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.RefundApproveReq;
import com.thunisoft.course.dto.RefundView;
import com.thunisoft.course.dto.RemarkReq;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.service.RefundService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 退费单（D34）：列表 + 审批 / 驳回。
 * 发起申请的入口在 StudentController（/students/{id}/actions/refund），
 * 因为退费天然是「针对某个学员的某门课」。
 */
@RestController
@RequestMapping("/api/v1/refunds")
public class RefundController {

    @Autowired
    private RefundService refundService;

    @GetMapping
    public PageResult<RefundView> list(@RequestParam(required = false) Long studentId,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(defaultValue = "0") int offset,
                                       @RequestParam(defaultValue = "20") int limit) {
        return refundService.list(studentId, status, offset, limit);
    }

    /** 审批通过：必须再输一次登录密码（金额动作的二次确认） */
    @PostMapping("/{id}/actions/approve")
    @RequireRole({"ADMIN"})
    public RefundView approve(@PathVariable Long id, @Valid @RequestBody RefundApproveReq req) {
        return refundService.approve(id, req);
    }

    @PostMapping("/{id}/actions/reject")
    @RequireRole({"ADMIN"})
    public RefundView reject(@PathVariable Long id, @RequestBody(required = false) RemarkReq req) {
        return refundService.reject(id, req == null ? null : req.getRemark());
    }
}
