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

public interface StudentMapper {
    List<Student> list(@Param("q") String q, @Param("status") String status,
                       @Param("offset") int offset, @Param("limit") int limit);

    long count(@Param("q") String q, @Param("status") String status);

    List<Student> listByTeacher(@Param("teacherId") Long teacherId, @Param("q") String q,
                                @Param("offset") int offset, @Param("limit") int limit);

    long countByTeacher(@Param("teacherId") Long teacherId, @Param("q") String q);

    Student findById(@Param("id") Long id);

    int insert(Student s);

    int update(Student s);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /** 汇总字段的原子增量维护（D29）：total_hours / remain_hours 是各课程包的汇总 */
    int addHours(@Param("id") Long id, @Param("deltaTotal") BigDecimal deltaTotal,
                 @Param("deltaRemain") BigDecimal deltaRemain);

    /** 乐观锁：只有余额仍等于 expectRemain 时才更新（D18，兼容保留） */
    int updateHours(@Param("id") Long id, @Param("totalAfter") BigDecimal totalAfter,
                    @Param("remainAfter") BigDecimal remainAfter,
                    @Param("expectRemain") BigDecimal expectRemain);

    List<Student> listLowHours(@Param("threshold") BigDecimal threshold, @Param("limit") int limit);
}
