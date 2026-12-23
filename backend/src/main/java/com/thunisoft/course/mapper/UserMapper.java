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

public interface UserMapper {
    User findByUsername(@Param("username") String username);

    User findById(@Param("id") Long id);

    User findByTeacherId(@Param("teacherId") Long teacherId);

    User findByStudentId(@Param("studentId") Long studentId);

    int insert(User u);

    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);

    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
