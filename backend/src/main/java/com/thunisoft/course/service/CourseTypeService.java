package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.CourseTypeReq;
import com.thunisoft.course.entity.CourseType;
import com.thunisoft.course.mapper.CourseTypeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CourseTypeService {

    @Autowired
    private CourseTypeMapper courseTypeMapper;

    public PageResult<CourseType> list(String q, String status, int offset, int limit) {
        List<CourseType> data = courseTypeMapper.list(q, status, offset, limit);
        return PageResult.of(offset, limit, courseTypeMapper.count(q, status), data);
    }

    public CourseType get(Long id) {
        CourseType c = courseTypeMapper.findById(id);
        if (c == null) {
            throw BizException.notFound("COURSE_TYPE_NOT_FOUND", "上课类型不存在");
        }
        return c;
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseType create(CourseTypeReq req) {
        if (courseTypeMapper.countByName(req.getName(), null) > 0) {
            throw BizException.conflict("COURSE_TYPE_NAME_TAKEN", "上课类型名称已存在");
        }
        CourseType c = new CourseType();
        c.setName(req.getName());
        c.setDeductHours(req.getDeductHours());
        c.setUnitPrice(req.getUnitPrice() == null ? BigDecimal.ZERO : req.getUnitPrice());
        c.setRemark(req.getRemark());
        courseTypeMapper.insert(c);
        return courseTypeMapper.findById(c.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseType patch(Long id, CourseTypeReq req) {
        get(id);
        if (req.getName() != null && courseTypeMapper.countByName(req.getName(), id) > 0) {
            throw BizException.conflict("COURSE_TYPE_NAME_TAKEN", "上课类型名称已存在");
        }
        CourseType c = new CourseType();
        c.setId(id);
        c.setName(req.getName());
        c.setDeductHours(req.getDeductHours());
        c.setUnitPrice(req.getUnitPrice());
        c.setRemark(req.getRemark());
        courseTypeMapper.update(c);
        if (req.getStatus() != null) {
            courseTypeMapper.updateStatus(id, req.getStatus());
        }
        return courseTypeMapper.findById(id);
    }
}
