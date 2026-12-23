-- ============================================================
-- 课程管理系统 schema（15 张表）
--   含 operation_log、student_course_hours、makeup_credit、refund、holiday
-- 依据：课程管理系统-规格修订版-拷问定稿.md
-- MySQL 8.x / utf8mb4
-- 说明：MVP 不建外键约束（由应用层保证），仅建必要索引
-- ============================================================

DROP TABLE IF EXISTS `holiday`;
DROP TABLE IF EXISTS `refund`;
DROP TABLE IF EXISTS `makeup_credit`;
DROP TABLE IF EXISTS `operation_log`;
DROP TABLE IF EXISTS `hour_ledger`;
DROP TABLE IF EXISTS `student_course_hours`;
DROP TABLE IF EXISTS `leave_request`;
DROP TABLE IF EXISTS `attendance`;
DROP TABLE IF EXISTS `lesson`;
DROP TABLE IF EXISTS `clazz_student`;
DROP TABLE IF EXISTS `clazz`;
DROP TABLE IF EXISTS `course_type`;
DROP TABLE IF EXISTS `student`;
DROP TABLE IF EXISTS `teacher`;
DROP TABLE IF EXISTS `user`;

-- 1. user 登录账号
CREATE TABLE `user` (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(64)  NOT NULL COMMENT '登录名',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt',
  role          VARCHAR(16)  NOT NULL COMMENT 'ADMIN/TEACHER/STUDENT',
  teacher_id    BIGINT       NULL COMMENT '角色为老师时绑定',
  student_id    BIGINT       NULL COMMENT '角色为学员时绑定',
  status        VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED',
  created_at    DATETIME     NOT NULL,
  updated_at    DATETIME     NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录账号';

-- 2. teacher 老师
CREATE TABLE `teacher` (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  name       VARCHAR(64) NOT NULL,
  phone      VARCHAR(32) NULL,
  company    VARCHAR(64) NULL COMMENT '所属公司/机构，孩子可能跨机构报班',
  status     VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME    NOT NULL,
  updated_at DATETIME    NOT NULL,
  PRIMARY KEY (id),
  KEY idx_teacher_name (name),
  KEY idx_teacher_company (company)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='老师';

-- 3. student 学员
--    total_hours / remain_hours 是「所有课时包的汇总」，由服务层维护（勿手工改）；
--    真正的分账在 student_course_hours（D29）。
CREATE TABLE `student` (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  name         VARCHAR(64)   NOT NULL,
  phone        VARCHAR(32)   NULL,
  status       VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE',
  total_hours  DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '汇总：所有课程累计充值',
  remain_hours DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '汇总：所有课程剩余（可为负）',
  created_at   DATETIME      NOT NULL,
  updated_at   DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_student_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学员';

-- 4. student_course_hours 课时分账（D29：按上课类型/课程分账）
CREATE TABLE `student_course_hours` (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  student_id     BIGINT        NOT NULL,
  course_type_id BIGINT        NOT NULL COMMENT '课程（上课类型）',
  total_hours    DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '该课程累计充值课时',
  remain_hours   DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '该课程剩余课时（可为负）',
  total_amount   DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '该课程累计充值金额（元）；均价 = total_amount / total_hours（D31）',
  expire_date    DATE          NULL COMMENT '课时包到期日（NULL=永久；到期后不可扣课时、仍可退费，D32）',
  valid_months   INT           NULL COMMENT '最近一次充值购买的有效期月数（D32）',
  created_at     DATETIME      NOT NULL,
  updated_at     DATETIME      NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sch_student_type (student_id, course_type_id),
  KEY idx_sch_type (course_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学员课时分账（按课程）';

-- 5. course_type 上课类型（= 课程：乐高 / 篮球 / 英语）
CREATE TABLE `course_type` (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  name         VARCHAR(64)   NOT NULL,
  deduct_hours DECIMAL(10,2) NOT NULL COMMENT '默认每次扣课时',
  unit_price   DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '课时单价（元/课时），充值时默认取此价（D31）',
  remark       VARCHAR(255)  NULL,
  status       VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE',
  created_at   DATETIME      NOT NULL,
  updated_at   DATETIME      NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_type_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='上课类型（课程）';

-- 6. clazz 班级
CREATE TABLE `clazz` (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  name           VARCHAR(64)   NOT NULL,
  course_type_id BIGINT        NOT NULL,
  teacher_id     BIGINT        NOT NULL COMMENT '默认授课老师',
  deduct_hours   DECIMAL(10,2) NULL COMMENT '非空则覆盖类型默认',
  status         VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE',
  created_at     DATETIME      NOT NULL,
  updated_at     DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_clazz_teacher (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班级';

-- 7. clazz_student 班级学员（left_at 为 D01 裁决：按时间窗判应到）
CREATE TABLE `clazz_student` (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  clazz_id   BIGINT      NOT NULL,
  student_id BIGINT      NOT NULL,
  joined_at  DATETIME    NOT NULL COMMENT '入班时间（应到判定下限）',
  left_at    DATETIME    NULL     COMMENT '退班时间（应到判定上限，NULL=仍在班）',
  status     VARCHAR(16) NOT NULL DEFAULT 'IN' COMMENT 'IN/OUT（仅展示，判定以时间窗为准）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_clazz_student (clazz_id, student_id),
  KEY idx_cs_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班级学员';

-- 8. lesson 课次
CREATE TABLE `lesson` (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  clazz_id       BIGINT        NOT NULL,
  teacher_id     BIGINT        NOT NULL COMMENT '可覆盖班级默认老师（代课）',
  course_type_id BIGINT        NOT NULL COMMENT '课程快照：决定扣哪个课时包（D29）',
  lesson_date    DATE          NOT NULL,
  start_time     TIME          NOT NULL,
  end_time       TIME          NOT NULL,
  deduct_hours   DECIMAL(10,2) NOT NULL COMMENT '排课快照，生成后不随上游变更',
  status         VARCHAR(16)   NOT NULL DEFAULT 'SCHEDULED' COMMENT 'SCHEDULED/DONE/CANCELLED',
  source         VARCHAR(16)   NOT NULL DEFAULT 'CLASS' COMMENT 'CLASS=班级课次 MANUAL=个人补课/补录',
  owner_student_id BIGINT      NULL COMMENT 'MANUAL 课次所属学员；CLASS 为空',
  created_at     DATETIME      NOT NULL,
  updated_at     DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_lesson_teacher_date (teacher_id, lesson_date),
  KEY idx_lesson_clazz_date (clazz_id, lesson_date),
  KEY idx_lesson_course (course_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='课次';

-- 9. attendance 考勤
CREATE TABLE `attendance` (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  lesson_id  BIGINT      NOT NULL,
  student_id BIGINT      NOT NULL,
  status     VARCHAR(16) NOT NULL COMMENT 'PRESENT/ABSENT/LEAVE',
  marked_by  BIGINT      NOT NULL COMMENT 'user.id',
  marked_at  DATETIME    NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_attendance (lesson_id, student_id),
  KEY idx_attendance_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='考勤';

-- 10. leave_request 请假
CREATE TABLE `leave_request` (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  student_id    BIGINT       NOT NULL,
  clazz_id      BIGINT       NULL,
  lesson_id     BIGINT       NULL COMMENT '单课次请假时必填',
  start_date    DATE         NOT NULL,
  end_date      DATE         NOT NULL,
  reason        VARCHAR(500) NOT NULL,
  status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  reviewer_id   BIGINT       NULL COMMENT '最终审批人 user.id',
  reviewed_at   DATETIME     NULL,
  review_remark VARCHAR(255) NULL,
  created_at    DATETIME     NOT NULL,
  updated_at    DATETIME     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_leave_status (status, created_at),
  KEY idx_leave_student (student_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='请假申请';

-- 11. hour_ledger 课时流水（唯一余额变动凭证，按课程分账）
CREATE TABLE `hour_ledger` (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  student_id     BIGINT        NOT NULL,
  course_type_id BIGINT        NOT NULL COMMENT '该笔流水影响的课时包（D29）',
  change_hours   DECIMAL(10,2) NOT NULL COMMENT '正=增加 负=扣减',
  balance_after  DECIMAL(10,2) NOT NULL COMMENT '该课程包变动后剩余',
  amount         DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '本笔金额（元）：充值/正向调账为正，扣课时与冲正为 0',
  unit_price     DECIMAL(10,2) NULL COMMENT '本笔单价快照（元/课时），仅涉及金额时非空',
  type           VARCHAR(16)   NOT NULL COMMENT 'TOP_UP/CONSUME/REVERSAL/ADJUST/REFUND（REFUND 不计入净消耗，D34）',
  lesson_id      BIGINT        NULL,
  attendance_id  BIGINT        NULL,
  remark         VARCHAR(255)  NULL,
  operator_id    BIGINT        NOT NULL COMMENT 'user.id',
  created_at     DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_ledger_student (student_id, created_at),
  KEY idx_ledger_course (course_type_id),
  KEY idx_ledger_lesson (lesson_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='课时流水';

-- 12. makeup_credit 补课凭证（D33）：请假落下的课挂一张可核销额度，补课时抵扣
CREATE TABLE `makeup_credit` (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  student_id        BIGINT        NOT NULL,
  course_type_id    BIGINT        NOT NULL COMMENT '凭证属于哪门课程（补课只能补同课程）',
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

-- 13. refund 退费单（D34）：申请不记账，审批才冲账
CREATE TABLE `refund` (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  student_id      BIGINT        NOT NULL,
  course_type_id  BIGINT        NOT NULL,
  hours           DECIMAL(10,2) NOT NULL COMMENT '申请退的课时数',
  unit_price      DECIMAL(10,2) NOT NULL COMMENT '退款单价快照=该包加权均价',
  amount          DECIMAL(12,2) NOT NULL COMMENT '退款金额=hours*unit_price',
  reason          VARCHAR(255)  NOT NULL,
  status          VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  applicant_id    BIGINT        NOT NULL COMMENT '发起人 user.id',
  approver_id     BIGINT        NULL COMMENT '审批人 user.id（需二次密码校验）',
  approved_at     DATETIME      NULL,
  approve_remark  VARCHAR(255)  NULL,
  created_at      DATETIME      NOT NULL,
  updated_at      DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_refund_student (student_id, status),
  KEY idx_refund_status (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='退费单（D34）';

-- 14. holiday 法定节假日（D35）：批量排课可自动跳过
CREATE TABLE `holiday` (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  holiday_date DATE        NOT NULL COMMENT '节假日日期',
  name         VARCHAR(64) NOT NULL COMMENT '名称（元旦/春节…）',
  created_at   DATETIME    NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_holiday_date (holiday_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='法定节假日（排课跳过）';

-- 15. operation_log 操作日志（D03：请假改判 / 取消课次 / 调账 / 手工课消 / 退费 / 补课核销）
CREATE TABLE `operation_log` (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  user_id     BIGINT        NOT NULL,
  action      VARCHAR(32)   NOT NULL COMMENT 'LEAVE_OVERRIDE/CANCEL_LESSON/ADJUST_HOURS/MANUAL_CONSUME',
  target_type VARCHAR(32)   NOT NULL COMMENT 'LEAVE_REQUEST/LESSON/STUDENT',
  target_id   BIGINT        NOT NULL,
  detail      VARCHAR(1000) NULL,
  created_at  DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_oplog_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志';
