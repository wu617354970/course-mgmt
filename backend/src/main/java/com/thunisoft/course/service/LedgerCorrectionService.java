package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.UpdateLedgerReq;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.Lesson;
import com.thunisoft.course.mapper.AttendanceMapper;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.LessonMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 管理员纠正登记错误：修改或删除流水，并同步课时包、金额和关联上课记录。
 */
@Service
public class LedgerCorrectionService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private CourseHoursService courseHoursService;
    @Autowired
    private LessonMapper lessonMapper;
    @Autowired
    private AttendanceMapper attendanceMapper;

    @Transactional(rollbackFor = Exception.class)
    public HourLedger update(Long ledgerId, UpdateLedgerReq req) {
        HourLedger row = requireEditable(ledgerId);
        assertNoLinkedReversal(row);
        Long oldCourseId = row.getCourseTypeId();
        BigDecimal newChange = toChangeHours(row.getType(), req.getHours());
        Long newCourseId = resolveCourseId(row, req.getCourseTypeId());
        BigDecimal newPrice = resolvePrice(row, req, newChange);
        BigDecimal newAmount = resolveAmount(row.getType(), newChange, newPrice);
        LocalDateTime occurredAt = resolveOccurredAt(req.getOccurredAt(), row.getCreatedAt());

        // 先按旧账冲回，再按新账重记，避免直接改数字把余额算乱
        reverseEffect(row);
        applyEffect(row.getStudentId(), newCourseId, row.getType(), newChange, newAmount);

        row.setCourseTypeId(newCourseId);
        row.setChangeHours(newChange);
        row.setAmount(newAmount);
        row.setUnitPrice(newPrice);
        row.setRemark(req.getRemark() == null ? row.getRemark() : req.getRemark());
        row.setCreatedAt(occurredAt);
        ledgerMapper.updateCorrection(row);

        if ("CONSUME".equals(row.getType())) {
            syncManualLesson(row, req, newChange.abs());
        }
        recomputeBalances(row.getStudentId(), oldCourseId);
        if (!oldCourseId.equals(newCourseId)) {
            recomputeBalances(row.getStudentId(), newCourseId);
        }
        if ("TOP_UP".equals(row.getType())) {
            courseHoursService.recomputeExpireFromTopUps(row.getStudentId(), oldCourseId);
            if (!oldCourseId.equals(newCourseId)) {
                courseHoursService.recomputeExpireFromTopUps(row.getStudentId(), newCourseId);
            }
        }
        return ledgerMapper.findById(ledgerId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long ledgerId) {
        HourLedger row = requireEditable(ledgerId);
        assertNoLinkedReversal(row);
        Long oldCourseId = row.getCourseTypeId();
        reverseEffect(row);
        ledgerMapper.deleteById(ledgerId);
        if ("CONSUME".equals(row.getType())) {
            cleanupConsumeLinks(row);
        }
        recomputeBalances(row.getStudentId(), oldCourseId);
        if ("TOP_UP".equals(row.getType())) {
            courseHoursService.recomputeExpireFromTopUps(row.getStudentId(), oldCourseId);
        }
    }

    private HourLedger requireEditable(Long ledgerId) {
        HourLedger row = ledgerMapper.findById(ledgerId);
        if (row == null) {
            throw BizException.notFound("LEDGER_NOT_FOUND", "流水不存在");
        }
        String type = row.getType();
        if (!"TOP_UP".equals(type) && !"ADJUST".equals(type) && !"CONSUME".equals(type)) {
            throw BizException.badRequest("LEDGER_NOT_EDITABLE",
                    "退费、冲正流水不能在这里改。退费请走退费单，点名改错请到点名页改判");
        }
        return row;
    }

    /** 同一课次若已有冲正，单独改或删消耗会把课时加回两次 */
    private void assertNoLinkedReversal(HourLedger row) {
        if (row.getLessonId() == null) {
            return;
        }
        if (ledgerMapper.countByStudentLesson(row.getStudentId(), row.getLessonId(), row.getId()) > 0) {
            throw BizException.conflict("LEDGER_HAS_REVERSAL",
                    "这笔消耗已经冲正过，不能单独修改或删除，请到点名页处理");
        }
    }

    private BigDecimal toChangeHours(String type, BigDecimal hours) {
        if (hours == null || hours.compareTo(ZERO) == 0) {
            throw BizException.badRequest("INVALID_HOURS", "课时不能为 0");
        }
        if ("TOP_UP".equals(type) && hours.compareTo(ZERO) <= 0) {
            throw BizException.badRequest("INVALID_HOURS", "充值课时必须大于 0");
        }
        if ("CONSUME".equals(type)) {
            if (hours.compareTo(ZERO) < 0) {
                return hours;
            }
            return hours.negate();
        }
        return hours;
    }

    private Long resolveCourseId(HourLedger row, Long courseTypeId) {
        if ("CONSUME".equals(row.getType())) {
            return row.getCourseTypeId();
        }
        return courseTypeId == null ? row.getCourseTypeId() : courseTypeId;
    }

    private BigDecimal resolvePrice(HourLedger row, UpdateLedgerReq req, BigDecimal newChange) {
        if ("CONSUME".equals(row.getType())) {
            return null;
        }
        if ("ADJUST".equals(row.getType()) && newChange.compareTo(ZERO) <= 0) {
            return null;
        }
        if (req.getUnitPrice() != null) {
            if (req.getUnitPrice().compareTo(ZERO) < 0) {
                throw BizException.badRequest("INVALID_UNIT_PRICE", "单价不能为负");
            }
            return req.getUnitPrice();
        }
        return row.getUnitPrice();
    }

    private BigDecimal resolveAmount(String type, BigDecimal change, BigDecimal price) {
        if ("CONSUME".equals(type) || change.compareTo(ZERO) <= 0) {
            return ZERO;
        }
        BigDecimal p = price == null ? ZERO : price;
        return change.multiply(p).setScale(2, RoundingMode.HALF_UP);
    }

    private LocalDateTime resolveOccurredAt(LocalDateTime requested, LocalDateTime fallback) {
        LocalDateTime at = requested == null ? fallback : requested;
        if (at == null) {
            at = LocalDateTime.now();
        }
        if (at.isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw BizException.badRequest("LEDGER_TIME_IN_FUTURE", "流水时间不能晚于当前时间");
        }
        return at;
    }

    /** 把这笔流水对课时包的影响冲回去 */
    private void reverseEffect(HourLedger row) {
        BigDecimal change = row.getChangeHours() == null ? ZERO : row.getChangeHours().negate();
        BigDecimal amount = row.getAmount() == null ? ZERO : row.getAmount().negate();
        courseHoursService.applyDelta(row.getStudentId(), row.getCourseTypeId(),
                change, amount, grewTotal(row.getType(), row.getChangeHours()));
    }

    private void applyEffect(Long studentId, Long courseTypeId, String type,
                             BigDecimal changeHours, BigDecimal amount) {
        BigDecimal safeAmount = amount == null ? ZERO : amount;
        courseHoursService.applyDelta(studentId, courseTypeId, changeHours, safeAmount,
                grewTotal(type, changeHours));
    }

    /** 充值、正向调账会同时改累计课时和金额；消耗和负向调账只改剩余 */
    private boolean grewTotal(String type, BigDecimal changeHours) {
        if ("TOP_UP".equals(type)) {
            return true;
        }
        return "ADJUST".equals(type) && changeHours != null && changeHours.compareTo(ZERO) > 0;
    }

    private void syncManualLesson(HourLedger row, UpdateLedgerReq req, BigDecimal deduct) {
        if (row.getLessonId() == null) {
            return;
        }
        Lesson lesson = lessonMapper.findById(row.getLessonId());
        if (lesson == null || !"MANUAL".equals(lesson.getSource())) {
            return;
        }
        lessonMapper.updateDeductHours(lesson.getId(), deduct);
        boolean touchTime = req.getLessonDate() != null || req.getStartTime() != null || req.getEndTime() != null;
        if (!touchTime) {
            return;
        }
        LocalTime start = req.getStartTime() == null ? lesson.getStartTime() : req.getStartTime();
        LocalTime end = req.getEndTime() == null ? lesson.getEndTime() : req.getEndTime();
        if (start != null && end != null && !start.isBefore(end)) {
            throw BizException.badRequest("INVALID_TIME_RANGE", "开始时间必须早于结束时间");
        }
        Lesson patch = new Lesson();
        patch.setId(lesson.getId());
        patch.setLessonDate(req.getLessonDate() == null ? lesson.getLessonDate() : req.getLessonDate());
        patch.setStartTime(start);
        patch.setEndTime(end);
        lessonMapper.update(patch);
    }

    private void cleanupConsumeLinks(HourLedger row) {
        if (row.getLessonId() == null) {
            return;
        }
        // 课时已经退回，对应到课记录必须一起去掉，避免日历仍显示已上课
        if (row.getAttendanceId() != null) {
            attendanceMapper.deleteById(row.getAttendanceId());
        }
        // 同一课次还有其他学员流水时，班级课次留给别人，不能整节删掉
        if (ledgerMapper.countByLesson(row.getLessonId(), null) > 0) {
            return;
        }
        Lesson lesson = lessonMapper.findById(row.getLessonId());
        if (lesson != null && "MANUAL".equals(lesson.getSource())) {
            lessonMapper.deleteById(lesson.getId());
        }
    }

    /** 按时间重算该课程包每笔流水的余额快照 */
    private void recomputeBalances(Long studentId, Long courseTypeId) {
        List<HourLedger> rows = ledgerMapper.listByStudentCourse(studentId, courseTypeId);
        BigDecimal run = ZERO;
        for (HourLedger item : rows) {
            BigDecimal change = item.getChangeHours() == null ? ZERO : item.getChangeHours();
            run = run.add(change);
            ledgerMapper.updateBalanceAfter(item.getId(), run);
        }
    }
}
