package com.thunisoft.course.controller;

import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.CourseTypeReq;
import com.thunisoft.course.entity.CourseType;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.service.CourseTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/course-types")
@RequireRole({"ADMIN"})
public class CourseTypeController {

    @Autowired
    private CourseTypeService courseTypeService;

    @GetMapping
    public PageResult<CourseType> list(@RequestParam(required = false) String q,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(defaultValue = "0") int offset,
                                       @RequestParam(defaultValue = "20") int limit) {
        return courseTypeService.list(q, status, offset, Math.min(limit, 200));
    }

    @GetMapping("/{id}")
    public CourseType get(@PathVariable Long id) {
        return courseTypeService.get(id);
    }

    @PostMapping
    public CourseType create(@Valid @RequestBody CourseTypeReq req) {
        return courseTypeService.create(req);
    }

    @PatchMapping("/{id}")
    public CourseType patch(@PathVariable Long id, @RequestBody CourseTypeReq req) {
        return courseTypeService.patch(id, req);
    }
}
