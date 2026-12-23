package com.thunisoft.course.mapper;

import com.thunisoft.course.dto.CourseHoursView;
import com.thunisoft.course.entity.StudentCourseHours;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学员课时分账 Mapper（D29）
 *
 * 变更一律用 SQL 侧原子增量（total_hours = total_hours + ?），
 * 天然不存在「先读后写」的丢失更新，因此不再需要乐观锁重试。
 */
@Mapper
public interface StudentCourseHoursMapper {

    CourseHoursView findByStudentAndType(@Param("studentId") Long studentId,
                                         @Param("courseTypeId") Long courseTypeId);

    CourseHoursView findById(@Param("id") Long id);

    List<CourseHoursView> listByStudent(@Param("studentId") Long studentId);

    /** 批量取（列表页避免 N+1） */
    List<CourseHoursView> listByStudentIds(@Param("studentIds") List<Long> studentIds);

    int insert(StudentCourseHours entity);

    /** 原子增量：deltaTotal 只用于充值/正向调账；deltaRemain 可正可负；deltaAmount 与 deltaTotal 同步 */
    int addHours(@Param("id") Long id,
                 @Param("deltaTotal") BigDecimal deltaTotal,
                 @Param("deltaRemain") BigDecimal deltaRemain,
                 @Param("deltaAmount") BigDecimal deltaAmount);

    /** 课时不足的课程包（按包判定，不按学员汇总，避免「数学 0、英语 20」被掩盖） */
    List<CourseHoursView> listLowPackages(@Param("threshold") BigDecimal threshold,
                                          @Param("limit") int limit);

    int countLowPackages(@Param("threshold") BigDecimal threshold);

    /** 写课时包有效期（D32）：expireDate 为 null 表示永不过期 */
    int updateExpire(@Param("id") Long id,
                     @Param("expireDate") java.time.LocalDate expireDate,
                     @Param("validMonths") Integer validMonths);
}
