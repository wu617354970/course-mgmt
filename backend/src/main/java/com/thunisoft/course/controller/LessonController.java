package com.thunisoft.course.controller;

import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.AttendanceReq;
import com.thunisoft.course.dto.BatchCreateLessonReq;
import com.thunisoft.course.dto.LessonView;
import com.thunisoft.course.dto.PatchLessonReq;
import com.thunisoft.course.dto.RosterRow;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.security.UserContext;
import com.thunisoft.course.service.AttendanceService;
import com.thunisoft.course.service.LessonService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class LessonController {

    @Autowired
    private LessonService lessonService;
    @Autowired
    private AttendanceService attendanceService;

    @GetMapping("/lessons")
    public PageResult<LessonView> list(
            @RequestParam(required = false) Long clazzId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long courseTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String company,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "20") int limit) {
        return lessonService.list(UserContext.require(), clazzId, teacherId, studentId, courseTypeId, from, to, status,
                company, offset, Math.min(limit, 200));
    }

    /** 老师/学员「我的课表」 */
    @GetMapping("/my/lessons")
    public PageResult<LessonView> myLessons(
            @RequestParam(required = false) Long clazzId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long courseTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "20") int limit) {
        CurrentUser u = UserContext.require();
        return lessonService.list(u, clazzId, teacherId, null, courseTypeId, from, to, status, offset, Math.min(limit, 200));
    }

    @GetMapping("/lessons/{id}")
    public LessonView get(@PathVariable Long id) {
        return lessonService.getVisibleView(id, UserContext.require());
    }

    @PostMapping("/lessons/actions/batch_create")
    @RequireRole({"ADMIN"})
    public List<LessonView> batchCreate(@Valid @RequestBody BatchCreateLessonReq req) {
        return lessonService.batchCreate(req);
    }

    @PatchMapping("/lessons/{id}")
    @RequireRole({"ADMIN"})
    public LessonView patch(@PathVariable Long id, @RequestBody PatchLessonReq req) {
        return lessonService.patch(id, req, UserContext.require());
    }

    /** 排错或录错的课次可直接删除，已扣课时会先加回 */
    @DeleteMapping("/lessons/{id}")
    @RequireRole({"ADMIN"})
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        lessonService.delete(id, UserContext.require());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/lessons/{id}/roster")
    public List<RosterRow> roster(@PathVariable Long id) {
        return lessonService.roster(id, UserContext.require());
    }

    @PostMapping("/lessons/{id}/attendance")
    @RequireRole({"ADMIN", "TEACHER"})
    public Map<String, Object> attendance(@PathVariable Long id, @Valid @RequestBody AttendanceReq req) {
        return attendanceService.mark(id, req);
    }
}
