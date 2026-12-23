package com.thunisoft.course.mapper;

import com.thunisoft.course.dto.MakeupCreditView;
import com.thunisoft.course.entity.MakeupCredit;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** 补课凭证（D33） */
public interface MakeupCreditMapper {

    int insert(MakeupCredit c);

    MakeupCreditView findById(@Param("id") Long id);

    MakeupCreditView findByStudentAndSource(@Param("studentId") Long studentId,
                                            @Param("sourceLessonId") Long sourceLessonId);

    List<MakeupCreditView> listByStudent(@Param("studentId") Long studentId,
                                         @Param("status") String status);

    /** 待补课时合计（只算 OPEN 且未失效） */
    BigDecimal sumOpenHours(@Param("studentId") Long studentId);

    int markUsed(@Param("id") Long id,
                 @Param("usedLessonId") Long usedLessonId);

    int markVoid(@Param("id") Long id, @Param("remark") String remark);

    /** 请假被驳回时按来源课次作废（只作废仍 OPEN 的） */
    int voidBySource(@Param("studentId") Long studentId,
                     @Param("sourceLessonId") Long sourceLessonId,
                     @Param("remark") String remark);

    MakeupCreditView findByUsedLesson(@Param("studentId") Long studentId,
                                      @Param("usedLessonId") Long usedLessonId);

    /** 取消补课课次：把已核销凭证恢复为 OPEN */
    int reopenByUsedLesson(@Param("usedLessonId") Long usedLessonId, @Param("remark") String remark);

    /** 退费通过：作废该学员该课程全部未使用凭证 */
    int voidOpenByStudentAndCourse(@Param("studentId") Long studentId,
                                   @Param("courseTypeId") Long courseTypeId,
                                   @Param("remark") String remark);

    /** 删除课次时清掉以来源课次挂出的凭证 */
    int deleteBySourceLesson(@Param("lessonId") Long lessonId);
}
