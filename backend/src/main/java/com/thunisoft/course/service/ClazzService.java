package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.ClazzReq;
import com.thunisoft.course.dto.ClazzStudentView;
import com.thunisoft.course.dto.JoinClazzReq;
import com.thunisoft.course.entity.Clazz;
import com.thunisoft.course.entity.ClazzStudent;
import com.thunisoft.course.entity.CourseType;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.entity.Teacher;
import com.thunisoft.course.mapper.ClazzMapper;
import com.thunisoft.course.mapper.ClazzStudentMapper;
import com.thunisoft.course.mapper.CourseTypeMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.mapper.TeacherMapper;
import com.thunisoft.course.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ClazzService {

    @Autowired
    private ClazzMapper clazzMapper;
    @Autowired
    private ClazzStudentMapper clazzStudentMapper;
    @Autowired
    private CourseTypeMapper courseTypeMapper;
    @Autowired
    private TeacherMapper teacherMapper;
    @Autowired
    private StudentMapper studentMapper;

    public PageResult<Clazz> list(String q, String status, int offset, int limit, CurrentUser user) {
        if (user.isAdmin()) {
            return PageResult.of(offset, limit, clazzMapper.count(null, q, status),
                    clazzMapper.list(null, q, status, offset, limit));
        }
        if (user.isTeacher()) {
            return PageResult.of(offset, limit, clazzMapper.count(user.getTeacherId(), q, status),
                    clazzMapper.list(user.getTeacherId(), q, status, offset, limit));
        }
        List<Long> ids = clazzStudentMapper.listClazzIdsByStudent(user.getStudentId());
        List<Clazz> mine = new ArrayList<>();
        for (Long id : ids) {
            Clazz c = clazzMapper.findById(id);
            if (c != null) {
                mine.add(c);
            }
        }
        return PageResult.of(0, mine.size(), mine.size(), mine);
    }

    public Clazz get(Long id) {
        Clazz c = clazzMapper.findById(id);
        if (c == null) {
            throw BizException.notFound("CLAZZ_NOT_FOUND", "班级不存在");
        }
        return c;
    }

    @Transactional(rollbackFor = Exception.class)
    public Clazz create(ClazzReq req) {
        CourseType ct = courseTypeMapper.findById(req.getCourseTypeId());
        if (ct == null) {
            throw BizException.badRequest("COURSE_TYPE_NOT_FOUND", "上课类型不存在");
        }
        Teacher t = teacherMapper.findById(req.getTeacherId());
        if (t == null) {
            throw BizException.badRequest("TEACHER_NOT_FOUND", "授课老师不存在");
        }
        Clazz c = new Clazz();
        c.setName(req.getName());
        c.setCourseTypeId(req.getCourseTypeId());
        c.setTeacherId(req.getTeacherId());
        c.setDeductHours(req.getDeductHours());
        clazzMapper.insert(c);
        return clazzMapper.findById(c.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Clazz patch(Long id, ClazzReq req) {
        get(id);
        Clazz c = new Clazz();
        c.setId(id);
        c.setName(req.getName());
        c.setCourseTypeId(req.getCourseTypeId());
        c.setTeacherId(req.getTeacherId());
        c.setDeductHours(req.getDeductHours());
        clazzMapper.update(c);
        if (req.getStatus() != null) {
            clazzMapper.updateStatus(id, req.getStatus());
        }
        return clazzMapper.findById(id);
    }

    public List<ClazzStudentView> roster(Long clazzId) {
        get(clazzId);
        return clazzStudentMapper.listByClazzId(clazzId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ClazzStudentView join(Long clazzId, JoinClazzReq req) {
        Long studentId = req.getStudentId();
        LocalDateTime joinedAt = resolveJoinedAt(req.getJoinedAt());
        Clazz c = get(clazzId);
        if ("DISABLED".equals(c.getStatus())) {
            throw BizException.conflict("CLAZZ_DISABLED", "班级已停用，不能入班");
        }
        Student s = studentMapper.findById(studentId);
        if (s == null) {
            throw BizException.badRequest("STUDENT_NOT_FOUND", "学员不存在");
        }
        if ("DISABLED".equals(s.getStatus())) {
            throw BizException.conflict("STUDENT_DISABLED", "学员已停用，不能入班");
        }
        ClazzStudent exist = clazzStudentMapper.findByClazzAndStudent(clazzId, studentId);
        if (exist != null) {
            if (exist.getLeftAt() == null) {
                throw BizException.conflict("ALREADY_IN_CLAZZ", "该学员已在此班");
            }
            clazzStudentMapper.rejoin(exist.getId(), joinedAt);
        } else {
            ClazzStudent cs = new ClazzStudent();
            cs.setClazzId(clazzId);
            cs.setStudentId(studentId);
            cs.setJoinedAt(joinedAt);
            cs.setLeftAt(null);
            cs.setStatus("IN");
            clazzStudentMapper.insert(cs);
        }
        return findRosterRow(clazzId, studentId);
    }

    /**
     * 修改入班时间，供客户把历史入班记录补回来。
     * 入班时间后移时，不能把已经发生的上课记录甩到入班之前。
     */
    @Transactional(rollbackFor = Exception.class)
    public ClazzStudentView updateJoinedAt(Long clazzId, Long studentId, LocalDateTime joinedAt) {
        get(clazzId);
        ClazzStudent cs = clazzStudentMapper.findByClazzAndStudent(clazzId, studentId);
        if (cs == null) {
            throw BizException.notFound("CLAZZ_STUDENT_NOT_FOUND", "该学员不在此班名单中");
        }
        LocalDateTime next = resolveJoinedAt(joinedAt);
        if (cs.getLeftAt() != null && !next.isBefore(cs.getLeftAt())) {
            throw BizException.badRequest("JOINED_AT_AFTER_LEFT", "入班时间必须早于退班时间");
        }
        if (cs.getJoinedAt() != null && next.isAfter(cs.getJoinedAt())
                && clazzStudentMapper.countAttendanceBefore(clazzId, studentId, next) > 0) {
            throw BizException.conflict("JOINED_AT_HAS_LESSON",
                    "该学员在新入班时间之前已有上课记录，不能把入班时间改晚");
        }
        clazzStudentMapper.updateJoinedAt(cs.getId(), next);
        return findRosterRow(clazzId, studentId);
    }

    /** 入班时间：不传取当前；不允许填到未来 */
    private LocalDateTime resolveJoinedAt(LocalDateTime joinedAt) {
        LocalDateTime at = joinedAt == null ? LocalDateTime.now() : joinedAt;
        if (at.isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw BizException.badRequest("JOINED_AT_IN_FUTURE", "入班时间不能晚于当前时间");
        }
        return at;
    }

    private ClazzStudentView findRosterRow(Long clazzId, Long studentId) {
        for (ClazzStudentView v : clazzStudentMapper.listByClazzId(clazzId)) {
            if (v.getStudentId().equals(studentId)) {
                return v;
            }
        }
        throw BizException.notFound("CLAZZ_STUDENT_NOT_FOUND", "入班后查询失败");
    }

    @Transactional(rollbackFor = Exception.class)
    public void leave(Long clazzId, Long studentId) {
        get(clazzId);
        ClazzStudent cs = clazzStudentMapper.findByClazzAndStudent(clazzId, studentId);
        if (cs == null || cs.getLeftAt() != null) {
            throw BizException.conflict("NOT_IN_CLAZZ", "该学员不在此班");
        }
        clazzStudentMapper.updateLeft(cs.getId(), LocalDateTime.now(), "OUT");
    }
}
