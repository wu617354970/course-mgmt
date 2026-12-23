package com.thunisoft.course.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 法定节假日（D35）：批量排课默认跳过这些日期 */
@Data
public class Holiday {
    private Long id;
    private LocalDate holidayDate;
    private String name;
    private LocalDateTime createdAt;
}
