package com.thunisoft.course.controller;

import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.service.OperationLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 操作日志查询（D03：请假改判 / 取消课次 / 调账 的审计入口） */
@RestController
@RequestMapping("/api/v1/operation-logs")
@RequireRole({"ADMIN"})
public class OperationLogController {

    @Autowired
    private OperationLogService operationLogService;

    @GetMapping
    public List<OperationLog> list(@RequestParam(required = false) String targetType,
                                   @RequestParam(required = false) Long targetId,
                                   @RequestParam(defaultValue = "50") int limit) {
        return operationLogService.list(targetType, targetId, limit);
    }
}
