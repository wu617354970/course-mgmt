@echo off
cd /d %~dp0
set "MYSQL=H:\mysql8.4\bin\mysql.exe"
set "MYSQL_PWD=course123"

if not exist "%MYSQL%" (
  echo [ERROR] MySQL client not found: %MYSQL%
  exit /b 1
)

echo [1/2] schema.sql ...
"%MYSQL%" --host=127.0.0.1 --port=3306 --user=course --default-character-set=utf8mb4 course_mgmt < schema.sql
if errorlevel 1 (
  echo [ERROR] schema.sql failed
  exit /b 1
)

echo [2/2] data.sql ...
"%MYSQL%" --host=127.0.0.1 --port=3306 --user=course --default-character-set=utf8mb4 course_mgmt < data.sql
if errorlevel 1 (
  echo [ERROR] data.sql failed
  exit /b 1
)

echo [OK] database initialized