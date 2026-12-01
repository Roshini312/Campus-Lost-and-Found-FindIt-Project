@echo off
cd /d "%~dp0"

if not exist "lib\mysql-connector-j.jar" (
    echo [ERROR] MySQL Connector/J not found.
    pause
    exit /b 1
)

if not exist bin mkdir bin

echo Compiling...
javac --add-modules jdk.httpserver -cp "lib\mysql-connector-j.jar" -d bin src\*.java

if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)

echo Starting FindIt Web Server...
java --add-modules jdk.httpserver -cp "bin;lib\mysql-connector-j.jar" WebServer

pause