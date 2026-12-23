package com.thunisoft.course.mapper;

import com.thunisoft.course.dto.*;
import com.thunisoft.course.entity.*;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public interface StatsMapper {
    long countLessons(@Param("date") LocalDate date, @Param("from") LocalDate from, @Param("to") LocalDate to,
                      @Param("teacherId") Long teacherId, @Param("status") String status);

    long countStudents(@Param("status") String status);

    long countTeachers(@Param("status") String status);

    long countClasses(@Param("status") String status);

    long countPendingLeaves(@Param("teacherId") Long teacherId);

    long countLowHours(@Param("threshold") BigDecimal threshold);

    /** {present, absent, leaveCnt} 个人考勤计数（排除已取消课次） */
    Map<String, Object> studentCounters(@Param("studentId") Long studentId);

    /** 班级到课率：clazzId/clazzName/present/absent/leaveCnt */
    List<Map<String, Object>> classAttendRate(@Param("teacherId") Long teacherId);

    /** 最近 N 天每日课消（type=CONSUME 的绝对值之和） */
    List<Map<String, Object>> dailyConsume(@Param("days") int days);
}
