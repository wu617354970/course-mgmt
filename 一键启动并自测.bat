@echo off
setlocal
cd /d %~dp0
set "ROOT=%~dp0"
set "NODE=%ROOT%.tools\node"
title Course Management - Start and Self Test

echo ============================================================
echo   Course Management  Start + Self Test
echo ============================================================
echo.

echo [1/5] Checking MySQL (127.0.0.1:3306) ...
netstat -ano -p TCP | findstr ":3306" | findstr LISTENING >nul
if errorlevel 1 (
    echo       Not running. Starting H:\mysql8.4 ...
    if not exist "H:\mysql8.4\bin\mysqld.exe" (
        echo       [ERROR] H:\mysql8.4\bin\mysqld.exe not found. Start MySQL manually.
        goto :end
    )
    start "mysql8.4" /min "H:\mysql8.4\bin\mysqld.exe" --basedir=H:\mysql8.4 --datadir=H:\mysql8.4\data --port=3306
    timeout /t 10 >nul
) else (
    echo       Already running
)

echo [2/5] Compiling backend ...
cd /d "%ROOT%backend"
call mvn -o -q -B -DskipTests compile
if errorlevel 1 (
    echo       [ERROR] Backend compile failed
    goto :end
)
call mvn -o -q -B dependency:build-classpath -Dmdep.outputFile=target\cp.txt
if errorlevel 1 (
    echo       [ERROR] Failed to generate classpath
    goto :end
)
echo       Compile finished. Classpath generated.

echo [3/5] Starting backend on port 8082 ...
start "course-mgmt-backend" cmd /c ""%ROOT%backend\run.bat""
echo       Started in a new window. Log: backend\run.log

echo [4/5] Running acceptance self-test (56 assertions) ...
cd /d "%ROOT%"
set "PY="
where python >nul 2>nul && set "PY=python"
if not defined PY if exist "G:\coala\Coala\runtimes\bin\cpython\python\python.exe" set "PY=G:\coala\Coala\runtimes\bin\cpython\python\python.exe"
if not defined PY (
    echo       [WARN] Python not found. Skipping self-test. Open http://127.0.0.1:8082 manually.
    goto :frontend
)
"%PY%" scripts\verify.py
echo       Details are written by scripts\verify.py

:frontend
echo [5/5] Building frontend ...
if not exist "%NODE%\npm.cmd" (
    echo       [SKIP] Portable Node not found (%NODE%)
    goto :end
)
set "PATH=%NODE%;%PATH%"
cd /d "%ROOT%frontend"
if not exist node_modules (
    call npm install --no-audit --no-fund --ignore-scripts --cache .npm-cache
)
call npm run build
if errorlevel 1 (
    echo       [WARN] Frontend build failed. See output above.
) else (
    echo       Frontend build finished: frontend\dist
)

:end
echo.
echo ============================================================
echo   Done. Keep the backend window open. Closing it stops the service.
echo   Frontend dev mode: cd frontend then npm run dev  (http://127.0.0.1:5175)
echo ============================================================
pause
