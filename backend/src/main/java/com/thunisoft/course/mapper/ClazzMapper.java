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

public interface ClazzMapper {
    List<Clazz> list(@Param("teacherId") Long teacherId, @Param("q") String q,
                     @Param("status") String status, @Param("offset") int offset, @Param("limit") int limit);

    long count(@Param("teacherId") Long teacherId, @Param("q") String q, @Param("status") String status);

    Clazz findById(@Param("id") Long id);

    int insert(Clazz c);

    int update(Clazz c);

    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
