package com.thunisoft.course.controller;

import com.thunisoft.course.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/stats")
public class StatsController {

    @Autowired
    private StatsService statsService;

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return statsService.overview();
    }

    @GetMapping("/students/{id}")
    public Map<String, Object> studentStats(@PathVariable Long id) {
        return statsService.studentStats(id);
    }
}
