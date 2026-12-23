# 数据库脚本

## 描述

这里放课程管理系统的建表、初始化数据和清理脚本。日常重建库只需要 `schema.sql` 和 `data.sql`。

## 文件

| 文件 | 用途 |
|---|---|
| `schema.sql` | 重建 15 张表，会清空现有数据 |
| `data.sql` | 写入当前项目的账号、老师、学员、班级、课表和节假日 |
| `init.bat` | 依次执行上面两个脚本 |
| `cleanup-e2e.sql` | 清理 Playwright 产生的 `E2E` 前缀数据 |
| `cleanup-test-data.sql` | 清理接口自测产生的 `自测` 前缀数据 |
| `migrate-*.sql` | 旧库升级用。全新初始化不必执行 |
| `backup-*.sql` | 历史备份，不参与初始化 |

## 初始化

本机库账号与 `backend/src/main/resources/application.yml` 一致：`course / course123`。

```bat
cd /d course-mgmt\sql
init.bat
```

或手动执行：

```bat
set MYSQL_PWD=course123
"H:\mysql8.4\bin\mysql.exe" --host=127.0.0.1 --port=3306 --user=course --default-character-set=utf8mb4 course_mgmt < schema.sql
"H:\mysql8.4\bin\mysql.exe" --host=127.0.0.1 --port=3306 --user=course --default-character-set=utf8mb4 course_mgmt < data.sql
```

## 初始化后的账号

| 用户名 | 密码 | 角色 | 绑定 |
|---|---|---|---|
| admin | admin123 | 管理员 | — |
| chelizi | 123456 | 老师 | 车厘子 |
| liang | 123456 | 老师 | 梁教练 |
| jenny | 123456 | 老师 | Jenny |
| wty | 123456 | 学员 | 吴天宇 |

## 初始化后的业务数据

- 老师 3 人，学员 1 人，课程 3 门，班级 3 个
- 吴天宇已入 3 个班，尚未充课时
- 课次覆盖今天起 90 天，周六乐高/英语、周日篮球，法定节假日不排课
