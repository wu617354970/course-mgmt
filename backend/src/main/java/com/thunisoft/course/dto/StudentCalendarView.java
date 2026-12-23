package com.thunisoft.course.dto;

import com.thunisoft.course.entity.Student;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** 学员月度日历视图 */
@Data
public class StudentCalendarView {
    private String month;
    /** 学员档案（详情页顶部用） */
    private Student student;
    /** 月度汇总：presentCount/absentCount/leaveCount/classDays/netConsume/remainHours */
    private Map<String, Object> summary;
    /** 只有有记录的日子才返回，前端按月渲染空格 */
    private List<CalendarDay> days;
}
