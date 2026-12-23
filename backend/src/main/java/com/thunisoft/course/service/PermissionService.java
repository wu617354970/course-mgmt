package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.entity.Clazz;
import com.thunisoft.course.entity.LeaveRequest;
import com.thunisoft.course.entity.Lesson;
import com.thunisoft.course.mapper.ClazzMapper;
import com.thunisoft.course.mapper.ClazzStudentMapper;
import com.thunisoft.course.mapper.LessonMapper;
import com.thunisoft.course.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 统一的「本班」范围判定（D07：老师范围 = 其任一在班班级的学员） */
@Service
public class PermissionService {

    @Autowired
    private ClazzStudentMapper clazzStudentMapper;
    @Autowired
    private ClazzMapper clazzMapper;
    @Autowired
    private LessonMapper lessonMapper;

    public Set<Long> studentClazzIds(Long studentId) {
        List<Long> ids = clazzStudentMapper.listClazzIdsByStudent(studentId);
        return new HashSet<>(ids);
    }

    public Set<Long> teacherClazzIds(Long teacherId) {
        List<Long> ids = clazzStudentMapper.listClazzIdsByTeacher(teacherId);
        return new HashSet<>(ids);
    }

    /**
     * 请假审批范围：只有被排课的老师可以处理。
     * 单课次看 lesson.teacher_id；范围请假看区间内未取消课次的授课老师。
     */
    public boolean teacherCanReviewLeave(Long teacherId, LeaveRequest lr) {
        if (teacherId == null || lr == null) {
            return false;
        }
        if (lr.getLessonId() != null) {
            Lesson lesson = lessonMapper.findById(lr.getLessonId());
            if (lesson != null) {
                return teacherId.equals(lesson.getTeacherId());
            }
            return clazzTeacherMatches(teacherId, lr.getClazzId());
        }
        List<Lesson> rangeLessons = lessonMapper.listForStudentRange(
                lr.getStudentId(), lr.getClazzId(), lr.getStartDate(), lr.getEndDate());
        if (rangeLessons != null && !rangeLessons.isEmpty()) {
            for (Lesson lesson : rangeLessons) {
                if (teacherId.equals(lesson.getTeacherId())) {
                    return true;
                }
            }
            return false;
        }
        return clazzTeacherMatches(teacherId, lr.getClazzId());
    }

    /** 课次缺失时退回班级默认授课老师 */
    private boolean clazzTeacherMatches(Long teacherId, Long clazzId) {
        if (clazzId == null) {
            return false;
        }
        Clazz clazz = clazzMapper.findById(clazzId);
        return clazz != null && teacherId.equals(clazz.getTeacherId());
    }

    /** 该学员是否在某老师的班（在班） */
    public boolean teacherCoversStudent(Long teacherId, Long studentId) {
        if (teacherId == null || studentId == null) {
            return false;
        }
        Set<Long> mine = teacherClazzIds(teacherId);
        Set<Long> his = studentClazzIds(studentId);
        for (Long id : his) {
            if (mine.contains(id)) {
                return true;
            }
        }
        return false;
    }

    public void requireStudentVisible(CurrentUser user, Long studentId) {
        if (user.isAdmin()) {
            return;
        }
        if (user.isTeacher() && teacherCoversStudent(user.getTeacherId(), studentId)) {
            return;
        }
        if (user.isStudent() && studentId.equals(user.getStudentId())) {
            return;
        }
        throw BizException.forbidden("FORBIDDEN", "无权查看该学员");
    }

    /** 管理员全部；老师须为该班授课人；学员须当前在班 */
    public void requireClazzVisible(CurrentUser user, Long clazzId) {
        if (user.isAdmin()) {
            return;
        }
        Clazz clazz = clazzMapper.findById(clazzId);
        if (clazz == null) {
            throw BizException.notFound("CLAZZ_NOT_FOUND", "班级不存在");
        }
        if (user.isTeacher() && user.getTeacherId() != null
                && user.getTeacherId().equals(clazz.getTeacherId())) {
            return;
        }
        if (user.isStudent() && studentClazzIds(user.getStudentId()).contains(clazzId)) {
            return;
        }
        throw BizException.forbidden("FORBIDDEN", "无权查看该班级");
    }

    /** 班级名单含手机号，学员不可查看同学名单 */
    public void requireClazzRosterVisible(CurrentUser user, Long clazzId) {
        if (user.isStudent()) {
            throw BizException.forbidden("FORBIDDEN", "无权查看班级学员名单");
        }
        requireClazzVisible(user, clazzId);
    }

    /** 课次详情：管理员全部；老师须为授课人；学员须在应到名单或为个人补课所属人 */
    public void requireLessonVisible(CurrentUser user, Lesson lesson) {
        if (user.isAdmin()) {
            return;
        }
        if (user.isTeacher() && user.getTeacherId() != null
                && user.getTeacherId().equals(lesson.getTeacherId())) {
            return;
        }
        if (user.isStudent() && isStudentOnLesson(user.getStudentId(), lesson)) {
            return;
        }
        throw BizException.forbidden("FORBIDDEN", "无权查看该课次");
    }

    /** 应到名单：管理员和授课老师可看；学员不可看同学名单 */
    public void requireLessonRosterVisible(CurrentUser user, Lesson lesson) {
        if (user.isStudent()) {
            throw BizException.forbidden("FORBIDDEN", "无权查看课次应到名单");
        }
        requireLessonVisible(user, lesson);
    }

    public boolean isStudentOnLesson(Long studentId, Lesson lesson) {
        if (studentId == null || lesson == null) {
            return false;
        }
        if ("MANUAL".equals(lesson.getSource())) {
            return studentId.equals(lesson.getOwnerStudentId());
        }
        LocalDateTime at = LocalDateTime.of(lesson.getLessonDate(), lesson.getStartTime());
        List<Long> roster = clazzStudentMapper.listStudentIdsAtTime(lesson.getClazzId(), at);
        return roster.contains(studentId);
    }
}
