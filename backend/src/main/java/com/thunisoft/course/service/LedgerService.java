package com.thunisoft.course.service;


import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.LedgerView;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class LedgerService {

    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private CourseHoursService courseHoursService;

    public PageResult<LedgerView> list(CurrentUser user, Long studentId, String type, int offset, int limit) {
        return list(user, studentId, null, type, offset, limit);
    }

    public PageResult<LedgerView> list(CurrentUser user, Long studentId, Long courseTypeId,
                                      String type, int offset, int limit) {
        return list(user, studentId, courseTypeId, type, null, null, offset, limit);
    }

    public PageResult<LedgerView> list(CurrentUser user, Long studentId, Long courseTypeId,
                                      String type, LocalDate from, LocalDate to, int offset, int limit) {
        Long sId = studentId;
        Long tId = null;
        if (user.isStudent()) {
            sId = user.getStudentId();
        } else if (user.isTeacher()) {
            tId = user.getTeacherId();
        }
        List<LedgerView> data = ledgerMapper.list(sId, tId, courseTypeId, type, from, to, offset, limit);
        long total = ledgerMapper.count(sId, tId, courseTypeId, type, from, to);
        return PageResult.of(offset, limit, total, data);
    }

    public BigDecimal netConsume(CurrentUser user, Long studentId) {
        if (user.isStudent()) {
            return ledgerMapper.sumConsume(user.getStudentId());
        }
        if (user.isTeacher()) {
            return ledgerMapper.sumConsumeByTeacher(user.getTeacherId());
        }
        return ledgerMapper.sumConsume(studentId);
    }

    /**
     * 修改充值流水的缴费时间，并按新日期重算该课程包到期日。
     * 只允许改 TOP_UP：扣课时流水的时间跟上课走，不能当缴费日改。
     */
    @Transactional(rollbackFor = Exception.class)
    public HourLedger updatePaidAt(Long ledgerId, LocalDateTime paidAt) {
        HourLedger row = ledgerMapper.findById(ledgerId);
        if (row == null) {
            throw BizException.notFound("LEDGER_NOT_FOUND", "流水不存在");
        }
        if (!"TOP_UP".equals(row.getType())) {
            throw BizException.badRequest("LEDGER_NOT_TOP_UP", "只能修改充值流水的缴费时间");
        }
        LocalDateTime at = paidAt;
        if (at == null) {
            throw BizException.badRequest("PAID_AT_REQUIRED", "缴费时间不能为空");
        }
        if (at.isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw BizException.badRequest("PAID_AT_IN_FUTURE", "缴费时间不能晚于当前时间");
        }
        ledgerMapper.updateCreatedAt(ledgerId, at);
        courseHoursService.recomputeExpireFromTopUps(row.getStudentId(), row.getCourseTypeId());
        return ledgerMapper.findById(ledgerId);
    }
}
