package com.thunisoft.course.service;

import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.MakeupCreditView;
import com.thunisoft.course.entity.Lesson;
import com.thunisoft.course.entity.MakeupCredit;
import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.mapper.MakeupCreditMapper;
import com.thunisoft.course.mapper.OperationLogMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 补课凭证（D33）—— 解决「请假这一节课到底去哪了」。
 *
 * 行业做法（也是这里的选择）：请假审批通过时，给受影响的每节课挂一张额度凭证，
 * 学员名下就有一笔「还欠我一节课」的账。补课时用凭证核销，不再扣课时余额。
 *
 * 为什么必须落表而不是靠「考勤=LEAVE」反推：
 *   1. LEAVE 是考勤状态，会被改判（老师标错、管理员改签到），凭证要独立留痕；
 *   2. 凭证有有效期，会过期作废，需要被主动盘点；
 *   3. 家长问「还剩几次补课」时，答案要能一秒查出来，而不是逐个课次算。
 */
@Service
public class MakeupCreditService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    /** D33：补课凭证默认有效期（月） */
    public static final int DEFAULT_VALID_MONTHS = 6;

    @Autowired
    private MakeupCreditMapper makeupMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;

    /**
     * 请假审批通过时调用：为受影响的课次生成凭证（幂等）。
     * 同一学员 + 同一课次只会有一张（库上唯一键兜底）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateForLesson(Long studentId, Long leaveRequestId, Lesson lesson) {
        if (lesson == null || lesson.getDeductHours() == null
                || lesson.getDeductHours().compareTo(ZERO) <= 0) {
            return;
        }
        if (makeupMapper.findByStudentAndSource(studentId, lesson.getId()) != null) {
            return;
        }
        MakeupCredit c = new MakeupCredit();
        c.setStudentId(studentId);
        c.setCourseTypeId(lesson.getCourseTypeId());
        c.setSourceLessonId(lesson.getId());
        c.setLeaveRequestId(leaveRequestId);
        c.setHours(lesson.getDeductHours());
        c.setStatus("OPEN");
        c.setExpireDate(LocalDate.now().plusMonths(DEFAULT_VALID_MONTHS));
        c.setRemark("请假生成待补课时");
        try {
            makeupMapper.insert(c);
        } catch (DuplicateKeyException dup) {
            // 并发重复生成：唯一键挡掉，视为已存在
        }
    }

    /** 请假被驳回 / 改判为驳回：把还开着的凭证作废（已核销的不动，另行审计） */
    @Transactional(rollbackFor = Exception.class)
    public void voidForLesson(Long studentId, Long sourceLessonId, String remark) {
        makeupMapper.voidBySource(studentId, sourceLessonId, remark);
    }

    public MakeupCreditView findBySource(Long studentId, Long sourceLessonId) {
        return makeupMapper.findByStudentAndSource(studentId, sourceLessonId);
    }

    public MakeupCreditView findByUsedLesson(Long studentId, Long usedLessonId) {
        return makeupMapper.findByUsedLesson(studentId, usedLessonId);
    }

    /** 取消补课课次：已核销凭证恢复为未使用 */
    @Transactional(rollbackFor = Exception.class)
    public void reopenByUsedLesson(Long usedLessonId, String remark) {
        makeupMapper.reopenByUsedLesson(usedLessonId, remark);
    }

    /** 退费审批通过：作废该课程全部未使用凭证 */
    @Transactional(rollbackFor = Exception.class)
    public void voidOpenByCourse(Long studentId, Long courseTypeId, String remark) {
        makeupMapper.voidOpenByStudentAndCourse(studentId, courseTypeId, remark);
    }

    /** 删除课次时清掉以来源课次挂出的凭证 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteBySourceLesson(Long lessonId) {
        makeupMapper.deleteBySourceLesson(lessonId);
    }

    public List<MakeupCreditView> list(Long studentId, String status) {
        List<MakeupCreditView> list = makeupMapper.listByStudent(studentId, status);
        for (MakeupCreditView v : list) {
            LocalDate exp = v.getExpireDate();
            v.setDaysToExpire(exp == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), exp));
        }
        return list;
    }

    /** 按 id 取（供手工课消先校验课程归属，再决定是否核销） */
    public MakeupCreditView find(Long id) {
        return makeupMapper.findById(id);
    }

    /** 待补课时合计（只算 OPEN 且未失效） */
    public BigDecimal sumOpen(Long studentId) {
        BigDecimal v = makeupMapper.sumOpenHours(studentId);
        return v == null ? ZERO : v;
    }

    /**
     * 核销一张凭证（补课登记时调用）。
     * 校验链：存在 → 属于该学员 → 仍 OPEN → 未过期 → 乐观更新成功。
     */
    @Transactional(rollbackFor = Exception.class)
    public MakeupCreditView consume(Long studentId, Long creditId, Long usedLessonId,
                                    Long courseTypeId, BigDecimal deductHours) {
        MakeupCreditView c = makeupMapper.findById(creditId);
        if (c == null) {
            throw BizException.notFound("MAKEUP_NOT_FOUND", "补课凭证不存在");
        }
        if (!studentId.equals(c.getStudentId())) {
            throw BizException.badRequest("MAKEUP_NOT_OWNED", "该补课凭证不属于此学员");
        }
        if (!"OPEN".equals(c.getStatus())) {
            throw BizException.conflict("MAKEUP_NOT_OPEN", "该补课凭证已使用或已作废");
        }
        if (c.getExpireDate() != null && c.getExpireDate().isBefore(LocalDate.now())) {
            throw BizException.conflict("MAKEUP_EXPIRED",
                    "该补课凭证已于 " + c.getExpireDate() + " 失效，不可再用");
        }
        if (courseTypeId != null && !courseTypeId.equals(c.getCourseTypeId())) {
            throw BizException.badRequest("MAKEUP_COURSE_MISMATCH",
                    "该补课凭证属于「" + c.getCourseTypeName() + "」，与本次补课课程不一致");
        }
        if (deductHours != null && c.getHours() != null
                && c.getHours().compareTo(deductHours) != 0) {
            throw BizException.badRequest("MAKEUP_HOURS_MISMATCH",
                    "凭证课时与本次补课不一致，不能核销");
        }
        if (makeupMapper.markUsed(creditId, usedLessonId) != 1) {
            throw BizException.conflict("MAKEUP_NOT_OPEN", "该补课凭证状态已变更，请刷新后重试");
        }
        CurrentUser me = UserContext.require();
        OperationLog log = new OperationLog();
        log.setUserId(me.getUserId());
        log.setAction("MAKEUP_CONSUMED");
        log.setTargetType("LESSON");
        log.setTargetId(usedLessonId == null ? 0L : usedLessonId);
        log.setDetail("补课核销：学员#" + studentId + " 凭证#" + creditId
                + "（" + c.getCourseTypeName() + " " + c.getHours() + " 课时，来源课次#"
                + c.getSourceLessonId() + "），不扣余额");
        operationLogMapper.insert(log);
        return makeupMapper.findById(creditId);
    }
}
