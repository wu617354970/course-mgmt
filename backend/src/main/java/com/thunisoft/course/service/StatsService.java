package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.CourseHoursView;
import com.thunisoft.course.dto.LessonView;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.LessonMapper;
import com.thunisoft.course.mapper.StatsMapper;
import com.thunisoft.course.mapper.StudentCourseHoursMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    @Autowired
    private StatsMapper statsMapper;
    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private LessonMapper lessonMapper;
    @Autowired
    private PermissionService permissionService;
    @Autowired
    private StudentCourseHoursMapper pkgMapper;
    @Autowired
    private CourseHoursService courseHoursService;

    @Value("${app.low-hours-threshold:4}")
    private BigDecimal lowHoursThreshold;

    /** 角色维度看板（4.5 口径：到课率分母不含 LEAVE，排除已取消课次） */
    public Map<String, Object> overview() {
        CurrentUser user = UserContext.require();
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        LocalDate sunday = monday.plusDays(6);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("role", user.getRole());
        m.put("today", today.toString());

        if (user.isAdmin()) {
            m.put("todayLessons", statsMapper.countLessons(today, null, null, null, null));
            m.put("weekLessons", statsMapper.countLessons(null, monday, sunday, null, null));
            m.put("pendingLeaves", statsMapper.countPendingLeaves(null));
            m.put("studentCount", statsMapper.countStudents("ACTIVE"));
            m.put("teacherCount", statsMapper.countTeachers("ACTIVE"));
            m.put("classCount", statsMapper.countClasses("ACTIVE"));
            m.put("lowHoursCount", pkgMapper.countLowPackages(lowHoursThreshold));
            m.put("lowHoursStudents", pkgMapper.listLowPackages(lowHoursThreshold, 5));
            m.put("lowHoursThreshold", lowHoursThreshold);
            m.put("netConsumeTotal", ledgerMapper.sumConsume(null));
            m.put("classAttendRate", withRate(statsMapper.classAttendRate(null)));
            m.put("dailyConsume", statsMapper.dailyConsume(7));
            return m;
        }

        if (user.isTeacher()) {
            Long tid = user.getTeacherId();
            m.put("todayLessons", statsMapper.countLessons(today, null, null, tid, null));
            m.put("weekLessons", statsMapper.countLessons(null, monday, sunday, tid, null));
            m.put("pendingLeaves", statsMapper.countPendingLeaves(tid));
            m.put("studentCount", studentMapper.countByTeacher(tid, null));
            m.put("netConsume", ledgerMapper.sumConsumeByTeacher(tid));
            m.put("classAttendRate", withRate(statsMapper.classAttendRate(tid)));
            return m;
        }

        Long sid = user.getStudentId();
        Student s = studentMapper.findById(sid);
        if (s == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        Map<String, Object> counters = statsMapper.studentCounters(sid);
        long present = num(counters, "present");
        long absent = num(counters, "absent");
        long leave = num(counters, "leaveCnt");
        m.put("remainHours", s.getRemainHours());
        m.put("totalHours", s.getTotalHours());
        m.put("packages", courseHoursService.listPackages(sid));
        m.put("presentCount", present);
        m.put("absentCount", absent);
        m.put("leaveCount", leave);
        m.put("netConsume", ledgerMapper.sumConsume(sid));
        m.put("attendRate", rate(present, present + absent));
        m.put("leaveRate", rate(leave, present + absent + leave));
        List<LessonView> upcoming = lessonMapper.list(null, null, null, today, today.plusDays(14), "SCHEDULED", sid, null, 0, 10);
        m.put("upcomingLessons", upcoming == null ? new ArrayList<LessonView>() : upcoming);
        return m;
    }

    /** 个人统计（学生 / 老师看本班 / 管理员看全部） */
    public Map<String, Object> studentStats(Long studentId) {
        CurrentUser user = UserContext.require();
        permissionService.requireStudentVisible(user, studentId);
        Student s = studentMapper.findById(studentId);
        if (s == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        Map<String, Object> counters = statsMapper.studentCounters(studentId);
        long present = num(counters, "present");
        long absent = num(counters, "absent");
        long leave = num(counters, "leaveCnt");

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("studentId", studentId);
        m.put("name", s.getName());
        m.put("remainHours", s.getRemainHours());
        m.put("totalHours", s.getTotalHours());
        List<CourseHoursView> packages = courseHoursService.listPackages(studentId);
        m.put("packages", packages);
        m.put("presentCount", present);
        m.put("absentCount", absent);
        m.put("leaveCount", leave);
        m.put("netConsume", ledgerMapper.sumConsume(studentId));
        m.put("attendRate", rate(present, present + absent));
        m.put("leaveRate", rate(leave, present + absent + leave));
        // 课时不足按「课程包」判：数学 0、英语 20 的学员不能因为汇总 20 就当作课时充足
        boolean low = false;
        for (CourseHoursView v : packages) {
            if (v.getRemainHours() != null && v.getRemainHours().compareTo(lowHoursThreshold) < 0) {
                low = true;
                break;
            }
        }
        m.put("lowHours", low);
        return m;
    }

    /** D08：分母为 0 返回 null（前端显示 -），不返回 0 误导 */
    private Double rate(long numerator, long denominator) {
        if (denominator <= 0) {
            return null;
        }
        return Math.round(numerator * 10000.0 / denominator) / 100.0;
    }

    private List<Map<String, Object>> withRate(List<Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (rows == null) {
            return out;
        }
        for (Map<String, Object> r : rows) {
            long p = num(r, "present");
            long a = num(r, "absent");
            long l = num(r, "leaveCnt");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("clazzId", r.get("clazzId"));
            m.put("clazzName", r.get("clazzName"));
            m.put("present", p);
            m.put("absent", a);
            m.put("leaveCount", l);
            m.put("attendRate", rate(p, p + a));
            m.put("leaveRate", rate(l, p + a + l));
            out.add(m);
        }
        return out;
    }

    private long num(Map<String, Object> m, String key) {
        if (m == null) {
            return 0L;
        }
        Object v = m.get(key);
        if (v == null) {
            return 0L;
        }
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        return Long.parseLong(v.toString());
    }
}
