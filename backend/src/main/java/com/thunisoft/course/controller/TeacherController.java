package com.thunisoft.course.controller;

import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.CreateAccountReq;
import com.thunisoft.course.dto.TeacherReq;
import com.thunisoft.course.entity.Teacher;
import com.thunisoft.course.entity.User;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.security.UserContext;
import com.thunisoft.course.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/teachers")
public class TeacherController {

    @Autowired
    private TeacherService teacherService;

    @GetMapping
    @RequireRole({"ADMIN"})
    public PageResult<Teacher> list(@RequestParam(required = false) String q,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(defaultValue = "0") int offset,
                                    @RequestParam(defaultValue = "20") int limit) {
        return teacherService.list(q, status, offset, Math.min(limit, 200));
    }

    @GetMapping("/{id}")
    @RequireRole({"ADMIN", "TEACHER"})
    public Teacher get(@PathVariable Long id) {
        CurrentUser u = UserContext.require();
        if (u.isTeacher() && !id.equals(u.getTeacherId())) {
            throw BizException.forbidden("FORBIDDEN", "只能查看本人档案");
        }
        return teacherService.get(id);
    }

    @PostMapping
    @RequireRole({"ADMIN"})
    public Teacher create(@Valid @RequestBody TeacherReq req) {
        return teacherService.create(req);
    }

    @PatchMapping("/{id}")
    @RequireRole({"ADMIN"})
    public Teacher patch(@PathVariable Long id, @RequestBody TeacherReq req) {
        return teacherService.patch(id, req);
    }

    @PostMapping("/{id}/actions/create-account")
    @RequireRole({"ADMIN"})
    public User createAccount(@PathVariable Long id, @Valid @RequestBody CreateAccountReq req) {
        return teacherService.createAccount(id, req);
    }
}
