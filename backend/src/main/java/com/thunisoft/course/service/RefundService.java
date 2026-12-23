package com.thunisoft.course.service;

import com.thunisoft.course.common.BizException;
import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.CourseHoursView;
import com.thunisoft.course.dto.RefundApproveReq;
import com.thunisoft.course.dto.RefundReq;
import com.thunisoft.course.dto.RefundView;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.OperationLog;
import com.thunisoft.course.entity.Refund;
import com.thunisoft.course.entity.Student;
import com.thunisoft.course.entity.User;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.OperationLogMapper;
import com.thunisoft.course.mapper.RefundMapper;
import com.thunisoft.course.mapper.StudentMapper;
import com.thunisoft.course.mapper.UserMapper;
import com.thunisoft.course.security.CurrentUser;
import com.thunisoft.course.security.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 退费（D34）—— 两步走，且必须二次确认密码。
 *
 * 为什么不在申请时就扣课时：
 *   1. 家长申请后可能反悔，申请即扣账会让「口头申请」变成既成事实；
 *   2. 财务看到的应该是「待退敞口」和「已退金额」两笔账，不是一个余额的变化；
 *   3. 审批前还要复核余额（申请到审批之间学员可能又上了几节课）。
 *
 * 退款单价用该包的加权均价（total_amount / total_hours），不是当前挂牌价：
 *   涨价前买的课时，按涨价后的价格退，等于白送差价；反过来按历史最低价退也不合理。
 *
 * 记账方式：total_hours / total_amount / remain_hours 三者同时冲减，
 *   这样加权均价保持不变、剩余折合金额仍然自洽（见 CourseHoursService 的 growTotal 参数）。
 */
@Service
public class RefundService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    @Autowired
    private RefundMapper refundMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private CourseHoursService courseHoursService;
    @Autowired
    private HourLedgerMapper ledgerMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private MakeupCreditService makeupCreditService;

    /** 申请退费：只落单，不动账 */
    @Transactional(rollbackFor = Exception.class)
    public RefundView apply(Long studentId, RefundReq req) {
        CurrentUser me = UserContext.require();
        if (!me.isAdmin()) {
            throw BizException.forbidden("FORBIDDEN", "只有管理员可以发起退费");
        }
        Student s = studentMapper.findById(studentId);
        if (s == null) {
            throw BizException.notFound("STUDENT_NOT_FOUND", "学员不存在");
        }
        BigDecimal hours = req.getHours();
        if (hours == null || hours.compareTo(ZERO) <= 0) {
            throw BizException.badRequest("INVALID_HOURS", "退费课时必须大于 0");
        }
        CourseHoursView pkg = courseHoursService.find(studentId, req.getCourseTypeId());
        if (pkg == null || pkg.getTotalHours() == null || pkg.getTotalHours().compareTo(ZERO) <= 0) {
            throw BizException.badRequest("NO_PACKAGE", "该学员这门课没有充值记录，无法退费");
        }
        BigDecimal remain = pkg.getRemainHours() == null ? ZERO : pkg.getRemainHours();
        BigDecimal pending = refundMapper.sumPendingHours(studentId, req.getCourseTypeId());
        if (pending == null) {
            pending = ZERO;
        }
        if (hours.add(pending).compareTo(remain) > 0) {
            throw BizException.conflict("REFUND_EXCEED_REMAIN",
                    "可退上限 " + remain.stripTrailingZeros().toPlainString() + " 课时"
                            + (pending.compareTo(ZERO) > 0
                               ? "（其中 " + pending.stripTrailingZeros().toPlainString() + " 课时已有待审批退费单）" : ""));
        }
        BigDecimal unit = pkg.getAvgPrice();
        if (unit == null || unit.compareTo(ZERO) <= 0) {
            unit = pkg.getUnitPrice() == null ? ZERO : pkg.getUnitPrice();
        }
        Refund r = new Refund();
        r.setStudentId(studentId);
        r.setCourseTypeId(req.getCourseTypeId());
        r.setHours(hours);
        r.setUnitPrice(unit);
        r.setAmount(hours.multiply(unit).setScale(2, RoundingMode.HALF_UP));
        r.setReason(req.getReason());
        r.setStatus("PENDING");
        r.setApplicantId(me.getUserId());
        refundMapper.insert(r);
        return refundMapper.findById(r.getId());
    }

    /**
     * 审批通过：二次校验登录密码 → 复核余额 → 冲减课时包 → 写 REFUND 流水。
     * REFUND 不计入「净消耗」（净消耗只统计 CONSUME / REVERSAL）。
     */
    @Transactional(rollbackFor = Exception.class)
    public RefundView approve(Long id, RefundApproveReq req) {
        CurrentUser me = UserContext.require();
        if (!me.isAdmin()) {
            throw BizException.forbidden("FORBIDDEN", "只有管理员可以审批退费");
        }
        RefundView v = refundMapper.findById(id);
        if (v == null) {
            throw BizException.notFound("REFUND_NOT_FOUND", "退费单不存在");
        }
        if (!"PENDING".equals(v.getStatus())) {
            throw BizException.conflict("REFUND_ALREADY_HANDLED", "该退费单已被处理");
        }
        User u = userMapper.findById(me.getUserId());
        if (u == null || !passwordEncoder.matches(req.getConfirmPassword(), u.getPasswordHash())) {
            throw BizException.forbidden("INVALID_PASSWORD", "登录密码不正确，退费未执行");
        }
        CourseHoursView pkg = courseHoursService.find(v.getStudentId(), v.getCourseTypeId());
        BigDecimal remain = pkg == null || pkg.getRemainHours() == null ? ZERO : pkg.getRemainHours();
        if (remain.compareTo(v.getHours()) < 0) {
            throw BizException.conflict("REFUND_EXCEED_REMAIN",
                    "课包剩余仅 " + remain.stripTrailingZeros().toPlainString()
                            + " 课时，已少于申请退的 " + v.getHours().stripTrailingZeros().toPlainString()
                            + " 课时，请驳回后重新申请");
        }
        if (refundMapper.updateStatus(id, "PENDING", "APPROVED", me.getUserId(), req.getRemark()) != 1) {
            throw BizException.conflict("REFUND_ALREADY_HANDLED", "该退费单状态已变更，请刷新后重试");
        }
        // 三账同冲：total_hours / total_amount / remain_hours
        BigDecimal after = courseHoursService.applyDelta(
                v.getStudentId(), v.getCourseTypeId(), v.getHours().negate(), v.getAmount().negate(), true);

        HourLedger l = new HourLedger();
        l.setStudentId(v.getStudentId());
        l.setCourseTypeId(v.getCourseTypeId());
        l.setChangeHours(v.getHours().negate());
        l.setBalanceAfter(after);
        l.setAmount(v.getAmount().negate());
        l.setUnitPrice(v.getUnitPrice());
        l.setType("REFUND");
        l.setRemark("退费单#" + id + "：" + v.getReason());
        l.setOperatorId(me.getUserId());
        ledgerMapper.insert(l);

        // 退费通过即结清该课程剩余权益，未使用补课凭证一并作废
        makeupCreditService.voidOpenByCourse(v.getStudentId(), v.getCourseTypeId(),
                "退费审批通过，未使用补课凭证作废");

        OperationLog log = new OperationLog();
        log.setUserId(me.getUserId());
        log.setAction("REFUND_APPROVED");
        log.setTargetType("STUDENT");
        log.setTargetId(v.getStudentId());
        log.setDetail("退费审批通过：学员#" + v.getStudentId() + "（" + v.getStudentName() + "）"
                + v.getCourseTypeName() + " 退 " + v.getHours().stripTrailingZeros().toPlainString()
                + " 课时 / ¥" + v.getAmount() + "（单价 ¥" + v.getUnitPrice() + "），余额 " + after);
        operationLogMapper.insert(log);
        return refundMapper.findById(id);
    }

    /** 驳回：只改状态，不记账 */
    @Transactional(rollbackFor = Exception.class)
    public RefundView reject(Long id, String remark) {
        CurrentUser me = UserContext.require();
        if (!me.isAdmin()) {
            throw BizException.forbidden("FORBIDDEN", "只有管理员可以审批退费");
        }
        RefundView v = refundMapper.findById(id);
        if (v == null) {
            throw BizException.notFound("REFUND_NOT_FOUND", "退费单不存在");
        }
        if (!"PENDING".equals(v.getStatus())) {
            throw BizException.conflict("REFUND_ALREADY_HANDLED", "该退费单已被处理");
        }
        if (refundMapper.updateStatus(id, "PENDING", "REJECTED", me.getUserId(), remark) != 1) {
            throw BizException.conflict("REFUND_ALREADY_HANDLED", "该退费单状态已变更，请刷新后重试");
        }
        return refundMapper.findById(id);
    }

    public PageResult<RefundView> list(Long studentId, String status, int offset, int limit) {
        CurrentUser me = UserContext.require();
        Long sid = studentId;
        if (!me.isAdmin()) {
            // 学员只能看自己的；老师无权查看退费
            if (me.isStudent()) {
                sid = me.getStudentId();
            } else {
                throw BizException.forbidden("FORBIDDEN", "无权查看退费单");
            }
        }
        List<RefundView> data = refundMapper.list(sid, status, offset, limit);
        long total = refundMapper.count(sid, status);
        return PageResult.of(offset, limit, total, data);
    }
}
