package com.thunisoft.course.mapper;

import com.thunisoft.course.entity.Holiday;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/** 法定节假日（D35） */
@Mapper
public interface HolidayMapper {

    /** 取区间内的节假日（批量排课用来跳日期） */
    List<Holiday> listBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    List<Holiday> listAll();

    int insert(Holiday h);
}
