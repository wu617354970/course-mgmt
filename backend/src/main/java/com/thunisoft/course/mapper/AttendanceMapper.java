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

public interface AttendanceMapper {
    List<Attendance> listByLesson(@Param("lessonId") Long lessonId);

    Attendance findByLessonAndStudent(@Param("lessonId") Long lessonId, @Param("studentId") Long studentId);

    /** 事务内锁住考勤行，避免取消课次时用「状态不变的 UPDATE」误判抢占失败 */
    Attendance findByIdForUpdate(@Param("id") Long id);

    int insert(Attendance a);

    int updateStatus(@Param("id") Long id, @Param("status") String status,
                     @Param("markedBy") Long markedBy, @Param("markedAt") LocalDateTime markedAt);

    /** 改判考勤：只有当前状态仍是期望值时才能改 */
    int updateStatusIfCurrent(@Param("id") Long id, @Param("status") String status,
                              @Param("expectStatus") String expectStatus,
                              @Param("markedBy") Long markedBy, @Param("markedAt") LocalDateTime markedAt);

    int deleteById(@Param("id") Long id);

    /** 删除课次时清掉该课次全部考勤 */
    int deleteByLesson(@Param("lessonId") Long lessonId);

    int countByLesson(@Param("lessonId") Long lessonId);

    long countConsumeLedger(@Param("lessonId") Long lessonId, @Param("studentId") Long studentId);

    /** 手工课消防重：同班级+同一天+同开始时间+同学员 是否已有考勤（D28） */
    long countManualDuplicate(@Param("clazzId") Long clazzId,
                              @Param("lessonDate") LocalDate lessonDate,
                              @Param("startTime") LocalTime startTime,
                              @Param("studentId") Long studentId);
}
