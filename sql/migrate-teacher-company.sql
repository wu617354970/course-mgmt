-- 老师档案增加所属公司，供跨机构报班时区分
SET NAMES utf8mb4;

SET @col_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'teacher'
    AND COLUMN_NAME = 'company'
);

SET @ddl := IF(
  @col_exists = 0,
  'ALTER TABLE teacher ADD COLUMN company VARCHAR(64) NULL COMMENT ''所属公司/机构'' AFTER phone, ADD KEY idx_teacher_company (company)',
  'SELECT ''company already exists'' AS info'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
