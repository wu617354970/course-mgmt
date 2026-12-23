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

public interface ClazzStudentMapper {
    List<ClazzStudentView> listByClazzId(@Param("clazzId") Long clazzId);

    ClazzStudent findByClazzAndStudent(@Param("clazzId") Long clazzId, @Param("studentId") Long studentId);

    int insert(ClazzStudent cs);

    int updateLeft(@Param("id") Long id, @Param("leftAt") LocalDateTime leftAt, @Param("status") String status);

    int rejoin(@Param("id") Long id, @Param("joinedAt") LocalDateTime joinedAt);

    /** 修改入班时间（补录历史数据） */
    int updateJoinedAt(@Param("id") Long id, @Param("joinedAt") LocalDateTime joinedAt);

    /** 该学员在该班、上课时刻早于指定时间的到课/考勤条数 */
    long countAttendanceBefore(@Param("clazzId") Long clazzId,
                               @Param("studentId") Long studentId,
                               @Param("at") LocalDateTime at);

    /** 应到名单：joined_at &lt;= at &lt; (left_at 或无穷) */
    List<Long> listStudentIdsAtTime(@Param("clazzId") Long clazzId, @Param("at") LocalDateTime at);

    List<Long> listClazzIdsByStudent(@Param("studentId") Long studentId);

    List<Long> listClazzIdsByTeacher(@Param("teacherId") Long teacherId);

    int countIn(@Param("clazzId") Long clazzId);

    /** 学员当前在班的班级列表（含生效扣课时），供手工课消选班（D28） */
    List<com.thunisoft.course.dto.StudentClazzView> listClazzByStudent(@Param("studentId") Long studentId);
}
