package com.thunisoft.course.controller;

import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.ClazzReq;
import com.thunisoft.course.dto.ClazzStudentView;
import com.thunisoft.course.dto.JoinClazzReq;
import com.thunisoft.course.dto.UpdateJoinedAtReq;
import com.thunisoft.course.entity.Clazz;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.security.UserContext;
import com.thunisoft.course.service.ClazzService;
import com.thunisoft.course.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/v1/classes")
public class ClazzController {

    @Autowired
    private ClazzService clazzService;
    @Autowired
    private PermissionService permissionService;

    @GetMapping
    public PageResult<Clazz> list(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) String status,
                                  @RequestParam(defaultValue = "0") int offset,
                                  @RequestParam(defaultValue = "20") int limit) {
        return clazzService.list(q, status, offset, Math.min(limit, 200), UserContext.require());
    }

    @GetMapping("/{id}")
    public Clazz get(@PathVariable Long id) {
        permissionService.requireClazzVisible(UserContext.require(), id);
        return clazzService.get(id);
    }

    @PostMapping
    @RequireRole({"ADMIN"})
    public Clazz create(@Valid @RequestBody ClazzReq req) {
        return clazzService.create(req);
    }

    @PatchMapping("/{id}")
    @RequireRole({"ADMIN"})
    public Clazz patch(@PathVariable Long id, @RequestBody ClazzReq req) {
        return clazzService.patch(id, req);
    }

    @GetMapping("/{id}/students")
    public List<ClazzStudentView> roster(@PathVariable Long id) {
        permissionService.requireClazzRosterVisible(UserContext.require(), id);
        return clazzService.roster(id);
    }

    @PostMapping("/{id}/students")
    @RequireRole({"ADMIN"})
    public ClazzStudentView join(@PathVariable Long id, @Valid @RequestBody JoinClazzReq req) {
        return clazzService.join(id, req);
    }

    @PatchMapping("/{id}/students/{studentId}/joined-at")
    @RequireRole({"ADMIN"})
    public ClazzStudentView updateJoinedAt(@PathVariable Long id,
                                           @PathVariable Long studentId,
                                           @Valid @RequestBody UpdateJoinedAtReq req) {
        return clazzService.updateJoinedAt(id, studentId, req.getJoinedAt());
    }

    @DeleteMapping("/{id}/students/{studentId}")
    @RequireRole({"ADMIN"})
    public ResponseEntity<Void> leave(@PathVariable Long id, @PathVariable Long studentId) {
        clazzService.leave(id, studentId);
        return ResponseEntity.noContent().build();
    }
}
