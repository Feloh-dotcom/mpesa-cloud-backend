@echo off
REM =====================================================
REM M-Pesa Backend Build and Run Script (Windows)
REM =====================================================

echo ========================================
echo M-Pesa Backend - Build ^& Run
echo ========================================
echo.

REM Check if Maven is installed
where mvn >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Maven not found. Please install Maven first.
    pause
    exit /b 1
)

echo Building project...
call mvn clean package

if %ERRORLEVEL% NEQ 0 (
    echo Build failed!
    pause
    exit /b 1
)

echo Build successful!
echo.

REM Check if JAR was created
if not exist "target\mpesa-cloud-backend-1.0.0.jar" (
    echo ERROR: JAR file not found
    pause
    exit /b 1
)

echo Starting backend...
echo.

REM Run the JAR
java -jar target\mpesa-cloud-backend-1.0.0.jar

pause
