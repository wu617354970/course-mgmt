package com.thunisoft.course.dto;


import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Data
public class JoinClazzReq {
    @NotNull(message = "学员不能为空")
    private Long studentId;

    /** 入班时间：不传则取当前时间；补录历史数据时可指定过去的时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime joinedAt;
}
