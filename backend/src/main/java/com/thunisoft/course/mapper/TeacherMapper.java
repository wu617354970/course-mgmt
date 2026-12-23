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

public interface TeacherMapper {
    List<Teacher> list(@Param("q") String q, @Param("status") String status,
                       @Param("offset") int offset, @Param("limit") int limit);

    long count(@Param("q") String q, @Param("status") String status);

    Teacher findById(@Param("id") Long id);

    int insert(Teacher t);

    int update(Teacher t);

    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
