package com.thunisoft.course.service;

import com.thunisoft.course.common.BizException;
import com.thunisoft.course.dto.CourseHoursView;
import com.thunisoft.course.entity.CourseType;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.entity.StudentCourseHours;
import com.thunisoft.course.mapper.CourseTypeMapper;
import com.thunisoft.course.mapper.HourLedgerMapper;
import com.thunisoft.course.mapper.StudentCourseHoursMapper;
import com.thunisoft.course.mapper.StudentMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;

/**
 * 课时分账的唯一写入口（D29 课时 / D31 金额 / D32 有效期 / D34 退费冲减）。
 *
 * 为什么单独抽一个 Service：
 *   1. 充值 / 调账 / 点名扣减 / 手工课消 / 取消课次冲正 / 退费 六条路径都要「改课程包 + 同步学员汇总」，
 *      写在一处才不会漏同步；
 *   2. 一律用 SQL 侧原子增量（remain = remain + ?），不存在「先读后写」的丢失更新，
 *      因此不需要原来那套乐观锁重试（D18 在分账后收敛为「原子增量」）；
 *   3. 金额也只有一个入口：包上累计总金额 total_amount 与累计课时 total_hours 一起加，
 *      加权平均单价 = total_amount / total_hours，涨价只影响新充的课时。
 */
@Service
public class CourseHoursService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    /** D32：充值不指定有效期时的默认月数 */
    public static final int DEFAULT_VALID_MONTHS = 12;

    @Autowired
    private StudentCourseHoursMapper pkgMapper;
    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private CourseTypeMapper courseTypeMapper;
    @Autowired
    private HourLedgerMapper ledgerMapper;

    /** 只动课时的便捷入口（点名扣减 / 冲正 / 取消课次 / 手工课消） */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal applyDelta(Long studentId, Long courseTypeId, BigDecimal deltaHours, boolean growTotal) {
        return applyDelta(studentId, courseTypeId, deltaHours, ZERO, growTotal);
    }

    /**
     * 变更某课程包（课时 + 金额），并同步学员汇总。
     *
     * @param deltaHours  课时变动，负=扣课时
     * @param deltaAmount 金额变动（元），只有充值 / 正向调账 / 退费冲减才有
     * @param growTotal   为 true 时 total_hours / total_amount 同增（可负，用于退费冲减）；
     *                    扣课时必须传 false，因为它们是「累计充值」的会计口径，不会因为消耗而减少
     * @return 该课程包变动后的剩余课时
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal applyDelta(Long studentId, Long courseTypeId, BigDecimal deltaHours,
                                 BigDecimal deltaAmount, boolean growTotal) {
        CourseHoursView pkg = ensurePackage(studentId, courseTypeId);
        BigDecimal dTotal = growTotal ? deltaHours : ZERO;
        BigDecimal dAmount = growTotal ? (deltaAmount == null ? ZERO : deltaAmount) : ZERO;
        if (pkgMapper.addHours(pkg.getId(), dTotal, deltaHours, dAmount) != 1) {
            throw BizException.conflict("CONCURRENT_MODIFICATION", "课时余额已被其他操作修改，请刷新后重试");
        }
        if (studentMapper.addHours(studentId, dTotal, deltaHours) != 1) {
            throw BizException.conflict("CONCURRENT_MODIFICATION", "学员汇总课时更新失败，请刷新后重试");
        }
        return pkgMapper.findById(pkg.getId()).getRemainHours();
    }

    /**
     * 充值并写有效期（D32）。
     *
     * 有效期规则（刻意写得能一眼解释给家长听）：
     *   - validMonths 不传 → 默认 12 个月；
     *   - validMonths = 0 → 永久有效（expire_date 置 NULL）；
     *   - 原来就是永久包（有充值历史且 expire_date 为 NULL）→ 续费不会把永久缩成 12 个月；
     *   - 否则取 MAX(原到期日, 缴费日 + N 个月)：提前续费不吃亏，拖到最后一天续费也不亏。
     *     补录历史缴费时，有效期从缴费日起算，避免把去年的课包算成从今天起 12 个月。
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal applyTopUp(Long studentId, Long courseTypeId, BigDecimal hours,
                                 BigDecimal amount, Integer validMonths) {
        return applyTopUp(studentId, courseTypeId, hours, amount, validMonths, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public BigDecimal applyTopUp(Long studentId, Long courseTypeId, BigDecimal hours,
                                 BigDecimal amount, Integer validMonths, LocalDateTime paidAt) {
        CourseHoursView before = ensurePackage(studentId, courseTypeId);
        BigDecimal after = applyDelta(studentId, courseTypeId, hours, amount, true);
        int months = validMonths == null ? DEFAULT_VALID_MONTHS : validMonths;
        LocalDate paidDate = paidAt == null ? LocalDate.now() : paidAt.toLocalDate();
        LocalDate next;
        if (months <= 0) {
            next = null;
        } else if (before.getTotalHours() != null && before.getTotalHours().compareTo(ZERO) > 0
                && before.getExpireDate() == null) {
            // 原本就是永久包：续费仍永久
            next = null;
        } else {
            LocalDate add = paidDate.plusMonths(months);
            next = (before.getExpireDate() == null || add.isAfter(before.getExpireDate()))
                    ? add : before.getExpireDate();
        }
        pkgMapper.updateExpire(before.getId(), next, months <= 0 ? null : months);
        return after;
    }

    /**
     * 按该课程包全部充值流水重算到期日。
     * 改缴费日期后必须重算，否则课包仍按旧缴费日到期。
     */
    @Transactional(rollbackFor = Exception.class)
    public void recomputeExpireFromTopUps(Long studentId, Long courseTypeId) {
        CourseHoursView pkg = pkgMapper.findByStudentAndType(studentId, courseTypeId);
        if (pkg == null) {
            return;
        }
        if (pkg.getValidMonths() == null) {
            pkgMapper.updateExpire(pkg.getId(), null, null);
            return;
        }
        List<HourLedger> tops = ledgerMapper.listTopUp(studentId, courseTypeId);
        LocalDate expire = null;
        int months = pkg.getValidMonths();
        for (HourLedger top : tops) {
            if (top.getCreatedAt() == null) {
                continue;
            }
            LocalDate add = top.getCreatedAt().toLocalDate().plusMonths(months);
            if (expire == null || add.isAfter(expire)) {
                expire = add;
            }
        }
        pkgMapper.updateExpire(pkg.getId(), expire, months);
    }

    /**
     * D32：扣课时前的可用性校验 —— 过期的课时包不能再被消耗。
     * 余额允许为负（老师上课不能被系统卡住），但「过期」是另一回事：
     * 课包作废后继续扣，会变成一笔永远说不清的数字。
     */
    public void assertUsable(Long studentId, Long courseTypeId) {
        CourseHoursView v = pkgMapper.findByStudentAndType(studentId, courseTypeId);
        if (v == null || v.getExpireDate() == null) {
            return;
        }
        if (v.getExpireDate().isBefore(LocalDate.now())) {
            throw BizException.conflict("PACKAGE_EXPIRED",
                    "「" + v.getCourseTypeName() + "」课时包已于 " + v.getExpireDate()
                            + " 到期，不可再扣课时；请先续费激活或办理退费");
        }
    }

    /**
     * 取课时包；没有就建一个 0/0/0 的空包。
     * 空包也建的原因：余额允许为负，老师上课不能被「没充过这个课」卡住，
     * 但流水又必须挂在一个包上才能按月对账。
     */
    @Transactional(rollbackFor = Exception.class)
    public CourseHoursView ensurePackage(Long studentId, Long courseTypeId) {
        CourseHoursView exist = pkgMapper.findByStudentAndType(studentId, courseTypeId);
        if (exist != null) {
            return decorate(exist);
        }
        CourseType ct = courseTypeMapper.findById(courseTypeId);
        if (ct == null) {
            throw BizException.badRequest("COURSE_TYPE_NOT_FOUND", "课程不存在：" + courseTypeId);
        }
        StudentCourseHours e = new StudentCourseHours();
        e.setStudentId(studentId);
        e.setCourseTypeId(courseTypeId);
        e.setTotalHours(ZERO);
        e.setRemainHours(ZERO);
        e.setTotalAmount(ZERO);
        try {
            pkgMapper.insert(e);
        } catch (DuplicateKeyException dup) {
            // 并发建包：唯一键挡掉后直接读已有行（同一事务内语句级回滚，不影响后续）
            return decorate(pkgMapper.findByStudentAndType(studentId, courseTypeId));
        }
        return decorate(pkgMapper.findByStudentAndType(studentId, courseTypeId));
    }

    public List<CourseHoursView> listPackages(Long studentId) {
        List<CourseHoursView> list = pkgMapper.listByStudent(studentId);
        if (list == null) {
            return Collections.emptyList();
        }
        for (CourseHoursView v : list) {
            decorate(v);
        }
        return list;
    }

    /** 某学员在某课程下的剩余；没有该课程包返回 0（不建包，只读场景不写库） */
    public BigDecimal remain(Long studentId, Long courseTypeId) {
        CourseHoursView v = pkgMapper.findByStudentAndType(studentId, courseTypeId);
        return v == null || v.getRemainHours() == null ? ZERO : v.getRemainHours();
    }

    public CourseHoursView find(Long studentId, Long courseTypeId) {
        return decorate(pkgMapper.findByStudentAndType(studentId, courseTypeId));
    }

    /**
     * 补齐派生字段：加权平均单价、剩余折合金额、到期状态、摘要片段。
     * 均价用 total_amount / total_hours 而不是当前挂牌价——涨价不能把老课时一起涨价。
     */
    public CourseHoursView decorate(CourseHoursView v) {
        if (v == null) {
            return null;
        }
        BigDecimal totalHours = v.getTotalHours() == null ? ZERO : v.getTotalHours();
        BigDecimal totalAmount = v.getTotalAmount() == null ? ZERO : v.getTotalAmount();
        BigDecimal remain = v.getRemainHours() == null ? ZERO : v.getRemainHours();
        BigDecimal avg;
        if (totalHours.compareTo(ZERO) > 0) {
            avg = totalAmount.divide(totalHours, 2, RoundingMode.HALF_UP);
        } else {
            avg = v.getUnitPrice() == null ? ZERO : v.getUnitPrice();
        }
        v.setAvgPrice(avg);
        v.setRemainAmount(remain.multiply(avg).setScale(2, RoundingMode.HALF_UP));

        // D32 有效期派生字段
        LocalDate exp = v.getExpireDate();
        boolean expired = exp != null && exp.isBefore(LocalDate.now());
        v.setExpired(expired);
        v.setDaysToExpire(exp == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), exp));
        v.setAvailableHours(expired ? ZERO : remain);

        v.setLabel(v.getCourseTypeName() + " " + fmt(remain));
        return v;
    }

    /** 「数学小班 19 · 英语一对一 1」 */
    public String summaryOf(List<CourseHoursView> packages) {
        if (packages == null || packages.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (CourseHoursView v : packages) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(v.getCourseTypeName() == null ? "未命名课程" : v.getCourseTypeName())
              .append(' ').append(fmt(v.getRemainHours()));
        }
        return sb.toString();
    }

    private String fmt(BigDecimal v) {
        if (v == null) {
            return "0";
        }
        return v.stripTrailingZeros().toPlainString();
    }
}
