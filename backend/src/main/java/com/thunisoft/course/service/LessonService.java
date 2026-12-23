package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.BatchCreateLessonReq;
import com.thunisoft.course.dto.LessonView;
import com.thunisoft.course.dto.PatchLessonReq;
import com.thunisoft.course.dto.RosterRow;
import com.thunisoft.course.entity.Attendance;
import com.thunisoft.course.entity.Clazz;
import com.thunisoft.course.entity.CourseType;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.Holiday;
import com.thunisoft.course.entity.Lesson;
import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.entity.Teacher;
import com.thunisoft.course.mapper.AttendanceMapper;
import com.thunisoft.course.mapper.ClazzMapper;
import com.thunisoft.course.mapper.ClazzStudentMapper;
import com.thunisoft.course.mapper.CourseTypeMapper;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.HolidayMapper;
import com.thunisoft.course.mapper.LessonMapper;
import com.thunisoft.course.mapper.LeaveRequestMapper;
import com.thunisoft.course.mapper.OperationLogMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.mapper.TeacherMapper;
import com.thunisoft.course.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class LessonService {

    @Autowired
    private LessonMapper lessonMapper;
    @Autowired
    private ClazzMapper clazzMapper;
    @Autowired
    private CourseTypeMapper courseTypeMapper;
    @Autowired
    private TeacherMapper teacherMapper;
    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private ClazzStudentMapper clazzStudentMapper;
    @Autowired
    private AttendanceMapper attendanceMapper;
    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private LeaveRequestMapper leaveRequestMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private CourseHoursService courseHoursService;
    @Autowired
    private HolidayMapper holidayMapper;
    @Autowired
    private PermissionService permissionService;
    @Autowired
    private MakeupCreditService makeupCreditService;

    @Value("${app.low-hours-threshold:4}")
    private BigDecimal lowHoursThreshold;

    public PageResult<LessonView> list(CurrentUser user, Long clazzId, Long teacherId, Long studentId,
                                       LocalDate from, LocalDate to, String status, int offset, int limit) {
        return list(user, clazzId, teacherId, studentId, null, from, to, status, offset, limit);
    }

    public PageResult<LessonView> list(CurrentUser user, Long clazzId, Long teacherId, Long studentId,
                                       Long courseTypeId, LocalDate from, LocalDate to, String status,
                                       int offset, int limit) {
        return list(user, clazzId, teacherId, studentId, courseTypeId, from, to, status, null, offset, limit);
    }

    public PageResult<LessonView> list(CurrentUser user, Long clazzId, Long teacherId, Long studentId,
                                       Long courseTypeId, LocalDate from, LocalDate to, String status,
                                       String company, int offset, int limit) {
        Long tId = teacherId;
        Long sId = studentId;
        if (user.isTeacher()) {
            tId = user.getTeacherId();
        } else if (user.isStudent()) {
            sId = user.getStudentId();
        }
        // 学员课表已按本人范围过滤；离班后的历史课次仍允许按班级筛选
        if (clazzId != null && !user.isStudent()) {
            permissionService.requireClazzVisible(user, clazzId);
        }
        List<LessonView> data = lessonMapper.list(clazzId, tId, courseTypeId, from, to, status, sId, company, offset, limit);
        long total = lessonMapper.count(clazzId, tId, courseTypeId, from, to, status, sId, company);
        return PageResult.of(offset, limit, total, data);
    }

    public Lesson get(Long id) {
        Lesson l = lessonMapper.findById(id);
        if (l == null) {
            throw BizException.notFound("LESSON_NOT_FOUND", "课次不存在");
        }
        return l;
    }

    public Lesson getVisible(Long id, CurrentUser user) {
        Lesson l = get(id);
        permissionService.requireLessonVisible(user, l);
        return l;
    }

    /** 课次详情带老师姓名和所属公司，供点名页展示 */
    public LessonView getVisibleView(Long id, CurrentUser user) {
        getVisible(id, user);
        return lessonMapper.findViewById(id);
    }

    /** 批量排课：deduct_hours 取班级覆盖值，否则取上课类型默认值，写入快照 */
    @Transactional(rollbackFor = Exception.class)
    public List<LessonView> batchCreate(BatchCreateLessonReq req) {
        Clazz clazz = clazzMapper.findById(req.getClazzId());
        if (clazz == null) {
            throw BizException.badRequest("CLAZZ_NOT_FOUND", "班级不存在");
        }
        if ("DISABLED".equals(clazz.getStatus())) {
            throw BizException.badRequest("CLAZZ_DISABLED", "班级已停用，不能排课");
        }
        if (req.getToDate().isBefore(req.getFromDate())) {
            throw BizException.badRequest("INVALID_DATE_RANGE", "结束日期不能早于开始日期");
        }
        if (req.getFromDate().plusDays(90).isBefore(req.getToDate())) {
            throw BizException.badRequest("RANGE_TOO_LARGE", "单次排课区间不能超过 90 天");
        }
        if (!req.getStartTime().isBefore(req.getEndTime())) {
            throw BizException.badRequest("INVALID_TIME_RANGE", "开始时间必须早于结束时间");
        }
        Long teacherId = req.getTeacherId() != null ? req.getTeacherId() : clazz.getTeacherId();
        Teacher teacher = teacherMapper.findById(teacherId);
        if (teacher == null) {
            throw BizException.badRequest("TEACHER_NOT_FOUND", "授课老师不存在");
        }
        BigDecimal deduct = clazz.getDeductHours();
        if (deduct == null) {
            CourseType ct = courseTypeMapper.findById(clazz.getCourseTypeId());
            if (ct == null) {
                throw BizException.badRequest("COURSE_TYPE_NOT_FOUND", "上课类型不存在");
            }
            deduct = ct.getDeductHours();
        }

        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate d = req.getFromDate(); !d.isAfter(req.getToDate()); d = d.plusDays(1)) {
            if (req.getWeekdays().contains(d.getDayOfWeek().getValue())) {
                dates.add(d);
            }
        }
        if (dates.isEmpty()) {
            throw BizException.badRequest("NO_DATE_MATCHED", "所选区间内没有匹配的星期");
        }

        // D35：跳过法定节假日（默认跳；只有显式传 skipHolidays=false 才把假日排进去）
        if (req.getSkipHolidays() == null || req.getSkipHolidays()) {
            List<Holiday> holidays = holidayMapper.listBetween(req.getFromDate(), req.getToDate());
            if (holidays != null && !holidays.isEmpty()) {
                java.util.Set<LocalDate> hs = new java.util.HashSet<>();
                for (Holiday h : holidays) {
                    hs.add(h.getHolidayDate());
                }
                List<LocalDate> kept = new ArrayList<>();
                StringBuilder skipped = new StringBuilder();
                for (LocalDate d : dates) {
                    if (hs.contains(d)) {
                        skipped.append(skipped.length() == 0 ? "" : "、").append(d);
                    } else {
                        kept.add(d);
                    }
                }
                if (kept.isEmpty()) {
                    throw BizException.badRequest("ALL_ON_HOLIDAY",
                            "所选区间内的上课日全部是法定节假日（" + skipped + "），未生成课次；"
                                    + "如确需排课请取消「跳过法定节假日」");
                }
                dates = kept;
            }
        }

        // 冲突预检：老师同日时间重叠（D21，MVP 不做 force）
        List<Object> conflicts = new ArrayList<>();
        for (LocalDate d : dates) {
            long c = lessonMapper.countConflict(teacherId, d, req.getStartTime(), req.getEndTime(), null);
            if (c > 0) {
                java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("date", d.toString());
                m.put("reason", "该老师当天该时段已有课次");
                conflicts.add(m);
            }
        }
        if (!conflicts.isEmpty()) {
            throw new BizException("TEACHER_TIME_CONFLICT", org.springframework.http.HttpStatus.BAD_REQUEST,
                    "存在老师时间冲突，请调整后再排课", conflicts);
        }

        List<Long> ids = new ArrayList<>();
        for (LocalDate d : dates) {
            Lesson l = new Lesson();
            l.setClazzId(clazz.getId());
            l.setTeacherId(teacherId);
            l.setCourseTypeId(clazz.getCourseTypeId());
            l.setLessonDate(d);
            l.setStartTime(req.getStartTime());
            l.setEndTime(req.getEndTime());
            l.setDeductHours(deduct);
            l.setStatus("SCHEDULED");
            lessonMapper.insert(l);
            ids.add(l.getId());
        }
        List<LessonView> views = new ArrayList<>();
        for (Long id : ids) {
            views.add(lessonMapper.findViewById(id));
        }
        return views;
    }

    /** 改时间/改老师/取消课次（取消走强制冲正，D05） */
    @Transactional(rollbackFor = Exception.class)
    public LessonView patch(Long id, PatchLessonReq req, CurrentUser user) {
        Lesson lesson = get(id);
        if ("CANCELLED".equals(lesson.getStatus())) {
            if ("CANCELLED".equals(req.getStatus())) {
                throw BizException.conflict("LESSON_ALREADY_CANCELLED", "课次已取消，不能重复取消");
            }
            throw BizException.conflict("LESSON_CANCELLED", "课次已取消，不能再修改");
        }
        if ("CANCELLED".equals(req.getStatus())) {
            cancel(lesson, user);
            return lessonMapper.findViewById(id);
        }
        Long teacherId = req.getTeacherId() != null ? req.getTeacherId() : lesson.getTeacherId();
        LocalDate date = req.getLessonDate() != null ? req.getLessonDate() : lesson.getLessonDate();
        LocalTime start = req.getStartTime() != null ? req.getStartTime() : lesson.getStartTime();
        LocalTime end = req.getEndTime() != null ? req.getEndTime() : lesson.getEndTime();
        if (!start.isBefore(end)) {
            throw BizException.badRequest("INVALID_TIME_RANGE", "开始时间必须早于结束时间");
        }
        long conflict = lessonMapper.countConflict(teacherId, date, start, end, id);
        if (conflict > 0) {
            throw BizException.badRequest("TEACHER_TIME_CONFLICT", "该老师当天该时段已有课次");
        }
        Lesson upd = new Lesson();
        upd.setId(id);
        upd.setTeacherId(teacherId);
        upd.setLessonDate(date);
        upd.setStartTime(start);
        upd.setEndTime(end);
        lessonMapper.update(upd);
        return lessonMapper.findViewById(id);
    }

    /** 取消课次：先抢占状态，再按凭证来源处理冲正；attendance 保留（D05） */
    private void cancel(Lesson lesson, CurrentUser user) {
        if (lessonMapper.cancelIfNotCancelled(lesson.getId()) != 1) {
            throw BizException.conflict("LESSON_ALREADY_CANCELLED", "课次已取消，不能重复取消");
        }
        List<Attendance> list = attendanceMapper.listByLesson(lesson.getId());
        int reversed = 0;
        for (Attendance a : list) {
            makeupCreditService.voidForLesson(a.getStudentId(), lesson.getId(), "来源课次已取消，凭证作废");
            if (!"PRESENT".equals(a.getStatus())) {
                continue;
            }
            Student s = studentMapper.findById(a.getStudentId());
            if (s == null) {
                continue;
            }
            // 用凭证上的补课：从未扣课时，取消后恢复凭证，不加回余额
            if (makeupCreditService.findByUsedLesson(s.getId(), lesson.getId()) != null) {
                makeupCreditService.reopenByUsedLesson(lesson.getId(), "补课课次已取消，凭证恢复未使用");
                continue;
            }
            long consumed = attendanceMapper.countConsumeLedger(lesson.getId(), s.getId());
            if (consumed <= 0) {
                continue;
            }
            // 锁住当前到课行后再冲正，避免并发改点名导致重复加回
            Attendance locked = attendanceMapper.findByIdForUpdate(a.getId());
            if (locked == null || !"PRESENT".equals(locked.getStatus())) {
                throw BizException.conflict("ATTENDANCE_STATE_LOST", "考勤状态已变化，请刷新后重试");
            }
            // 冲正回「该课次所属课程」的课时包（D29）
            BigDecimal after = courseHoursService.applyDelta(
                    s.getId(), lesson.getCourseTypeId(), lesson.getDeductHours(), false);
            HourLedger l = new HourLedger();
            l.setStudentId(s.getId());
            l.setCourseTypeId(lesson.getCourseTypeId());
            l.setChangeHours(lesson.getDeductHours());
            l.setBalanceAfter(after);
            l.setType("REVERSAL");
            l.setLessonId(lesson.getId());
            l.setAttendanceId(a.getId());
            l.setRemark("取消课次冲正-课次#" + lesson.getId() + " 学员#" + s.getId());
            l.setOperatorId(user.getUserId());
            ledgerMapper.insert(l);
            reversed++;
        }

        OperationLog log = new OperationLog();
        log.setUserId(user.getUserId());
        log.setAction("CANCEL_LESSON");
        log.setTargetType("LESSON");
        log.setTargetId(lesson.getId());
        log.setDetail("取消课次并冲正 " + reversed + " 条已扣课时的到课记录");
        operationLogMapper.insert(log);
    }

    /**
     * 删除排错的课次：先把已扣课时加回，再清掉考勤、请假、凭证和本课次流水，最后删课次。
     * 取消课次仍保留历史；删除用于录入手误，列表里不再出现。
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, CurrentUser user) {
        Lesson lesson = get(id);
        List<Attendance> attendances = attendanceMapper.listByLesson(id);
        List<HourLedger> ledgers = ledgerMapper.listByLesson(id);
        Set<String> touched = new HashSet<String>();

        for (Attendance a : attendances) {
            // 补课课次删掉后，已核销凭证要恢复成未使用
            if (makeupCreditService.findByUsedLesson(a.getStudentId(), id) != null) {
                makeupCreditService.reopenByUsedLesson(id, "补课课次已删除，凭证恢复未使用");
            }
            if (!"PRESENT".equals(a.getStatus())) {
                continue;
            }
            if ("CANCELLED".equals(lesson.getStatus())) {
                continue;
            }
            long consumed = attendanceMapper.countConsumeLedger(id, a.getStudentId());
            if (consumed <= 0) {
                continue;
            }
            courseHoursService.applyDelta(
                    a.getStudentId(), lesson.getCourseTypeId(), lesson.getDeductHours(), false);
            touched.add(a.getStudentId() + ":" + lesson.getCourseTypeId());
        }

        for (HourLedger row : ledgers) {
            if (row.getStudentId() != null && row.getCourseTypeId() != null) {
                touched.add(row.getStudentId() + ":" + row.getCourseTypeId());
            }
        }

        makeupCreditService.deleteBySourceLesson(id);
        leaveRequestMapper.deleteByLessonId(id);
        attendanceMapper.deleteByLesson(id);
        ledgerMapper.deleteByLesson(id);
        lessonMapper.deleteById(id);

        for (String key : touched) {
            String[] parts = key.split(":");
            recomputeLedgerBalances(Long.valueOf(parts[0]), Long.valueOf(parts[1]));
        }

        OperationLog log = new OperationLog();
        log.setUserId(user.getUserId());
        log.setAction("DELETE_LESSON");
        log.setTargetType("LESSON");
        log.setTargetId(id);
        log.setDetail("删除课次#" + id + "，日期 " + lesson.getLessonDate()
                + " " + lesson.getStartTime() + "-" + lesson.getEndTime());
        operationLogMapper.insert(log);
    }

    /** 删掉本课次流水后，按剩余流水重算余额快照，避免后续流水对不上 */
    private void recomputeLedgerBalances(Long studentId, Long courseTypeId) {
        List<HourLedger> rows = ledgerMapper.listByStudentCourse(studentId, courseTypeId);
        BigDecimal run = BigDecimal.ZERO;
        for (HourLedger item : rows) {
            BigDecimal change = item.getChangeHours() == null ? BigDecimal.ZERO : item.getChangeHours();
            run = run.add(change);
            ledgerMapper.updateBalanceAfter(item.getId(), run);
        }
    }

    /** 应到名单 + 已有考勤 + 请假状态 */
    public List<RosterRow> roster(Long lessonId, CurrentUser user) {
        Lesson lesson = get(lessonId);
        permissionService.requireLessonRosterVisible(user, lesson);
        List<Long> ids;
        if ("MANUAL".equals(lesson.getSource()) && lesson.getOwnerStudentId() != null) {
            ids = new ArrayList<>();
            ids.add(lesson.getOwnerStudentId());
        } else {
            LocalDateTime at = LocalDateTime.of(lesson.getLessonDate(), lesson.getStartTime());
            ids = clazzStudentMapper.listStudentIdsAtTime(lesson.getClazzId(), at);
        }
        List<RosterRow> rows = new ArrayList<>();
        for (Long sid : ids) {
            Student s = studentMapper.findById(sid);
            if (s == null) {
                continue;
            }
            RosterRow r = new RosterRow();
            r.setStudentId(sid);
            r.setName(s.getName());
            // 应到名单里显示的是「本课所属课程」的余额，而不是全部课程汇总（D29）
            BigDecimal remain = courseHoursService.remain(sid, lesson.getCourseTypeId());
            r.setRemainHours(remain);
            r.setLowHours(remain.compareTo(lowHoursThreshold) < 0);
            Attendance a = attendanceMapper.findByLessonAndStudent(lessonId, sid);
            r.setAttendanceStatus(a == null ? null : a.getStatus());
            long leaveCount = leaveRequestMapper.countApprovedCovering(sid, lesson.getLessonDate());
            r.setLeaveStatus(leaveCount > 0 ? "APPROVED" : null);
            rows.add(r);
        }
        return rows;
    }
}
