@echo off
chcp 936 >nul
setlocal
title 课程管理系统 - UI 端到端测试 (Playwright)

echo ============================================================
echo   课程管理系统 UI 端到端测试
echo   前置：MySQL 3306 已启动、后端 8082 已启动、前端 5175
echo ============================================================
echo.

cd /d "%~dp0e2e"

where node >nul 2>nul
if errorlevel 1 (
  echo [X] 找不到 node，请把 Node 目录加入 PATH 后重试
  pause
  exit /b 1
)

netstat -ano | findstr ":8082" | findstr LISTENING >nul
if errorlevel 1 (
  echo [X] 后端 8082 未启动，请先运行 backend\run.bat
  pause
  exit /b 1
)

if not exist node_modules (
  echo [1/2] 首次运行，安装 Playwright 依赖 ...
  call npm install --no-audit --no-fund
  if errorlevel 1 (
    echo [X] 依赖安装失败
    pause
    exit /b 1
  )
) else (
  echo [1/2] 依赖已就绪
)

echo [2/2] 运行 12 个界面用例（系统 Edge，无头模式）...
echo.
call npx playwright test %*
set RC=%ERRORLEVEL%

echo.
if %RC% equ 0 (
  echo [OK] 全部通过
) else (
  echo [NG] 有用例失败，报告见 e2e\playwright-report\index.html
)
echo HTML 报告：npx playwright show-report
echo 清理测试数据：见 sql\cleanup-e2e.sql
echo.
if %RC% neq 0 pause
exit /b %RC%
