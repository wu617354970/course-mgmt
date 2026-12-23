package com.thunisoft.course.dto;


import lombok.Data;

import java.math.BigDecimal;

/** 课次应到名单行：学员 + 已有考勤 + 请假情况 */
@Data
public class RosterRow {
    private Long studentId;
    private String name;
    private BigDecimal remainHours;
    private String attendanceStatus;
    private String leaveStatus;
    private Boolean lowHours;
}
