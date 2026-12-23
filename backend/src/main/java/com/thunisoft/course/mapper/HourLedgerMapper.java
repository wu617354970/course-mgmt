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

public interface HourLedgerMapper {
    int insert(HourLedger l);

    HourLedger findById(@Param("id") Long id);

    int updateCreatedAt(@Param("id") Long id, @Param("createdAt") LocalDateTime createdAt);

    int updateCorrection(HourLedger row);

    int updateBalanceAfter(@Param("id") Long id, @Param("balanceAfter") BigDecimal balanceAfter);

    int deleteById(@Param("id") Long id);

    /** 某学员某课程的全部流水，按时间升序，供重算余额快照 */
    List<HourLedger> listByStudentCourse(@Param("studentId") Long studentId,
                                         @Param("courseTypeId") Long courseTypeId);

    long countByLesson(@Param("lessonId") Long lessonId, @Param("excludeId") Long excludeId);

    /** 某课次关联的全部流水，删除课次前用来冲正和重算余额 */
    List<HourLedger> listByLesson(@Param("lessonId") Long lessonId);

    int deleteByLesson(@Param("lessonId") Long lessonId);

    /** 点名后补请假写下的冲正流水条数，驳回时用来判断要不要改回到课 */
    long countLeaveReversal(@Param("lessonId") Long lessonId, @Param("studentId") Long studentId);

    long countByStudentLesson(@Param("studentId") Long studentId,
                              @Param("lessonId") Long lessonId,
                              @Param("excludeId") Long excludeId);

    /** 某学员某课程的充值流水，按缴费时间升序，供重算有效期 */
    List<HourLedger> listTopUp(@Param("studentId") Long studentId,
                               @Param("courseTypeId") Long courseTypeId);

    List<LedgerView> list(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId,
                          @Param("courseTypeId") Long courseTypeId,
                          @Param("type") String type, @Param("from") LocalDate from, @Param("to") LocalDate to,
                          @Param("offset") int offset, @Param("limit") int limit);

    long count(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId,
               @Param("courseTypeId") Long courseTypeId,
               @Param("type") String type, @Param("from") LocalDate from, @Param("to") LocalDate to);

    BigDecimal sumConsume(@Param("studentId") Long studentId);

    BigDecimal sumConsumeByTeacher(@Param("teacherId") Long teacherId);

    /** 某学员在时间区间内的净消耗（月度汇总用） */
    BigDecimal sumConsumeBetween(@Param("studentId") Long studentId,
                                 @Param("from") java.time.LocalDateTime from,
                                 @Param("to") java.time.LocalDateTime to);
}
