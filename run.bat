@echo off
cd /d "%~dp0"
if not exist "lib\mysql-connector-j.jar" (
 echo [ERROR] Put MySQL Connector/J in lib and rename it mysql-connector-j.jar
 pause
 exit /b 1
)
where javac >nul 2>nul
if errorlevel 1 (
 echo [ERROR] JDK 17+ is not installed or not in PATH.
 pause
 exit /b 1
)
if not exist bin mkdir bin
echo Compiling...
javac -cp "lib\mysql-connector-j.jar" -d bin src\*.java
if errorlevel 1 (
 echo Compilation failed.
 pause
 exit /b 1
)
java -cp "bin;lib\mysql-connector-j.jar" Main
pause
