package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.util.List;

@Data
public class AttendanceReq {
    @NotEmpty(message = "点名项不能为空")
    @Valid
    private List<AttendanceItem> items;
}
