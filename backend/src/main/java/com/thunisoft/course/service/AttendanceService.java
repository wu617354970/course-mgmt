package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.AttendanceItem;
import com.thunisoft.course.dto.AttendanceReq;
import com.thunisoft.course.dto.AttendanceResultRow;
import com.thunisoft.course.dto.MakeupCreditView;
import com.thunisoft.course.entity.Attendance;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.Lesson;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.mapper.AttendanceMapper;
import com.thunisoft.course.mapper.ClazzStudentMapper;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.LessonMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 点名与课消（唯一扣课时入口）
 * 关键约束：整批单事务（D12）/ 幂等（D13）/ LEAVE→PRESENT 仅 ADMIN（D14）/ 冲正写 REVERSAL（D04）
 */
@Service
public class AttendanceService {

    private static final Set<String> VALID = new HashSet<>(Arrays.asList("PRESENT", "ABSENT", "LEAVE"));

    @Autowired
    private LessonMapper lessonMapper;
    @Autowired
    private AttendanceMapper attendanceMapper;
    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private ClazzStudentMapper clazzStudentMapper;
    @Autowired
    private CourseHoursService courseHoursService;
    @Autowired
    private MakeupCreditService makeupCreditService;

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> mark(Long lessonId, AttendanceReq req) {
        CurrentUser user = UserContext.require();
        Lesson lesson = lessonMapper.findById(lessonId);
        if (lesson == null) {
            throw BizException.notFound("LESSON_NOT_FOUND", "课次不存在");
        }
        if ("CANCELLED".equals(lesson.getStatus())) {
            throw BizException.conflict("LESSON_CANCELLED", "课次已取消，不能点名");
        }
        if (user.isTeacher()) {
            if (lesson.getTeacherId() == null || !lesson.getTeacherId().equals(user.getTeacherId())) {
                throw BizException.forbidden("FORBIDDEN", "只能给自己授课的课次点名");
            }
        } else if (!user.isAdmin()) {
            throw BizException.forbidden("FORBIDDEN", "当前角色无点名权限");
        }

        List<Long> roster;
        if ("MANUAL".equals(lesson.getSource()) && lesson.getOwnerStudentId() != null) {
            roster = new ArrayList<>();
            roster.add(lesson.getOwnerStudentId());
        } else {
            LocalDateTime at = LocalDateTime.of(lesson.getLessonDate(), lesson.getStartTime());
            roster = clazzStudentMapper.listStudentIdsAtTime(lesson.getClazzId(), at);
        }
        if (roster.isEmpty()) {
            throw BizException.badRequest("NO_ROSTER", "该课次没有应到学员（班级无在班学员）");
        }

        // 整批预校验：任一非法项 -> 400 整批回滚（D12）
        List<Object> details = new ArrayList<>();
        for (AttendanceItem it : req.getItems()) {
            String st = it.getStatus() == null ? null : it.getStatus().toUpperCase();
            Attendance existPreview = it.getStudentId() == null ? null
                    : attendanceMapper.findByLessonAndStudent(lessonId, it.getStudentId());
            String oldPreview = existPreview == null ? null : existPreview.getStatus();
            boolean keepLeave = "LEAVE".equals(st) && "LEAVE".equals(oldPreview);
            if (st == null || (!VALID.contains(st) && !keepLeave) || ("LEAVE".equals(st) && !keepLeave)) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("studentId", it.getStudentId());
                d.put("reason", "点名只能选到课或缺勤；请假须先有已通过的请假单");
                details.add(d);
            }
            if (it.getStudentId() == null || !roster.contains(it.getStudentId())) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("studentId", it.getStudentId());
                d.put("reason", "该学员不在本次应到名单内");
                details.add(d);
            }
        }
        if (!details.isEmpty()) {
            throw new BizException("ATTENDANCE_INVALID", HttpStatus.BAD_REQUEST, "点名数据非法", details);
        }

        List<AttendanceResultRow> results = new ArrayList<>();
        List<Object> warnings = new ArrayList<>();

        for (AttendanceItem it : req.getItems()) {
            Long sid = it.getStudentId();
            String target = it.getStatus().toUpperCase();
            Attendance exist = attendanceMapper.findByLessonAndStudent(lessonId, sid);
            String old = exist == null ? null : exist.getStatus();
            AttendanceResultRow row = new AttendanceResultRow();
            row.setStudentId(sid);
            row.setStatus(target);
            row.setDeductHours(BigDecimal.ZERO);
            row.setChanged(false);

            if (target.equals(old)) {
                // 幂等：同状态重复提交，不产生任何副作用（D13）
                row.setRemainHoursAfter(courseHoursService.remain(sid, lesson.getCourseTypeId()));
                results.add(row);
                continue;
            }

            if ("LEAVE".equals(target)) {
                row.setRemainHoursAfter(courseHoursService.remain(sid, lesson.getCourseTypeId()));
                results.add(row);
                continue;
            }

            if ("PRESENT".equals(target)) {
                if ("LEAVE".equals(old) && !user.isAdmin()) {
                    throw BizException.forbidden("FORBIDDEN_ATTENDANCE_OVERRIDE", "请假(LEAVE)改为到课仅管理员可操作");
                }
                MakeupCreditView sourceCredit = makeupCreditService.findBySource(sid, lessonId);
                if ("LEAVE".equals(old) && sourceCredit != null && "USED".equals(sourceCredit.getStatus())) {
                    throw BizException.conflict("MAKEUP_ALREADY_USED", "该课次补课凭证已核销，不能再改成到课");
                }
                Student s = studentMapper.findById(sid);
                if (s == null) {
                    throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在：" + sid);
                }
                if ("DISABLED".equals(s.getStatus())) {
                    throw BizException.conflict("STUDENT_DISABLED", "学员已停用，不能点名：" + s.getName());
                }
                // D32：过期的课时包不能再扣课时（余额为负可以，过期不行）
                courseHoursService.assertUsable(sid, lesson.getCourseTypeId());
                BigDecimal deduct = lesson.getDeductHours();
                Long attId;
                if (exist == null) {
                    Attendance a = new Attendance();
                    a.setLessonId(lessonId);
                    a.setStudentId(sid);
                    a.setStatus("PRESENT");
                    a.setMarkedBy(user.getUserId());
                    a.setMarkedAt(LocalDateTime.now());
                    attendanceMapper.insert(a);
                    attId = a.getId();
                } else {
                    if (attendanceMapper.updateStatusIfCurrent(exist.getId(), "PRESENT", old,
                            user.getUserId(), LocalDateTime.now()) != 1) {
                        throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
                    }
                    attId = exist.getId();
                }
                // 按课次所属课程扣对应课时包（D29）
                BigDecimal after = courseHoursService.applyDelta(
                        sid, lesson.getCourseTypeId(), deduct.negate(), false);
                if (after.compareTo(BigDecimal.ZERO) < 0) {
                    Map<String, Object> warn = new LinkedHashMap<>();
                    warn.put("studentId", sid);
                    warn.put("courseTypeId", lesson.getCourseTypeId());
                    warn.put("message", "该课程剩余课时不足");
                    warnings.add(warn);
                }
                if ("LEAVE".equals(old)) {
                    makeupCreditService.voidForLesson(sid, lessonId, "请假已改到课并扣课时，凭证作废");
                }
                HourLedger l = new HourLedger();
                l.setStudentId(sid);
                l.setCourseTypeId(lesson.getCourseTypeId());
                l.setChangeHours(deduct.negate());
                l.setBalanceAfter(after);
                l.setType("CONSUME");
                l.setLessonId(lessonId);
                l.setAttendanceId(attId);
                l.setRemark("到课扣课时-课次#" + lessonId);
                l.setOperatorId(user.getUserId());
                ledgerMapper.insert(l);

                row.setDeductHours(deduct);
                row.setRemainHoursAfter(after);
                row.setChanged(true);
            } else {
                // ABSENT
                if ("LEAVE".equals(old)) {
                    throw BizException.conflict("LEAVE_LOCKED", "已请假学员不能直接改缺勤，请先改判请假单");
                }
                if ("PRESENT".equals(old)) {
                    if (exist == null) {
                        throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
                    }
                    // 先抢占到课状态，成功后再冲正，避免并发加回两次
                    if (attendanceMapper.updateStatusIfCurrent(exist.getId(), target, "PRESENT",
                            user.getUserId(), LocalDateTime.now()) != 1) {
                        throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
                    }
                    BigDecimal after = courseHoursService.applyDelta(
                            sid, lesson.getCourseTypeId(), lesson.getDeductHours(), false);
                    row.setRemainHoursAfter(after);
                    row.setChanged(true);
                    HourLedger l = new HourLedger();
                    l.setStudentId(sid);
                    l.setCourseTypeId(lesson.getCourseTypeId());
                    l.setChangeHours(lesson.getDeductHours());
                    l.setBalanceAfter(after);
                    l.setType("REVERSAL");
                    l.setLessonId(lessonId);
                    l.setAttendanceId(exist.getId());
                    l.setRemark("改点名冲正-课次#" + lessonId + " 学员#" + sid);
                    l.setOperatorId(user.getUserId());
                    ledgerMapper.insert(l);
                } else {
                    if (exist == null) {
                        Attendance a = new Attendance();
                        a.setLessonId(lessonId);
                        a.setStudentId(sid);
                        a.setStatus(target);
                        a.setMarkedBy(user.getUserId());
                        a.setMarkedAt(LocalDateTime.now());
                        attendanceMapper.insert(a);
                    } else if (attendanceMapper.updateStatusIfCurrent(exist.getId(), target, old,
                            user.getUserId(), LocalDateTime.now()) != 1) {
                        throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
                    }
                    row.setChanged(true);
                }
            }
            results.add(row);
        }

        // 全部应到学员都有考勤 -> DONE（D23）
        int marked = attendanceMapper.countByLesson(lessonId);
        if (marked >= roster.size()) {
            lessonMapper.updateStatus(lessonId, "DONE");
        }
        Lesson latest = lessonMapper.findById(lessonId);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("lessonId", lessonId);
        res.put("lessonStatus", latest.getStatus());
        res.put("results", results);
        res.put("warning", warnings);
        return res;
    }
}
