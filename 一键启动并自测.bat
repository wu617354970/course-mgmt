@echo off
setlocal
cd /d %~dp0
set "ROOT=%~dp0"
set "NODE=%ROOT%.tools\node"
title 课程管理系统 - 一键启动并自测

echo ============================================================
echo   课程管理系统  一键启动 + 自测
echo ============================================================
echo.

echo [1/5] 检查 MySQL(127.0.0.1:3306) ...
netstat -ano -p TCP | findstr ":3306" | findstr LISTENING >nul
if errorlevel 1 (
    echo       未运行，正在启动 H:\mysql8.4 ...
    if not exist "H:\mysql8.4\bin\mysqld.exe" (
        echo       [ERROR] 找不到 H:\mysql8.4\bin\mysqld.exe，请手动启动 MySQL
        goto :end
    )
    start "mysql8.4" /min "H:\mysql8.4\bin\mysqld.exe" --basedir=H:\mysql8.4 --datadir=H:\mysql8.4\data --port=3306
    timeout /t 10 >nul
) else (
    echo       已在运行
)

echo [2/5] 编译后端 ...
cd /d "%ROOT%backend"
call mvn -o -q -B -DskipTests compile
if errorlevel 1 (
    echo       [ERROR] 后端编译失败
    goto :end
)
call mvn -o -q -B dependency:build-classpath -Dmdep.outputFile=target\cp.txt
if errorlevel 1 (
    echo       [ERROR] 生成 classpath 失败
    goto :end
)
echo       编译完成，classpath 已生成

echo [3/5] 启动后端（8082）...
start "course-mgmt-backend" cmd /c ""%ROOT%backend\run.bat""
echo       已在新窗口启动，日志见 backend\run.log

echo [4/5] 运行验收自测（56 个断言）...
cd /d "%ROOT%"
set "PY="
where python >nul 2>nul && set "PY=python"
if not defined PY if exist "G:\coala\Coala\runtimes\bin\cpython\python\python.exe" set "PY=G:\coala\Coala\runtimes\bin\cpython\python\python.exe"
if not defined PY (
    echo       [WARN] 未找到 python，跳过自测。可手动打开 http://127.0.0.1:8082
    goto :frontend
)
"%PY%" scripts\verify.py
echo       明细见 scripts\自测结果.md

:frontend
echo [5/5] 构建前端 ...
if not exist "%NODE%\npm.cmd" (
    echo       [SKIP] 未找到便携版 Node（%NODE%）
    goto :end
)
set "PATH=%NODE%;%PATH%"
cd /d "%ROOT%frontend"
if not exist node_modules (
    call npm install --no-audit --no-fund --ignore-scripts --cache .npm-cache
)
call npm run build
if errorlevel 1 (
    echo       [WARN] 前端构建失败，见上方输出
) else (
    echo       前端构建完成：frontend\dist
)

:end
echo.
echo ============================================================
echo   完成。后端窗口请保留（关闭即停止服务）
echo   前端开发模式：cd frontend 然后 npm run dev  (http://127.0.0.1:5175)
echo ============================================================
pause
