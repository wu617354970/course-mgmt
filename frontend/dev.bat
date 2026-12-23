@echo off
cd /d %~dp0
set "PATH=%~dp0..\.tools\node;%PATH%"
set "LOG=%~dp0dev.log"
echo [%DATE% %TIME%] ---- start vite dev ---- > "%LOG%"
call npm run dev -- --host 127.0.0.1 --port 5175 --strictPort >> "%LOG%" 2>&1
echo [%DATE% %TIME%] ---- exit %ERRORLEVEL% ---- >> "%LOG%"
