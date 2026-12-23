package com.thunisoft.course.service;

import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.ManualConsumeReq;
import com.thunisoft.course.dto.MakeupCreditView;
import com.thunisoft.course.dto.StudentClazzView;
import com.thunisoft.course.entity.Attendance;
import com.thunisoft.course.entity.Clazz;
import com.thunisoft.course.entity.CourseType;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.Lesson;
import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.entity.Teacher;
import com.thunisoft.course.mapper.AttendanceMapper;
import com.thunisoft.course.mapper.ClazzMapper;
import com.thunisoft.course.mapper.ClazzStudentMapper;
import com.thunisoft.course.mapper.CourseTypeMapper;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.LessonMapper;
import com.thunisoft.course.mapper.OperationLogMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.mapper.TeacherMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 手工课消登记（D28）
 * 场景：补课 / 临时插课 / 老师忘点名后补录 —— 没排课也能登记一次上课并扣课时。
 * 实现：造一条临时课次(SCHEDULED) + 考勤(PRESENT) + CONSUME 流水，
 *      使日历、到课率、净消耗三份报表口径一致；total_hours 不变（只表累计充值）。
 */
@Service
public class ManualConsumeService {

    private static final LocalTime DEFAULT_START = LocalTime.of(9, 0);
    private static final LocalTime DEFAULT_END = LocalTime.of(10, 0);

    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private ClazzMapper clazzMapper;
    @Autowired
    private CourseTypeMapper courseTypeMapper;
    @Autowired
    private TeacherMapper teacherMapper;
    @Autowired
    private LessonMapper lessonMapper;
    @Autowired
    private AttendanceMapper attendanceMapper;
    @Autowired
    private ClazzStudentMapper clazzStudentMapper;
    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private CourseHoursService courseHoursService;
    @Autowired
    private MakeupCreditService makeupCreditService;

    /** 学员所在班级（在班中），供前端选班 */
    public List<StudentClazzView> classesOf(Long studentId) {
        Student s = studentMapper.findById(studentId);
        if (s == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        return clazzStudentMapper.listClazzByStudent(studentId);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(Long studentId, ManualConsumeReq req) {
        CurrentUser me = UserContext.require();
        Student student = studentMapper.findById(studentId);
        if (student == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        if ("DISABLED".equals(student.getStatus())) {
            throw BizException.conflict("STUDENT_DISABLED", "学员已停用，不能登记课消");
        }
        Clazz clazz = clazzMapper.findById(req.getClazzId());
        if (clazz == null) {
            throw BizException.badRequest("CLAZZ_NOT_FOUND", "班级不存在");
        }
        if ("DISABLED".equals(clazz.getStatus())) {
            throw BizException.badRequest("CLAZZ_DISABLED", "班级已停用，不能登记课消");
        }

        LocalTime start = req.getStartTime() == null ? DEFAULT_START : req.getStartTime();
        LocalTime end = req.getEndTime() == null ? DEFAULT_END : req.getEndTime();
        if (!start.isBefore(end)) {
            throw BizException.badRequest("INVALID_TIME_RANGE", "开始时间必须早于结束时间");
        }
        LocalDate date = req.getLessonDate();
        LocalDateTime at = LocalDateTime.of(date, start);

        // ① 必须在班：保证「应到名单 / 点名 / DONE 判定」三处口径一致
        List<Long> roster = clazzStudentMapper.listStudentIdsAtTime(clazz.getId(), at);
        if (!roster.contains(studentId)) {
            throw BizException.badRequest("NOT_IN_CLAZZ_AT_DATE",
                    "该学员在 " + date + " " + start + " 不在该班（可能未入班或已退班），请先入班或改选班级");
        }

        // ② 防重：同一班级 + 同一天 + 同一开始时间 + 同一学员，已登记过则拒绝
        long dup = attendanceMapper.countManualDuplicate(clazz.getId(), date, start, studentId);
        if (dup > 0) {
            throw BizException.conflict("DUPLICATE_CONSUME",
                    "该学员在此班级 " + date + " " + start + " 已登记过课消，请勿重复提交");
        }

        Long teacherId = req.getTeacherId() != null ? req.getTeacherId() : clazz.getTeacherId();
        Teacher teacher = teacherMapper.findById(teacherId);
        if (teacher == null) {
            throw BizException.badRequest("TEACHER_NOT_FOUND", "授课老师不存在");
        }

        // ③ 扣课时快照：请求 > 班级覆盖值 > 类型默认值
        BigDecimal deduct = req.getDeductHours();
        if (deduct == null) {
            deduct = clazz.getDeductHours();
        }
        if (deduct == null) {
            CourseType ct = courseTypeMapper.findById(clazz.getCourseTypeId());
            if (ct == null) {
                throw BizException.badRequest("COURSE_TYPE_NOT_FOUND", "上课类型不存在");
            }
            deduct = ct.getDeductHours();
        }
        if (deduct.compareTo(BigDecimal.ZERO) < 0) {
            throw BizException.badRequest("INVALID_HOURS", "扣课时不能为负");
        }

        // ④ 造临时课次（不做老师时间冲突校验：补录允许与既有课次重叠）
        Lesson lesson = new Lesson();
        lesson.setClazzId(clazz.getId());
        lesson.setTeacherId(teacherId);
        lesson.setCourseTypeId(clazz.getCourseTypeId());
        lesson.setLessonDate(date);
        lesson.setStartTime(start);
        lesson.setEndTime(end);
        lesson.setDeductHours(deduct);
        lesson.setStatus("SCHEDULED");
        // 个人补课/补录：不进入同班其他学员应到名单
        lesson.setSource("MANUAL");
        lesson.setOwnerStudentId(studentId);
        lessonMapper.insert(lesson);

        // ⑤ 考勤 PRESENT
        Attendance att = new Attendance();
        att.setLessonId(lesson.getId());
        att.setStudentId(studentId);
        att.setStatus("PRESENT");
        att.setMarkedBy(me.getUserId());
        att.setMarkedAt(LocalDateTime.now());
        attendanceMapper.insert(att);

        // ⑥ 扣课时：D33 用补课凭证核销时不扣余额；D32 其余情况先校验课时包未过期
        boolean byMakeup = req.getMakeupCreditId() != null;
        BigDecimal after;
        if (byMakeup) {
            MakeupCreditView mc = makeupCreditService.find(req.getMakeupCreditId());
            if (mc == null) {
                throw BizException.badRequest("MAKEUP_NOT_FOUND", "补课凭证不存在");
            }
            if (!clazz.getCourseTypeId().equals(mc.getCourseTypeId())) {
                throw BizException.badRequest("MAKEUP_COURSE_MISMATCH",
                        "该补课凭证属于「" + mc.getCourseTypeName() + "」，与班级所属课程不一致");
            }
            // 过期课包不能靠凭证绕开；课时必须与凭证完全相等
            courseHoursService.assertUsable(studentId, clazz.getCourseTypeId());
            makeupCreditService.consume(studentId, req.getMakeupCreditId(), lesson.getId(),
                    clazz.getCourseTypeId(), deduct);
            after = courseHoursService.remain(studentId, clazz.getCourseTypeId());
        } else {
            courseHoursService.assertUsable(studentId, clazz.getCourseTypeId());
            after = courseHoursService.applyDelta(
                    studentId, clazz.getCourseTypeId(), deduct.negate(), false);
        }

        // ⑦ CONSUME 流水（用凭证补课不扣余额，故不写课时流水，只留审计日志）
        String remark = (req.getRemark() == null || req.getRemark().trim().isEmpty())
                ? "手工登记课消" : ("手工登记课消：" + req.getRemark().trim());
        if (!byMakeup) {
            HourLedger l = new HourLedger();
            l.setStudentId(studentId);
            l.setCourseTypeId(clazz.getCourseTypeId());
            l.setChangeHours(deduct.negate());
            l.setBalanceAfter(after);
            l.setType("CONSUME");
            l.setLessonId(lesson.getId());
            l.setAttendanceId(att.getId());
            l.setRemark(remark);
            l.setOperatorId(me.getUserId());
            ledgerMapper.insert(l);
        }

        // ⑧ 审计日志
        OperationLog log = new OperationLog();
        log.setUserId(me.getUserId());
        log.setAction("MANUAL_CONSUME");
        log.setTargetType("LESSON");
        log.setTargetId(lesson.getId());
        log.setDetail("手工登记课消：学员#" + studentId + "(" + student.getName() + ") "
                + clazz.getName() + " " + date + " " + start + "-" + end
                + (byMakeup
                   ? " 用补课凭证#" + req.getMakeupCreditId() + " 核销（不扣余额），余额 "
                   : " 扣 " + deduct + " 课时，余额 ") + after);
        operationLogMapper.insert(log);

        // ⑨ 个人课次只含当前学员，写完即完成
        lessonMapper.updateStatus(lesson.getId(), "DONE");

        List<Object> warnings = new ArrayList<>();
        if (!byMakeup && after.compareTo(BigDecimal.ZERO) < 0) {
            Map<String, Object> warn = new LinkedHashMap<>();
            warn.put("studentId", studentId);
            warn.put("courseTypeId", clazz.getCourseTypeId());
            warn.put("message", "该课程剩余课时不足，当前余额 " + after);
            warnings.add(warn);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("lessonId", lesson.getId());
        res.put("attendanceId", att.getId());
        res.put("studentId", studentId);
        res.put("clazzName", clazz.getName());
        res.put("lessonDate", date);
        res.put("startTime", start);
        res.put("endTime", end);
        res.put("deductHours", byMakeup ? BigDecimal.ZERO : deduct);
        res.put("makeupCreditId", req.getMakeupCreditId());
        res.put("courseTypeId", clazz.getCourseTypeId());
        res.put("remainHoursAfter", after);
        res.put("warning", warnings);
        return res;
    }
}
