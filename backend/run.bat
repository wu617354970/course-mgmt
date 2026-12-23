@echo off
cd /d %~dp0
set "LOG=%~dp0run.log"

if not exist target\classes (
  echo [ERROR] target\classes missing, run: mvn -o -DskipTests compile
  exit /b 1
)
if not exist target\cp.txt (
  echo [ERROR] target\cp.txt missing, run: mvn -o dependency:build-classpath -Dmdep.outputFile=target\cp.txt
  exit /b 1
)

set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not exist "%JAVA_EXE%" set "JAVA_EXE=D:\software\JDK8\bin\java.exe"
if not exist "%JAVA_EXE%" set "JAVA_EXE=java"

rem cp.txt 是单行超长文本，set /p 会截断（1023 字符上限），必须用 for /f 读
set "CP="
for /f "usebackq delims=" %%i in ("target\cp.txt") do set "CP=%%i"

if not defined CP (
  echo [ERROR] failed to read target\cp.txt
  exit /b 1
)

echo [INFO] java = %JAVA_EXE% > "%LOG%"
echo [INFO] classpath length ok >> "%LOG%"
echo [INFO] starting CourseMgmtApplication ... >> "%LOG%"

"%JAVA_EXE%" -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai -cp "target\classes;%CP%" com.thunisoft.course.CourseMgmtApplication >> "%LOG%" 2>&1
echo [INFO] exit code %ERRORLEVEL% >> "%LOG%"
