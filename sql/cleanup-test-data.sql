-- 清理 verify.py 产生的测试数据（名称以 自测 开头），保留原始种子数据
-- 用法：
--   set MYSQL_PWD=course123
--   H:\mysql8.4\bin\mysql.exe --host=127.0.0.1 --port=3306 --user=course --default-character-set=utf8mb4 course_mgmt < sql\cleanup-test-data.sql

DROP TEMPORARY TABLE IF EXISTS tmp_stu;
DROP TEMPORARY TABLE IF EXISTS tmp_clz;
CREATE TEMPORARY TABLE tmp_stu AS SELECT id FROM student WHERE name LIKE '自测学员%';
CREATE TEMPORARY TABLE tmp_clz AS SELECT id FROM clazz WHERE name LIKE '自测班级%';

DELETE FROM hour_ledger   WHERE student_id IN (SELECT id FROM tmp_stu);
DELETE FROM attendance    WHERE student_id IN (SELECT id FROM tmp_stu);
DELETE FROM leave_request WHERE student_id IN (SELECT id FROM tmp_stu);

DELETE FROM hour_ledger   WHERE lesson_id IN (SELECT id FROM lesson WHERE clazz_id IN (SELECT id FROM tmp_clz));
DELETE FROM attendance    WHERE lesson_id IN (SELECT id FROM lesson WHERE clazz_id IN (SELECT id FROM tmp_clz));
DELETE FROM lesson        WHERE clazz_id IN (SELECT id FROM tmp_clz);

DELETE FROM clazz_student WHERE clazz_id IN (SELECT id FROM tmp_clz);
DELETE FROM operation_log WHERE target_type = 'LESSON'
                          AND target_id NOT IN (SELECT id FROM lesson);
DELETE FROM clazz         WHERE id IN (SELECT id FROM tmp_clz);

DELETE FROM `user`   WHERE teacher_id IN (SELECT id FROM teacher WHERE name LIKE '自测老师%')
                        OR student_id IN (SELECT id FROM tmp_stu);
DELETE FROM teacher  WHERE name LIKE '自测老师%';
DELETE FROM student  WHERE id IN (SELECT id FROM tmp_stu);
DELETE FROM course_type WHERE name LIKE '自测类型%';

DROP TEMPORARY TABLE IF EXISTS tmp_stu;
DROP TEMPORARY TABLE IF EXISTS tmp_clz;

SELECT 'user' t, COUNT(*) c FROM `user`
UNION ALL SELECT 'teacher', COUNT(*) FROM teacher
UNION ALL SELECT 'student', COUNT(*) FROM student
UNION ALL SELECT 'course_type', COUNT(*) FROM course_type
UNION ALL SELECT 'clazz', COUNT(*) FROM clazz
UNION ALL SELECT 'clazz_student', COUNT(*) FROM clazz_student
UNION ALL SELECT 'lesson', COUNT(*) FROM lesson
UNION ALL SELECT 'attendance', COUNT(*) FROM attendance
UNION ALL SELECT 'leave_request', COUNT(*) FROM leave_request
UNION ALL SELECT 'hour_ledger', COUNT(*) FROM hour_ledger
UNION ALL SELECT 'operation_log', COUNT(*) FROM operation_log;
