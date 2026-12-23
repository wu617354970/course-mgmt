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

public interface OperationLogMapper {
    int insert(OperationLog log);

    List<OperationLog> listByTarget(@Param("targetType") String targetType, @Param("targetId") Long targetId);

    List<OperationLog> listRecent(@Param("limit") int limit);
}
