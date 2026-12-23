package com.thunisoft.course.dto;


import lombok.Data;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
public class BatchCreateLessonReq {
    @NotNull(message = "班级不能为空")
    private Long clazzId;
    /** 不传则用班级默认老师 */
    private Long teacherId;
    @NotNull(message = "开始日期不能为空")
    private LocalDate fromDate;
    @NotNull(message = "结束日期不能为空")
    private LocalDate toDate;
    /** 1=周一 ... 7=周日 */
    @NotEmpty(message = "星期不能为空")
    private List<Integer> weekdays;
    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;
    @NotNull(message = "结束时间不能为空")
    private LocalTime endTime;
    /**
     * 是否跳过法定节假日（D35）：不传 = 跳过（默认）；传 false 才把节假日也排进去。
     * 因为“每周六上课”遇上元旦周末不应该生成课次，默认跳过才符合实际。
     */
    private Boolean skipHolidays;
}
