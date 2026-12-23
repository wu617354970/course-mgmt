package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.LeaveCreateReq;
import com.thunisoft.course.dto.LeaveView;
import com.thunisoft.course.entity.Attendance;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.Lesson;
import com.thunisoft.course.entity.LeaveRequest;
import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.mapper.AttendanceMapper;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.LessonMapper;
import com.thunisoft.course.mapper.LeaveRequestMapper;
import com.thunisoft.course.mapper.OperationLogMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class LeaveService {

    @Autowired
    private LeaveRequestMapper leaveRequestMapper;
    @Autowired
    private LessonMapper lessonMapper;
    @Autowired
    private AttendanceMapper attendanceMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private PermissionService permissionService;
    @Autowired
    private MakeupCreditService makeupCreditService;
    @Autowired
    private CourseHoursService courseHoursService;
    @Autowired
    private HourLedgerMapper ledgerMapper;

    /** 学员提交请假（D09 防重）。点名后仍允许补请假，审批通过时再冲正课时。 */
    @Transactional(rollbackFor = Exception.class)
    public LeaveView submit(LeaveCreateReq req) {
        CurrentUser user = UserContext.require();
        if (!user.isStudent()) {
            throw BizException.forbidden("FORBIDDEN", "只有学员可以提交请假");
        }
        Long studentId = user.getStudentId();
        LocalDate start;
        LocalDate end;
        Long clazzId = req.getClazzId();

        if (req.getLessonId() != null) {
            Lesson lesson = lessonMapper.findById(req.getLessonId());
            if (lesson == null) {
                throw BizException.badRequest("LESSON_NOT_FOUND", "课次不存在");
            }
            if ("CANCELLED".equals(lesson.getStatus())) {
                throw BizException.conflict("LESSON_CANCELLED", "课次已取消，无需请假");
            }
            requireOnRoster(studentId, lesson);
            start = req.getStartDate() != null ? req.getStartDate() : lesson.getLessonDate();
            end = req.getEndDate() != null ? req.getEndDate() : lesson.getLessonDate();
            clazzId = clazzId != null ? clazzId : lesson.getClazzId();
        } else {
            start = req.getStartDate();
            end = req.getEndDate();
            if (start == null || end == null) {
                throw BizException.badRequest("INVALID_DATE_RANGE", "范围请假必须提供起止日期");
            }
            if (end.isBefore(start)) {
                throw BizException.badRequest("INVALID_DATE_RANGE", "结束日期不能早于开始日期");
            }
            if (clazzId == null) {
                throw BizException.badRequest("CLAZZ_REQUIRED", "范围请假必须选择班级");
            }
            if (!permissionService.studentClazzIds(studentId).contains(clazzId)) {
                throw BizException.badRequest("NOT_IN_ROSTER", "你不在该班级，无法请假");
            }
            List<Lesson> rangeLessons = lessonMapper.listForStudentRange(studentId, clazzId, start, end);
            if (rangeLessons == null || rangeLessons.isEmpty()) {
                throw BizException.badRequest("NO_LESSON_IN_RANGE", "所选日期区间内没有该班应上课次，无法请假");
            }
        }

        long dup = leaveRequestMapper.countOverlapping(studentId, req.getLessonId(), start, end, null);
        if (dup > 0) {
            throw BizException.conflict("LEAVE_DUPLICATED", "您在该课次/日期区间已有待审批或已通过的请假");
        }

        LeaveRequest lr = new LeaveRequest();
        lr.setStudentId(studentId);
        lr.setClazzId(clazzId);
        lr.setLessonId(req.getLessonId());
        lr.setStartDate(start);
        lr.setEndDate(end);
        lr.setReason(req.getReason());
        leaveRequestMapper.insert(lr);
        return leaveRequestMapper.findViewById(lr.getId());
    }

    public PageResult<LeaveView> list(String status, int offset, int limit) {
        CurrentUser user = UserContext.require();
        Long studentId = null;
        Long teacherId = null;
        if (user.isStudent()) {
            studentId = user.getStudentId();
        } else if (user.isTeacher()) {
            if (user.getTeacherId() == null) {
                throw BizException.forbidden("FORBIDDEN", "老师账号未绑定授课身份");
            }
            teacherId = user.getTeacherId();
        } else if (!user.isAdmin()) {
            throw BizException.forbidden("FORBIDDEN", "无权查看请假列表");
        }
        List<LeaveView> data = leaveRequestMapper.list(studentId, teacherId, status, offset, limit);
        long total = leaveRequestMapper.count(studentId, teacherId, status);
        return PageResult.of(offset, limit, total, data);
    }

    @Transactional(rollbackFor = Exception.class)
    public LeaveView approve(Long id, String remark) {
        return review(id, "APPROVED", remark);
    }

    @Transactional(rollbackFor = Exception.class)
    public LeaveView reject(Long id, String remark) {
        return review(id, "REJECTED", remark);
    }

    /**
     * 审批 / 改判（D07 + D15）：
     * - PENDING：被排课老师或管理员可审，乐观条件更新，0 行 -> 409
     * - 非 PENDING：仅 ADMIN 改判，改动记 operation_log
     */
    private LeaveView review(Long id, String target, String remark) {
        CurrentUser user = UserContext.require();
        LeaveRequest lr = leaveRequestMapper.findById(id);
        if (lr == null) {
            throw BizException.notFound("LEAVE_NOT_FOUND", "请假单不存在");
        }
        String from = lr.getStatus();
        boolean isOverride = !"PENDING".equals(from);
        if (isOverride && !user.isAdmin()) {
            throw BizException.conflict("LEAVE_ALREADY_HANDLED", "该请假已被处理");
        }
        if (!user.isAdmin()
                && (!user.isTeacher()
                || !permissionService.teacherCanReviewLeave(user.getTeacherId(), lr))) {
            throw BizException.forbidden("FORBIDDEN", "只能审批本人排课课次的请假");
        }
        if (from.equals(target)) {
            throw BizException.conflict("LEAVE_ALREADY_HANDLED", "该请假已是目标状态");
        }

        int rows = leaveRequestMapper.updateStatus(id, from, target, user.getUserId(), remark);
        if (rows == 0) {
            throw BizException.conflict("LEAVE_ALREADY_HANDLED", "该请假状态已变更，请刷新后重试");
        }

        if ("APPROVED".equals(target)) {
            applyLeave(lr, user);
        } else {
            clearLeave(lr, user);
        }

        if (isOverride) {
            OperationLog log = new OperationLog();
            log.setUserId(user.getUserId());
            log.setAction("LEAVE_OVERRIDE");
            log.setTargetType("LEAVE_REQUEST");
            log.setTargetId(id);
            log.setDetail("改判 " + from + " -> " + target + (remark == null ? "" : ("，意见：" + remark)));
            operationLogMapper.insert(log);
        }
        return leaveRequestMapper.findViewById(id);
    }

    private List<Lesson> affectedLessons(LeaveRequest lr) {
        List<Lesson> list = new ArrayList<>();
        if (lr.getLessonId() != null) {
            Lesson l = lessonMapper.findById(lr.getLessonId());
            if (l != null) {
                list.add(l);
            }
        } else {
            list.addAll(lessonMapper.listForStudentRange(
                    lr.getStudentId(), lr.getClazzId(), lr.getStartDate(), lr.getEndDate()));
        }
        return list;
    }

    /** 通过：写/更新考勤为 LEAVE；若此前已到课则先冲正课时；同时生成待补课时凭证（D33） */
    private void applyLeave(LeaveRequest lr, CurrentUser user) {
        for (Lesson l : affectedLessons(lr)) {
            if ("CANCELLED".equals(l.getStatus())) {
                continue;
            }
            if (!permissionService.isStudentOnLesson(lr.getStudentId(), l)) {
                continue;
            }
            Attendance a = attendanceMapper.findByLessonAndStudent(l.getId(), lr.getStudentId());
            if (a == null) {
                Attendance na = new Attendance();
                na.setLessonId(l.getId());
                na.setStudentId(lr.getStudentId());
                na.setStatus("LEAVE");
                na.setMarkedBy(user.getUserId());
                na.setMarkedAt(LocalDateTime.now());
                attendanceMapper.insert(na);
            } else if ("PRESENT".equals(a.getStatus())) {
                // 点名后补请假：先把已扣课时加回，再改成请假
                reversePresentForLeave(l, a, user);
            } else if (!"LEAVE".equals(a.getStatus())) {
                attendanceMapper.updateStatus(a.getId(), "LEAVE", user.getUserId(), LocalDateTime.now());
            }
            // D33：这一节课不能白白消失，挂一张可核销的待补课时（幂等）
            makeupCreditService.generateForLesson(lr.getStudentId(), lr.getId(), l);
        }
    }

    /**
     * 驳回/改判为驳回：删除本请假写入的 LEAVE 记录（无扣减流水的才删），绝不造 ABSENT（D15）
     */
    private void clearLeave(LeaveRequest lr, CurrentUser user) {
        for (Lesson l : affectedLessons(lr)) {
            Attendance a = attendanceMapper.findByLessonAndStudent(l.getId(), lr.getStudentId());
            // D33：请假没成立，该课次的待补课时凭证一律作废（已核销的不动，另行审计）
            makeupCreditService.voidForLesson(lr.getStudentId(), l.getId(), "请假被驳回，凭证作废");
            if (a == null || !"LEAVE".equals(a.getStatus())) {
                continue;
            }
            long leaveReversal = ledgerMapper.countLeaveReversal(l.getId(), lr.getStudentId());
            if (leaveReversal > 0) {
                // 补请假曾把到课改成请假并冲正，驳回后恢复到课并重新扣课时
                restorePresentAfterLeaveReject(l, a, user);
                continue;
            }
            long consumed = attendanceMapper.countConsumeLedger(l.getId(), lr.getStudentId());
            if (consumed == 0) {
                attendanceMapper.deleteById(a.getId());
            }
        }
    }

    /** 单课次请假前确认学员当时确实应上这节课 */
    private void requireOnRoster(Long studentId, Lesson lesson) {
        if (!permissionService.isStudentOnLesson(studentId, lesson)) {
            throw BizException.badRequest("NOT_IN_ROSTER", "你不在该课次的应到名单内，无法请假");
        }
    }

    /** 已到课补请假：冲正课时并改考勤为 LEAVE */
    private void reversePresentForLeave(Lesson lesson, Attendance attendance, CurrentUser user) {
        Attendance locked = attendanceMapper.findByIdForUpdate(attendance.getId());
        if (locked == null || !"PRESENT".equals(locked.getStatus())) {
            throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
        }
        if (attendanceMapper.updateStatusIfCurrent(locked.getId(), "LEAVE", "PRESENT",
                user.getUserId(), LocalDateTime.now()) != 1) {
            throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
        }
        long consumed = attendanceMapper.countConsumeLedger(lesson.getId(), attendance.getStudentId());
        if (consumed <= 0) {
            return;
        }
        BigDecimal after = courseHoursService.applyDelta(
                attendance.getStudentId(), lesson.getCourseTypeId(), lesson.getDeductHours(), false);
        HourLedger ledger = new HourLedger();
        ledger.setStudentId(attendance.getStudentId());
        ledger.setCourseTypeId(lesson.getCourseTypeId());
        ledger.setChangeHours(lesson.getDeductHours());
        ledger.setBalanceAfter(after);
        ledger.setType("REVERSAL");
        ledger.setLessonId(lesson.getId());
        ledger.setAttendanceId(attendance.getId());
        ledger.setRemark("补请假冲正-课次#" + lesson.getId() + " 学员#" + attendance.getStudentId());
        ledger.setOperatorId(user.getUserId());
        ledgerMapper.insert(ledger);
    }

    /** 补请假被驳回：改回到课并重新扣课时 */
    private void restorePresentAfterLeaveReject(Lesson lesson, Attendance attendance, CurrentUser user) {
        if (attendanceMapper.updateStatusIfCurrent(attendance.getId(), "PRESENT", "LEAVE",
                user.getUserId(), LocalDateTime.now()) != 1) {
            throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
        }
        courseHoursService.assertUsable(attendance.getStudentId(), lesson.getCourseTypeId());
        BigDecimal after = courseHoursService.applyDelta(
                attendance.getStudentId(), lesson.getCourseTypeId(), lesson.getDeductHours().negate(), false);
        HourLedger ledger = new HourLedger();
        ledger.setStudentId(attendance.getStudentId());
        ledger.setCourseTypeId(lesson.getCourseTypeId());
        ledger.setChangeHours(lesson.getDeductHours().negate());
        ledger.setBalanceAfter(after);
        ledger.setType("CONSUME");
        ledger.setLessonId(lesson.getId());
        ledger.setAttendanceId(attendance.getId());
        ledger.setRemark("补请假驳回重新扣课时-课次#" + lesson.getId());
        ledger.setOperatorId(user.getUserId());
        ledgerMapper.insert(ledger);
    }
}
