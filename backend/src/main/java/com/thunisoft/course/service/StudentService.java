package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.CourseHoursView;
import com.thunisoft.course.dto.CreateAccountReq;
import com.thunisoft.course.dto.HoursReq;
import com.thunisoft.course.dto.PackageRowView;
import com.thunisoft.course.dto.StudentReq;
import com.thunisoft.course.dto.StudentView;
import com.thunisoft.course.entity.CourseType;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.entity.User;
import com.thunisoft.course.mapper.CourseTypeMapper;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.OperationLogMapper;
import com.thunisoft.course.mapper.StudentCourseHoursMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.mapper.UserMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentService {

    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private CourseTypeMapper courseTypeMapper;
    @Autowired
    private StudentCourseHoursMapper pkgMapper;
    @Autowired
    private CourseHoursService courseHoursService;

    public PageResult<StudentView> list(String q, String status, int offset, int limit, CurrentUser user) {
        List<Student> raw;
        long total;
        if (user.isAdmin()) {
            total = studentMapper.count(q, status);
            raw = studentMapper.list(q, status, offset, limit);
        } else if (user.isTeacher()) {
            total = studentMapper.countByTeacher(user.getTeacherId(), q);
            raw = studentMapper.listByTeacher(user.getTeacherId(), q, offset, limit);
        } else {
            Student s = studentMapper.findById(user.getStudentId());
            raw = new ArrayList<>();
            if (s != null) {
                raw.add(s);
            }
            total = raw.size();
        }
        return PageResult.of(offset, limit, total, withPackages(raw));
    }

    /**
     * 学员列表（D31）：**一个课时包一行**，学员维度分页。
     *
     * 为什么不再一人一行：数学 1 课时与英语 1 课时单价不同、余额不共享，
     * 相加出来的「累计充值 18 / 剩余合计 12」没有业务含义。
     * 没有课时包的学员也占一行（hasPackage=false），否则新增学员会在列表里凭空消失。
     */
    public PageResult<PackageRowView> packageRows(String q, String status, int offset, int limit,
                                                 CurrentUser user) {
        List<Student> raw;
        long total;
        if (user.isAdmin()) {
            total = studentMapper.count(q, status);
            raw = studentMapper.list(q, status, offset, limit);
        } else if (user.isTeacher()) {
            total = studentMapper.countByTeacher(user.getTeacherId(), q);
            raw = studentMapper.listByTeacher(user.getTeacherId(), q, offset, limit);
        } else {
            Student s = studentMapper.findById(user.getStudentId());
            raw = new ArrayList<>();
            if (s != null) {
                raw.add(s);
            }
            total = raw.size();
        }

        List<PackageRowView> rows = new ArrayList<>();
        if (raw.isEmpty()) {
            return PageResult.of(offset, limit, total, rows);
        }
        List<Long> ids = new ArrayList<>();
        for (Student s : raw) {
            ids.add(s.getId());
        }
        List<CourseHoursView> pkgs = pkgMapper.listByStudentIds(ids);
        Map<Long, List<CourseHoursView>> byStudent = new LinkedHashMap<>();
        if (pkgs != null) {
            for (CourseHoursView v : pkgs) {
                courseHoursService.decorate(v);
                byStudent.computeIfAbsent(v.getStudentId(), k -> new ArrayList<>()).add(v);
            }
        }
        for (Student s : raw) {
            List<CourseHoursView> mine = byStudent.getOrDefault(s.getId(), new ArrayList<>());
            if (mine.isEmpty()) {
                rows.add(toRow(s, null));
            } else {
                for (CourseHoursView p : mine) {
                    rows.add(toRow(s, p));
                }
            }
        }
        return PageResult.of(offset, limit, total, rows);
    }

    private PackageRowView toRow(Student s, CourseHoursView p) {
        PackageRowView r = new PackageRowView();
        r.setStudentId(s.getId());
        r.setStudentName(s.getName());
        r.setPhone(s.getPhone());
        r.setStatus(s.getStatus());
        r.setHasPackage(p != null);
        if (p != null) {
            r.setPackageId(p.getId());
            r.setCourseTypeId(p.getCourseTypeId());
            r.setCourseTypeName(p.getCourseTypeName());
            r.setUnitPrice(p.getUnitPrice());
            r.setDeductHours(p.getDeductHours());
            r.setTotalHours(p.getTotalHours());
            r.setRemainHours(p.getRemainHours());
            r.setTotalAmount(p.getTotalAmount());
            r.setAvgPrice(p.getAvgPrice());
            r.setRemainAmount(p.getRemainAmount());
        }
        return r;
    }

    public StudentView get(Long id) {
        Student s = studentMapper.findById(id);
        if (s == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        List<StudentView> one = withPackages(java.util.Collections.singletonList(s));
        return one.get(0);
    }

    /** 单学员的课时包（详情页 / 充课时弹窗用） */
    public List<CourseHoursView> packages(Long id) {
        get(id);
        return courseHoursService.listPackages(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public Student create(StudentReq req) {
        Student s = new Student();
        s.setName(req.getName());
        s.setPhone(req.getPhone());
        studentMapper.insert(s);
        return studentMapper.findById(s.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Student patch(Long id, StudentReq req) {
        Student s = getEntity(id);
        Student upd = new Student();
        upd.setId(id);
        upd.setName(req.getName());
        upd.setPhone(req.getPhone());
        studentMapper.update(upd);
        if (req.getStatus() != null && !req.getStatus().equals(s.getStatus())) {
            studentMapper.updateStatus(id, req.getStatus());
            User u = userMapper.findByStudentId(id);
            if (u != null) {
                userMapper.updateStatus(u.getId(), req.getStatus());
            }
        }
        return studentMapper.findById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public User createAccount(Long studentId, CreateAccountReq req) {
        getEntity(studentId);
        if (userMapper.findByStudentId(studentId) != null) {
            throw BizException.conflict("ACCOUNT_EXISTS", "该学员已有登录账号");
        }
        if (userMapper.findByUsername(req.getUsername()) != null) {
            throw BizException.conflict("USERNAME_TAKEN", "登录名已被占用");
        }
        User u = new User();
        u.setUsername(req.getUsername());
        u.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        u.setRole("STUDENT");
        u.setStudentId(studentId);
        userMapper.insert(u);
        return userMapper.findById(u.getId());
    }

    /**
     * 充课时（D29 按课程分账 / D31 按单价计金额）——只加这一个课程包，
     * total_hours 与 remain_hours 同增，同时累加 total_amount，写 TOP_UP 流水（带金额与单价快照）。
     */
    @Transactional(rollbackFor = Exception.class)
    public StudentView topUp(Long studentId, HoursReq req) {
        getEntity(studentId);
        CourseType ct = requireCourse(req.getCourseTypeId());
        BigDecimal hours = req.getHours();
        if (hours == null || hours.compareTo(BigDecimal.ZERO) <= 0) {
            throw BizException.badRequest("INVALID_HOURS", "充值课时必须大于 0");
        }
        BigDecimal price = req.getUnitPrice() != null
                ? req.getUnitPrice()
                : (ct.getUnitPrice() == null ? BigDecimal.ZERO : ct.getUnitPrice());
        if (price.compareTo(BigDecimal.ZERO) < 0) {
            throw BizException.badRequest("INVALID_UNIT_PRICE", "单价不能为负");
        }
        BigDecimal amount = hours.multiply(price).setScale(2, RoundingMode.HALF_UP);

        CurrentUser cu = UserContext.require();
        LocalDateTime paidAt = resolvePaidAt(req.getPaidAt());
        // D32：充值同时写入有效期（不传默认 12 个月；0 = 永久）；补录时从缴费日起算
        BigDecimal after = courseHoursService.applyTopUp(
                studentId, req.getCourseTypeId(), hours, amount, req.getValidMonths(), paidAt);

        HourLedger l = new HourLedger();
        l.setStudentId(studentId);
        l.setCourseTypeId(req.getCourseTypeId());
        l.setChangeHours(hours);
        l.setBalanceAfter(after);
        l.setAmount(amount);
        l.setUnitPrice(price);
        l.setType("TOP_UP");
        l.setRemark(req.getRemark() == null
                ? "充值 " + hours.stripTrailingZeros().toPlainString() + " 课时 @"
                  + price.stripTrailingZeros().toPlainString() + " 元"
                : req.getRemark());
        l.setOperatorId(cu.getUserId());
        l.setCreatedAt(paidAt);
        ledgerMapper.insert(l);
        return get(studentId);
    }

    /**
     * 调账（D29 指定课程 / D31 正数按挂牌单价计入金额）：正数 total 同增；负数只减 remain。
     */
    @Transactional(rollbackFor = Exception.class)
    public StudentView adjust(Long studentId, HoursReq req) {
        getEntity(studentId);
        CourseType ct = requireCourse(req.getCourseTypeId());
        BigDecimal hours = req.getHours();
        if (hours == null || hours.compareTo(BigDecimal.ZERO) == 0) {
            throw BizException.badRequest("INVALID_HOURS", "调账课时不能为 0");
        }
        CurrentUser cu = UserContext.require();
        boolean grow = hours.compareTo(BigDecimal.ZERO) > 0;
        BigDecimal price = req.getUnitPrice() != null
                ? req.getUnitPrice()
                : (ct.getUnitPrice() == null ? BigDecimal.ZERO : ct.getUnitPrice());
        BigDecimal amount = grow ? hours.multiply(price).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal after = courseHoursService.applyDelta(
                studentId, req.getCourseTypeId(), hours, amount, grow);

        HourLedger l = new HourLedger();
        l.setStudentId(studentId);
        l.setCourseTypeId(req.getCourseTypeId());
        l.setChangeHours(hours);
        l.setBalanceAfter(after);
        l.setAmount(amount);
        l.setUnitPrice(grow ? price : null);
        l.setType("ADJUST");
        l.setRemark(req.getRemark() == null ? "管理员调账" : req.getRemark());
        l.setOperatorId(cu.getUserId());
        ledgerMapper.insert(l);

        OperationLog log = new OperationLog();
        log.setUserId(cu.getUserId());
        log.setAction("ADJUST_HOURS");
        log.setTargetType("STUDENT");
        log.setTargetId(studentId);
        log.setDetail("调账 " + hours.toPlainString() + " 课时（课程#" + req.getCourseTypeId()
                + "），该课程变动后余额 " + after.toPlainString());
        operationLogMapper.insert(log);

        return get(studentId);
    }

    private CourseType requireCourse(Long courseTypeId) {
        if (courseTypeId == null) {
            throw BizException.badRequest("COURSE_TYPE_REQUIRED", "请先选择课程（课时按课程分账）");
        }
        CourseType ct = courseTypeMapper.findById(courseTypeId);
        if (ct == null) {
            throw BizException.badRequest("COURSE_TYPE_NOT_FOUND", "课程不存在：" + courseTypeId);
        }
        return ct;
    }

    private Student getEntity(Long id) {
        Student s = studentMapper.findById(id);
        if (s == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        return s;
    }

    /** 批量挂课时包（一次 IN 查询，避免列表页 N+1） */
    private List<StudentView> withPackages(List<Student> students) {
        List<StudentView> out = new ArrayList<>();
        if (students == null || students.isEmpty()) {
            return out;
        }
        List<Long> ids = new ArrayList<>();
        for (Student s : students) {
            ids.add(s.getId());
        }
        List<CourseHoursView> pkgs = pkgMapper.listByStudentIds(ids);
        Map<Long, List<CourseHoursView>> byStudent = new LinkedHashMap<>();
        if (pkgs != null) {
            for (CourseHoursView v : pkgs) {
                byStudent.computeIfAbsent(v.getStudentId(), k -> new ArrayList<>()).add(v);
            }
        }
        for (Student s : students) {
            StudentView v = new StudentView();
            v.setId(s.getId());
            v.setName(s.getName());
            v.setPhone(s.getPhone());
            v.setStatus(s.getStatus());
            v.setTotalHours(s.getTotalHours());
            v.setRemainHours(s.getRemainHours());
            v.setCreatedAt(s.getCreatedAt());
            List<CourseHoursView> mine = byStudent.getOrDefault(s.getId(), new ArrayList<>());
            for (CourseHoursView p : mine) {
                courseHoursService.decorate(p);
            }
            v.setPackages(mine);
            v.setHoursSummary(courseHoursService.summaryOf(mine));
            out.add(v);
        }
        return out;
    }

    private String fmt(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }

    /** 缴费时间：不传取当前；不允许填到未来 */
    private LocalDateTime resolvePaidAt(LocalDateTime paidAt) {
        LocalDateTime at = paidAt == null ? LocalDateTime.now() : paidAt;
        if (at.isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw BizException.badRequest("PAID_AT_IN_FUTURE", "缴费时间不能晚于当前时间");
        }
        return at;
    }
}
