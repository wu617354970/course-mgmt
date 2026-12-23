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

public interface LeaveRequestMapper {
    int insert(LeaveRequest lr);

    LeaveRequest findById(@Param("id") Long id);

    LeaveView findViewById(@Param("id") Long id);

    List<LeaveView> list(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId,
                         @Param("status") String status, @Param("offset") int offset, @Param("limit") int limit);

    long count(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId,
               @Param("status") String status);

    /** 乐观状态流转（D07） */
    int updateStatus(@Param("id") Long id, @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus, @Param("reviewerId") Long reviewerId,
                     @Param("remark") String remark);

    /** 重复请假检测（D09） */
    long countOverlapping(@Param("studentId") Long studentId, @Param("lessonId") Long lessonId,
                          @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
                          @Param("excludeId") Long excludeId);

    /** 某学员某天是否已有已通过的请假（roster 展示用） */
    long countApprovedCovering(@Param("studentId") Long studentId, @Param("date") LocalDate date);

    /** 删除课次时清掉挂在该课次上的请假单 */
    int deleteByLessonId(@Param("lessonId") Long lessonId);
}
