package com.thunisoft.course.controller;

import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.CreateAccountReq;
import com.thunisoft.course.dto.CourseHoursView;
import com.thunisoft.course.dto.HoursReq;
import com.thunisoft.course.dto.PackageRowView;
import com.thunisoft.course.dto.StudentReq;
import com.thunisoft.course.dto.StudentView;
import com.thunisoft.course.dto.StudentCalendarView;
import com.thunisoft.course.dto.ManualConsumeReq;
import com.thunisoft.course.dto.MakeupCreditView;
import com.thunisoft.course.dto.RefundReq;
import com.thunisoft.course.dto.RefundView;
import com.thunisoft.course.dto.StudentClazzView;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.entity.User;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.security.UserContext;
import com.thunisoft.course.service.PermissionService;
import com.thunisoft.course.service.StudentCalendarService;
import com.thunisoft.course.service.ManualConsumeService;
import com.thunisoft.course.service.MakeupCreditService;
import com.thunisoft.course.service.RefundService;
import com.thunisoft.course.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    @Autowired
    private StudentService studentService;
    @Autowired
    private PermissionService permissionService;
    @Autowired
    private StudentCalendarService studentCalendarService;
    @Autowired
    private ManualConsumeService manualConsumeService;
    @Autowired
    private MakeupCreditService makeupCreditService;
    @Autowired
    private RefundService refundService;

    /** 学员当前在班的班级列表（手工课消选班用） */
    @GetMapping("/{id}/classes")
    public java.util.List<StudentClazzView> classes(@PathVariable Long id) {
        permissionService.requireStudentVisible(UserContext.require(), id);
        return manualConsumeService.classesOf(id);
    }

    /**
     * 手工课消登记（D28）：没排课也能登记一次上课并扣课时
     * 造临时课次 + 考勤 PRESENT + CONSUME 流水，日历/到课率/净消耗全部联动
     */
    @PostMapping("/{id}/actions/manual-consume")
    @RequireRole({"ADMIN"})
    public java.util.Map<String, Object> manualConsume(@PathVariable Long id,
                                                       @Valid @RequestBody ManualConsumeReq req) {
        return manualConsumeService.register(id, req);
    }

    /**
     * 待补课时凭证（D33）：请假落下的课在这里能看到，也能看到用掉/作废的
     */
    @GetMapping("/{id}/makeup-credits")
    public java.util.List<MakeupCreditView> makeupCredits(@PathVariable Long id,
                                                          @RequestParam(required = false) String status) {
        permissionService.requireStudentVisible(UserContext.require(), id);
        return makeupCreditService.list(id, status);
    }

    /**
     * 发起退费申请（D34）：只落单，不动账；真正出去钱要再走 /refunds/{id}/actions/approve
     */
    @PostMapping("/{id}/actions/refund")
    @RequireRole({"ADMIN"})
    public RefundView refund(@PathVariable Long id, @Valid @RequestBody RefundReq req) {
        return refundService.apply(id, req);
    }

    /**
     * 学员月度日历：档案 + 月度汇总 + 每日考勤明细
     * 权限：管理员看全部，老师看本班学员，学员看自己
     */
    @GetMapping("/{id}/calendar")
    public StudentCalendarView calendar(@PathVariable Long id,
                                       @RequestParam(required = false) String month) {
        return studentCalendarService.month(id, month);
    }

    /** 学员的课时包（按课程分账，D29）：充课时/调账弹窗与详情页使用 */
    @GetMapping("/{id}/course-hours")
    public java.util.List<CourseHoursView> courseHours(@PathVariable Long id) {
        permissionService.requireStudentVisible(UserContext.require(), id);
        return studentService.packages(id);
    }

    /** 学员列表（D31）：一个课时包一行，学员信息由前端纵向合并 */
    @GetMapping("/package-rows")
    public PageResult<PackageRowView> packageRows(@RequestParam(required = false) String q,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "0") int offset,
                                                 @RequestParam(defaultValue = "20") int limit) {
        return studentService.packageRows(q, status, offset, Math.min(limit, 200), UserContext.require());
    }

    @GetMapping
    public PageResult<StudentView> list(@RequestParam(required = false) String q,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(defaultValue = "0") int offset,
                                       @RequestParam(defaultValue = "20") int limit) {
        return studentService.list(q, status, offset, Math.min(limit, 200), UserContext.require());
    }

    @GetMapping("/{id}")
    public StudentView get(@PathVariable Long id) {
        permissionService.requireStudentVisible(UserContext.require(), id);
        return studentService.get(id);
    }

    @PostMapping
    @RequireRole({"ADMIN"})
    public Student create(@Valid @RequestBody StudentReq req) {
        return studentService.create(req);
    }

    /** D17：body 若出现 remainHours/totalHours 直接被 Jackson 忽略，这里额外显式拒绝 */
    @PatchMapping("/{id}")
    @RequireRole({"ADMIN"})
    public Student patch(@PathVariable Long id, @RequestBody java.util.Map<String, Object> body) {
        if (body.containsKey("remainHours") || body.containsKey("totalHours")) {
            throw com.thunisoft.course.common.BizException.badRequest("FIELD_NOT_ALLOWED",
                    "余额字段不允许直接修改，请使用充课时/调账接口");
        }
        StudentReq req = new StudentReq();
        req.setName(body.get("name") == null ? null : String.valueOf(body.get("name")));
        req.setPhone(body.get("phone") == null ? null : String.valueOf(body.get("phone")));
        req.setStatus(body.get("status") == null ? null : String.valueOf(body.get("status")));
        return studentService.patch(id, req);
    }

    @PostMapping("/{id}/actions/top_up")
    @RequireRole({"ADMIN"})
    public StudentView topUp(@PathVariable Long id, @Valid @RequestBody HoursReq req) {
        return studentService.topUp(id, req);
    }

    @PostMapping("/{id}/actions/adjust_hours")
    @RequireRole({"ADMIN"})
    public StudentView adjust(@PathVariable Long id, @Valid @RequestBody HoursReq req) {
        return studentService.adjust(id, req);
    }

    @PostMapping("/{id}/actions/create-account")
    @RequireRole({"ADMIN"})
    public User createAccount(@PathVariable Long id, @Valid @RequestBody CreateAccountReq req) {
        return studentService.createAccount(id, req);
    }
}
