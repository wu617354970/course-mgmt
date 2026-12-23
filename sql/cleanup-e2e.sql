-- 清理 Playwright E2E 测试数据（名字前缀 E2E / 账号前缀 e2e_）
-- 用法：
--   H:\mysql8.4\bin\mysql.exe --host=127.0.0.1 --port=3306 --user=course --default-character-set=utf8mb4 course_mgmt < sql\cleanup-e2e.sql
-- 注意：删完请核对种子学员（吴天宇）是否还在；它不带 E2E 前缀，不会被删。
-- 2026-11-10 修：原版漏掉 refund / makeup_credit / E2E 自建课程类型，
--   且审计日志只按 target_type='STUDENT' 清，漏了手工课消的 LESSON 类日志，
--   会留下「指向已删学员/课次的悬空行」。已补齐。

-- 审计日志（目标可能是学员，也可能是 E2E 班级下的课次）
DELETE FROM operation_log
WHERE (target_type = 'STUDENT'
       AND target_id IN (SELECT id FROM student WHERE name LIKE 'E2E%'))
   OR (target_type = 'LESSON'
       AND target_id IN (SELECT id FROM lesson
                          WHERE clazz_id IN (SELECT id FROM clazz WHERE name LIKE 'E2E%')));

-- 请假
DELETE FROM leave_request
WHERE student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%');

-- 课时流水
DELETE FROM hour_ledger
WHERE student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%');

-- 考勤（按学员或按 E2E 班级的课次）
DELETE FROM attendance
WHERE student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%')
   OR lesson_id IN (SELECT id FROM lesson WHERE clazz_id IN (SELECT id FROM clazz WHERE name LIKE 'E2E%'));

-- 课次
DELETE FROM lesson
WHERE clazz_id IN (SELECT id FROM clazz WHERE name LIKE 'E2E%');

-- 入班关系
DELETE FROM clazz_student
WHERE student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%')
   OR clazz_id IN (SELECT id FROM clazz WHERE name LIKE 'E2E%');

-- 班级
DELETE FROM clazz WHERE name LIKE 'E2E%';

-- 课时包
DELETE FROM student_course_hours
WHERE student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%');

-- 退费单与补课凭证（D34/D33）：必须先于删学员，否则留下悬空记录
DELETE FROM refund
WHERE student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%');

DELETE FROM makeup_credit
WHERE student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%');

-- 登录账号（学员账号 或 e2e_ 前缀）
DELETE FROM `user`
WHERE username LIKE 'e2e\_%'
   OR student_id IN (SELECT id FROM student WHERE name LIKE 'E2E%');

-- 学员（同一张表，不能再写子查询）
DELETE FROM student WHERE name LIKE 'E2E%';

-- e2e 自建的课程类型（global-setup 里 ensureCt 建的，名字带 E2E 前缀）
DELETE FROM course_type WHERE name LIKE 'E2E%';

-- 兜底：清掉指向已不存在主体的「悬空记录」
-- 为什么需要：上一轮清理已把 E2E 学员/班级删了，本轮再用
-- student_id IN (SELECT ... LIKE 'E2E%') 就永远筛不到——这些行会跨轮次残留。
DELETE FROM refund WHERE student_id NOT IN (SELECT id FROM student);
DELETE FROM makeup_credit WHERE student_id NOT IN (SELECT id FROM student);
DELETE FROM operation_log WHERE detail LIKE '%E2E%';
DELETE FROM operation_log WHERE target_type = 'LESSON' AND target_id NOT IN (SELECT id FROM lesson);

SELECT '清理完成，剩余学员：' AS msg;
SELECT id, name, remain_hours FROM student ORDER BY id;
