
@echo off
cd /d "%~dp0"

title HomeScript Compiler

echo ========================================
echo       HOMESCRIPT COMPILER v1.0
echo ========================================
echo.

where javac >nul 2>&1

if errorlevel 1 (
    echo Java JDK not found.
    echo Install Java and configure PATH.
    pause
    exit /b 1
)

if not exist build mkdir build

echo Compiling HomeScript...
echo.

javac -encoding UTF-8 -d build source\*.java frontend\*.java

if errorlevel 1 (
    echo.
    echo Compilation Failed!
    pause
    exit /b 1
)

echo Compilation Successful!
echo.
echo Launching HomeScript...

java -cp build CompilerGUI

if errorlevel 1 (
    echo.
    echo Application execution failed.
    pause
    exit /b 1
)
