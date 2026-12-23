package com.thunisoft.course.dto;


import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class PatchLessonReq {
    private Long teacherId;
    private LocalDate lessonDate;
    private LocalTime startTime;
    private LocalTime endTime;
    /** 传 CANCELLED 表示取消课次（走冲正流程） */
    private String status;
}
