package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.CreateAccountReq;
import com.thunisoft.course.dto.TeacherReq;
import com.thunisoft.course.entity.Teacher;
import com.thunisoft.course.entity.User;
import com.thunisoft.course.mapper.TeacherMapper;
import com.thunisoft.course.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TeacherService {

    @Autowired
    private TeacherMapper teacherMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;

    public PageResult<Teacher> list(String q, String status, int offset, int limit) {
        List<Teacher> data = teacherMapper.list(q, status, offset, limit);
        long total = teacherMapper.count(q, status);
        return PageResult.of(offset, limit, total, data);
    }

    public Teacher get(Long id) {
        Teacher t = teacherMapper.findById(id);
        if (t == null) {
            throw BizException.notFound("TEACHER_NOT_FOUND", "老师不存在");
        }
        return t;
    }

    @Transactional(rollbackFor = Exception.class)
    public Teacher create(TeacherReq req) {
        Teacher t = new Teacher();
        t.setName(req.getName());
        t.setPhone(req.getPhone());
        t.setCompany(req.getCompany());
        teacherMapper.insert(t);
        return teacherMapper.findById(t.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Teacher patch(Long id, TeacherReq req) {
        Teacher t = get(id);
        Teacher upd = new Teacher();
        upd.setId(id);
        upd.setName(req.getName());
        upd.setPhone(req.getPhone());
        upd.setCompany(req.getCompany());
        teacherMapper.update(upd);
        if (req.getStatus() != null && !req.getStatus().equals(t.getStatus())) {
            teacherMapper.updateStatus(id, req.getStatus());
            User u = userMapper.findByTeacherId(id);
            if (u != null) {
                userMapper.updateStatus(u.getId(), req.getStatus());
            }
        }
        return teacherMapper.findById(id);
    }

    /** D16：独立开账号动作，主数据 CRUD 不接收密码 */
    @Transactional(rollbackFor = Exception.class)
    public User createAccount(Long teacherId, CreateAccountReq req) {
        get(teacherId);
        if (userMapper.findByTeacherId(teacherId) != null) {
            throw BizException.conflict("ACCOUNT_EXISTS", "该老师已有登录账号");
        }
        if (userMapper.findByUsername(req.getUsername()) != null) {
            throw BizException.conflict("USERNAME_TAKEN", "登录名已被占用");
        }
        User u = new User();
        u.setUsername(req.getUsername());
        u.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        u.setRole("TEACHER");
        u.setTeacherId(teacherId);
        userMapper.insert(u);
        return userMapper.findById(u.getId());
    }
}
