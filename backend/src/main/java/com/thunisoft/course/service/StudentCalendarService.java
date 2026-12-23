package com.thunisoft.course.service;

import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.CalendarDay;
import com.thunisoft.course.dto.CalendarItem;
import com.thunisoft.course.dto.StudentCalendarView;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.LessonMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 学员月度日历。
 * 口径（规格 D05/D06/D08 的延伸）：
 *  - 只取「该学员在应到名单内」且「课次未取消」的考勤记录
 *  - 只返回 到课/缺勤/请假 三态；未点名的未来课次不进日历
 *  - 未产生考勤的"请假覆盖日"不渲染（请假是区间，没有课就没有考勤）
 */
@Service
public class StudentCalendarService {

    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private LessonMapper lessonMapper;
    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private PermissionService permissionService;
    @Autowired
    private CourseHoursService courseHoursService;

    public StudentCalendarView month(Long studentId, String month) {
        CurrentUser me = UserContext.require();
        permissionService.requireStudentVisible(me, studentId);

        Student student = studentMapper.findById(studentId);
        if (student == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        YearMonth ym = parseMonth(month);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();

        List<CalendarItem> items = lessonMapper.listStudentCalendar(studentId, from, to);

        // 按日期分组（保持 SQL 的日期+时间顺序）
        Map<LocalDate, List<CalendarItem>> grouped = new LinkedHashMap<>();
        for (CalendarItem it : items) {
            grouped.computeIfAbsent(it.getLessonDate(), k -> new ArrayList<>()).add(it);
        }
        List<CalendarDay> days = new ArrayList<>();
        for (Map.Entry<LocalDate, List<CalendarItem>> e : grouped.entrySet()) {
            days.add(new CalendarDay(e.getKey(), e.getValue()));
        }

        long present = 0;
        long absent = 0;
        long leave = 0;
        BigDecimal deductSum = BigDecimal.ZERO;
        for (CalendarItem it : items) {
            if ("PRESENT".equals(it.getStatus())) {
                present++;
                if (it.getDeductHours() != null) {
                    deductSum = deductSum.add(it.getDeductHours());
                }
            } else if ("ABSENT".equals(it.getStatus())) {
                absent++;
            } else if ("LEAVE".equals(it.getStatus())) {
                leave++;
            }
        }

        LocalDateTime monthStart = from.atStartOfDay();
        LocalDateTime nextStart = ym.plusMonths(1).atDay(1).atStartOfDay();
        BigDecimal netConsume = ledgerMapper.sumConsumeBetween(studentId, monthStart, nextStart);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("presentCount", present);
        summary.put("absentCount", absent);
        summary.put("leaveCount", leave);
        summary.put("classDays", days.size());
        summary.put("attendRate", (present + absent) == 0 ? null
                : Math.round(present * 10000.0 / (present + absent)) / 100.0);
        summary.put("monthDeductHours", deductSum);
        summary.put("netConsume", netConsume == null ? BigDecimal.ZERO : netConsume);
        summary.put("remainHours", student.getRemainHours());
        summary.put("totalHours", student.getTotalHours());
        // 分课程余额（D29）：本月扣了多少是汇总口径，但「还剩几节课」必须分课程看
        summary.put("packages", courseHoursService.listPackages(studentId));

        StudentCalendarView view = new StudentCalendarView();
        view.setMonth(ym.toString());
        view.setStudent(student);
        view.setSummary(summary);
        view.setDays(days);
        return view;
    }

    private YearMonth parseMonth(String month) {
        try {
            if (month == null || month.trim().isEmpty()) {
                return YearMonth.now();
            }
            return YearMonth.parse(month.trim());
        } catch (Exception e) {
            throw BizException.badRequest("INVALID_MONTH", "月份格式应为 yyyy-MM，例如 2026-11");
        }
    }
}
