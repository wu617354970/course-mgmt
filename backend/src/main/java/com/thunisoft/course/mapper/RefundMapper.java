package com.thunisoft.course.mapper;

import com.thunisoft.course.dto.RefundView;
import com.thunisoft.course.entity.Refund;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 退费单（D34） */
public interface RefundMapper {

    int insert(Refund r);

    RefundView findById(@Param("id") Long id);

    List<RefundView> list(@Param("studentId") Long studentId,
                          @Param("status") String status,
                          @Param("offset") int offset,
                          @Param("limit") int limit);

    long count(@Param("studentId") Long studentId, @Param("status") String status);

    /** 已申请、待审批的课时合计（申请时占额度，避免重复申请超出余额） */
    java.math.BigDecimal sumPendingHours(@Param("studentId") Long studentId,
                                          @Param("courseTypeId") Long courseTypeId);

    /** 状态流转：乐观条件更新，返回 0 表示已被别人处理 */
    int updateStatus(@Param("id") Long id,
                     @Param("from") String from,
                     @Param("target") String target,
                     @Param("approverId") Long approverId,
                     @Param("remark") String remark);
}
