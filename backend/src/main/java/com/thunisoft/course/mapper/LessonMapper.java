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

public interface LessonMapper {
    List<LessonView> list(@Param("clazzId") Long clazzId, @Param("teacherId") Long teacherId,
                          @Param("courseTypeId") Long courseTypeId,
                          @Param("from") LocalDate from, @Param("to") LocalDate to,
                          @Param("status") String status, @Param("studentId") Long studentId,
                          @Param("company") String company,
                          @Param("offset") int offset, @Param("limit") int limit);

    long count(@Param("clazzId") Long clazzId, @Param("teacherId") Long teacherId,
               @Param("courseTypeId") Long courseTypeId,
               @Param("from") LocalDate from, @Param("to") LocalDate to,
               @Param("status") String status, @Param("studentId") Long studentId,
               @Param("company") String company);

    Lesson findById(@Param("id") Long id);

    LessonView findViewById(@Param("id") Long id);

    int insert(Lesson l);

    int update(Lesson l);

    int updateDeductHours(@Param("id") Long id, @Param("deductHours") BigDecimal deductHours);

    int deleteById(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /** 取消课次状态抢占：只有非 CANCELLED 才能转入取消 */
    int cancelIfNotCancelled(@Param("id") Long id);

    long countConflict(@Param("teacherId") Long teacherId, @Param("lessonDate") LocalDate lessonDate,
                       @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime,
                       @Param("excludeId") Long excludeId);

    /** 某学员在日期区间内、所属班级的课次（范围请假用） */
    List<Lesson> listForStudentRange(@Param("studentId") Long studentId,
                                     @Param("clazzId") Long clazzId,
                                     @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 学员月度日历：该学员在区间内、未取消课次的考勤明细（只含有考勤的三态） */
    List<com.thunisoft.course.dto.CalendarItem> listStudentCalendar(@Param("studentId") Long studentId,
                                                                    @Param("from") LocalDate from,
                                                                    @Param("to") LocalDate to);
}
