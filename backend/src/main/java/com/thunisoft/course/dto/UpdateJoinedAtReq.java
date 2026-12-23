package com.thunisoft.course.dto;


import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** 修改学员入班时间，供历史补录使用 */
@Data
public class UpdateJoinedAtReq {
    @NotNull(message = "入班时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime joinedAt;
}
