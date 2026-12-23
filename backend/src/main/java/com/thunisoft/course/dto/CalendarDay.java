package com.thunisoft.course.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/** 日历的一天 */
@Data
public class CalendarDay {
    private LocalDate date;
    private List<CalendarItem> items;

    public CalendarDay() {
    }

    public CalendarDay(LocalDate date, List<CalendarItem> items) {
        this.date = date;
        this.items = items;
    }
}
