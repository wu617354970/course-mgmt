package com.thunisoft.course.service;

import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.mapper.OperationLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OperationLogService {

    @Autowired
    private OperationLogMapper operationLogMapper;

    public List<OperationLog> list(String targetType, Long targetId, int limit) {
        int cap = Math.min(limit <= 0 ? 50 : limit, 200);
        if (targetType != null && targetId != null) {
            return operationLogMapper.listByTarget(targetType, targetId);
        }
        return operationLogMapper.listRecent(cap);
    }
}
