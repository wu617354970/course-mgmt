package com.thunisoft.course.controller;

import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.LeaveCreateReq;
import com.thunisoft.course.dto.LeaveReviewReq;
import com.thunisoft.course.dto.LeaveView;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.service.LeaveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/leave-requests")
public class LeaveController {

    @Autowired
    private LeaveService leaveService;

    @GetMapping
    public PageResult<LeaveView> list(@RequestParam(required = false) String status,
                                      @RequestParam(defaultValue = "0") int offset,
                                      @RequestParam(defaultValue = "20") int limit) {
        return leaveService.list(status, offset, Math.min(limit, 200));
    }

    @PostMapping
    @RequireRole({"STUDENT"})
    public LeaveView submit(@Valid @RequestBody LeaveCreateReq req) {
        return leaveService.submit(req);
    }

    @PostMapping("/{id}/actions/approve")
    @RequireRole({"ADMIN", "TEACHER"})
    public LeaveView approve(@PathVariable Long id, @RequestBody(required = false) LeaveReviewReq req) {
        return leaveService.approve(id, req == null ? null : req.getRemark());
    }

    @PostMapping("/{id}/actions/reject")
    @RequireRole({"ADMIN", "TEACHER"})
    public LeaveView reject(@PathVariable Long id, @RequestBody(required = false) LeaveReviewReq req) {
        return leaveService.reject(id, req == null ? null : req.getRemark());
    }
}
