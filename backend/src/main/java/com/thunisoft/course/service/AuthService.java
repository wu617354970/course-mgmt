package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.ChangePasswordReq;
import com.thunisoft.course.dto.LoginReq;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.entity.Teacher;
import com.thunisoft.course.entity.User;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.mapper.TeacherMapper;
import com.thunisoft.course.mapper.UserMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.JwtUtil;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private TeacherMapper teacherMapper;
    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtUtil jwtUtil;

    public Map<String, Object> login(LoginReq req) {
        User user = userMapper.findByUsername(req.getUsername());
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw BizException.unauthorized("INVALID_CREDENTIALS", "用户名或密码错误");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw BizException.unauthorized("ACCOUNT_DISABLED", "账号已停用，请联系管理员");
        }
        CurrentUser cu = new CurrentUser();
        cu.setUserId(user.getId());
        cu.setUsername(user.getUsername());
        cu.setRole(user.getRole());
        cu.setTeacherId(user.getTeacherId());
        cu.setStudentId(user.getStudentId());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", jwtUtil.create(cu));
        res.put("role", user.getRole());
        res.put("userId", user.getId());
        res.put("username", user.getUsername());
        res.put("displayName", displayName(user));
        res.put("teacherId", user.getTeacherId());
        res.put("studentId", user.getStudentId());
        return res;
    }

    private String displayName(User user) {
        if (user.getTeacherId() != null) {
            Teacher t = teacherMapper.findById(user.getTeacherId());
            if (t != null) {
                if (t.getCompany() != null && t.getCompany().trim().length() > 0) {
                    return t.getName() + " · " + t.getCompany();
                }
                return t.getName();
            }
        }
        if (user.getStudentId() != null) {
            Student s = studentMapper.findById(user.getStudentId());
            if (s != null) {
                return s.getName();
            }
        }
        return "管理员";
    }

    public Map<String, Object> me() {
        CurrentUser cu = UserContext.require();
        User user = userMapper.findById(cu.getUserId());
        if (user == null) {
            throw BizException.unauthorized("UNAUTHORIZED", "账号不存在");
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("userId", user.getId());
        res.put("username", user.getUsername());
        res.put("role", user.getRole());
        res.put("displayName", displayName(user));
        res.put("teacherId", user.getTeacherId());
        res.put("studentId", user.getStudentId());
        res.put("status", user.getStatus());
        return res;
    }

    public void changePassword(ChangePasswordReq req) {
        CurrentUser cu = UserContext.require();
        User user = userMapper.findById(cu.getUserId());
        if (user == null) {
            throw BizException.unauthorized("UNAUTHORIZED", "账号不存在");
        }
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPasswordHash())) {
            throw BizException.badRequest("OLD_PASSWORD_MISMATCH", "原密码不正确");
        }
        userMapper.updatePassword(user.getId(), passwordEncoder.encode(req.getNewPassword()));
    }
}
