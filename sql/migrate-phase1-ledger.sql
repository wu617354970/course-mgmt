-- 本期：个人补课课次字段。已有库执行本文件即可，不必重建。
-- 若列已存在，对应 ALTER 会失败，可忽略后继续。

ALTER TABLE lesson
  ADD COLUMN source VARCHAR(16) NOT NULL DEFAULT 'CLASS' COMMENT 'CLASS=班级课次 MANUAL=个人补课/补录' AFTER status,
  ADD COLUMN owner_student_id BIGINT NULL COMMENT 'MANUAL 课次所属学员；CLASS 为空' AFTER source;
