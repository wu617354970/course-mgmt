-- ============================================================
-- D32-D34 增量迁移：课时包有效期 / 补课凭证 / 退费
-- 在已有库上直接执行，不清数据（schema.sql 已同步，重建库时无需本脚本）
-- ============================================================
USE course_mgmt;

-- D32 课时包有效期
ALTER TABLE `student_course_hours`
  ADD COLUMN expire_date   DATE NULL COMMENT '课时包到期日（NULL=永久有效；到期后不可扣课时但可退费）' AFTER total_amount,
  ADD COLUMN valid_months  INT  NULL COMMENT '最近一次充值购买的有效期月数（NULL=永久）' AFTER expire_date;

-- D33 补课凭证：请假落下的课，挂一张可核销的额度
CREATE TABLE IF NOT EXISTS `makeup_credit` (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  student_id        BIGINT        NOT NULL,
  course_type_id    BIGINT        NOT NULL COMMENT '该凭证属于哪门课程（补课只能补同课程）',
  source_lesson_id  BIGINT        NOT NULL COMMENT '因哪节课请假而生成',
  leave_request_id  BIGINT        NULL COMMENT '来源请假单',
  hours             DECIMAL(10,2) NOT NULL COMMENT '可补课时（=该课次扣课时）',
  status            VARCHAR(16)   NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/USED/VOID',
  expire_date       DATE          NULL COMMENT '凭证有效期（生成日+6个月）',
  used_lesson_id    BIGINT        NULL COMMENT '用于哪节补课',
  used_at           DATETIME      NULL,
  remark            VARCHAR(255)  NULL,
  created_at        DATETIME      NOT NULL,
  updated_at        DATETIME      NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_makeup_source (student_id, source_lesson_id),
  KEY idx_makeup_student (student_id, status),
  KEY idx_makeup_course (course_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='补课凭证（D33）';

-- D34 退费单（申请 → 审批；审批才动账）
CREATE TABLE IF NOT EXISTS `refund` (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  student_id      BIGINT        NOT NULL,
  course_type_id  BIGINT        NOT NULL,
  hours           DECIMAL(10,2) NOT NULL COMMENT '申请退的课时数',
  unit_price      DECIMAL(10,2) NOT NULL COMMENT '退款单价快照=该包加权均价',
  amount          DECIMAL(12,2) NOT NULL COMMENT '退款金额=hours*unit_price',
  reason          VARCHAR(255)  NOT NULL,
  status          VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  applicant_id    BIGINT        NOT NULL COMMENT '发起人 user.id',
  approver_id     BIGINT        NULL COMMENT '审批人 user.id（须二次校验密码）',
  approved_at     DATETIME      NULL,
  approve_remark  VARCHAR(255)  NULL,
  created_at      DATETIME      NOT NULL,
  updated_at      DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_refund_student (student_id, status),
  KEY idx_refund_status (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='退费单（D34，审批前不动账）';

-- 已有数据补默认有效期：存量课时包按「最后一次更新时间 + 12 个月」，避免上线即过期
UPDATE `student_course_hours`
SET expire_date = DATE_ADD(DATE(updated_at), INTERVAL 12 MONTH),
    valid_months = 12
WHERE total_hours > 0
  AND expire_date IS NULL;

SELECT 'migrate ok' AS result,
       (SELECT COUNT(*) FROM student_course_hours) AS pkg_rows,
       (SELECT COUNT(*) FROM student_course_hours WHERE expire_date IS NOT NULL) AS with_expire;
