-- ============================================================
-- 课程管理系统初始化数据（与当前项目实现一致）
--
-- 账号：
--   admin / admin123
--   chelizi / 123456  → 车厘子（车库创客）
--   liang / 123456    → 梁教练（承乐篮球）
--   jenny / 123456    → Jenny（阿帕图）
--   wty / 123456      → 吴天宇
--
-- 班级与课表：
--   车库创客  乐高  车厘子  周六 09:00-10:30  扣 1.5
--   承乐篮球  篮球  梁教练  周日 17:20-18:50  扣 1.0
--   阿帕图    英语  Jenny   周六 13:30-15:30  扣 2.0
--
-- 吴天宇已入 3 个班，尚未充课时。
-- 课次按今天起 90 天内的上课日生成，并跳过 holiday 表中的法定节假日。
-- ============================================================

SET NAMES utf8mb4;

-- ---------------- 账号 ----------------
INSERT INTO `user` (id, username, password_hash, role, teacher_id, student_id, status, created_at, updated_at) VALUES
(1, 'admin',   '$2a$10$kqizt.gZ4HCAlx9OOMmRhOS3IFcPDndoKGqciek9M2J7ebsCzm3t2', 'ADMIN',   NULL, NULL, 'ACTIVE', NOW(), NOW()),
(2, 'chelizi', '$2a$10$0nni.nUeANlJWfA8UKCtKe/2U.88.0n4E0LQ13szO9LryXBV80KZm', 'TEACHER', 1,    NULL, 'ACTIVE', NOW(), NOW()),
(3, 'liang',   '$2a$10$WMzBwtNJFLGtiZ9IPNVo9eGJdkXtyKvE07iYwY/4D5OTIJ7dUbD7a', 'TEACHER', 2,    NULL, 'ACTIVE', NOW(), NOW()),
(4, 'jenny',   '$2a$10$GdaI3ExuWalds/BSkUvC7O/CO4WF53VXjyYqY.cB9siEqMlvHlFbe', 'TEACHER', 3,    NULL, 'ACTIVE', NOW(), NOW()),
(5, 'wty',     '$2a$10$CmO4S7lA6vV8OuKvwUeDgekxuQnqiyisggPfVcrKnb5YNtXN6avHS', 'STUDENT', NULL, 1,    'ACTIVE', NOW(), NOW());

-- ---------------- 老师 ----------------
INSERT INTO `teacher` (id, name, phone, company, status, created_at, updated_at) VALUES
(1, '车厘子', NULL, '车库创客', 'ACTIVE', NOW(), NOW()),
(2, '梁教练', NULL, '承乐篮球', 'ACTIVE', NOW(), NOW()),
(3, 'Jenny',  NULL, '阿帕图',   'ACTIVE', NOW(), NOW());

-- ---------------- 学员：未充课时，列表仍占一行 ----------------
INSERT INTO `student` (id, name, phone, status, total_hours, remain_hours, created_at, updated_at) VALUES
(1, '吴天宇', '13900001001', 'ACTIVE', 0.00, 0.00, NOW(), NOW());

-- ---------------- 上课类型 ----------------
INSERT INTO `course_type` (id, name, deduct_hours, unit_price, remark, status, created_at, updated_at) VALUES
(1, '乐高', 1.50, 180.00, '所属公司：车库创客；每周六 09:00-10:30；每次消耗 1.5 课时', 'ACTIVE', NOW(), NOW()),
(2, '篮球', 1.00, 150.00, '所属公司：承乐篮球；每周日 17:20-18:50；每次消耗 1 课时',   'ACTIVE', NOW(), NOW()),
(3, '英语', 2.00, 200.00, 'UP英语；所属公司：阿帕图；每周六 13:30-15:30；每次消耗 2 课时', 'ACTIVE', NOW(), NOW());

-- ---------------- 班级 ----------------
INSERT INTO `clazz` (id, name, course_type_id, teacher_id, deduct_hours, status, created_at, updated_at) VALUES
(1, '车库创客', 1, 1, NULL, 'ACTIVE', NOW(), NOW()),
(2, '承乐篮球', 2, 2, NULL, 'ACTIVE', NOW(), NOW()),
(3, '阿帕图',   3, 3, NULL, 'ACTIVE', NOW(), NOW());

-- ---------------- 入班：吴天宇三门课都在上 ----------------
INSERT INTO `clazz_student` (clazz_id, student_id, joined_at, left_at, status) VALUES
(1, 1, DATE_SUB(NOW(), INTERVAL 7 DAY), NULL, 'IN'),
(2, 1, DATE_SUB(NOW(), INTERVAL 7 DAY), NULL, 'IN'),
(3, 1, DATE_SUB(NOW(), INTERVAL 7 DAY), NULL, 'IN');

-- ---------------- 法定节假日：批量排课默认跳过 ----------------
INSERT INTO `holiday` (holiday_date, name, created_at) VALUES
('2027-01-01', '元旦', NOW()),
('2027-01-02', '元旦假期', NOW()),
('2027-01-03', '元旦假期', NOW()),
('2027-02-06', '春节', NOW());

-- ---------------- 课次：未来 90 天，按班级固定时段生成 ----------------
INSERT INTO `lesson` (
  clazz_id, teacher_id, course_type_id, lesson_date, start_time, end_time,
  deduct_hours, status, source, owner_student_id, created_at, updated_at
)
WITH RECURSIVE days AS (
  SELECT CURDATE() AS dt
  UNION ALL
  SELECT DATE_ADD(dt, INTERVAL 1 DAY)
  FROM days
  WHERE dt < DATE_ADD(CURDATE(), INTERVAL 90 DAY)
)
SELECT 1, 1, 1, dt, '09:00:00', '10:30:00', 1.50, 'SCHEDULED', 'CLASS', NULL, NOW(), NOW()
FROM days
WHERE DAYOFWEEK(dt) = 7
  AND dt NOT IN (SELECT holiday_date FROM holiday)
UNION ALL
SELECT 3, 3, 3, dt, '13:30:00', '15:30:00', 2.00, 'SCHEDULED', 'CLASS', NULL, NOW(), NOW()
FROM days
WHERE DAYOFWEEK(dt) = 7
  AND dt NOT IN (SELECT holiday_date FROM holiday)
UNION ALL
SELECT 2, 2, 2, dt, '17:20:00', '18:50:00', 1.00, 'SCHEDULED', 'CLASS', NULL, NOW(), NOW()
FROM days
WHERE DAYOFWEEK(dt) = 1
  AND dt NOT IN (SELECT holiday_date FROM holiday);
