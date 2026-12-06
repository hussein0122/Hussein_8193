@echo off
setlocal
cd /d "%~dp0"
title Minassa Local Launcher

echo ==========================================
echo       MINASSA - LOCAL DEVELOPMENT
echo ==========================================
echo.

where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Java is not installed or not on PATH.
  echo Install JDK 21, then reopen this file.
  pause
  exit /b 1
)
where mvn >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Maven is not installed or not on PATH.
  echo Install Maven 3.9+ and reopen this file.
  pause
  exit /b 1
)

if not exist data mkdir data

echo Enter the first administrator account details.
echo Password must contain at least 12 characters.
echo These values are used only by this local run.
echo.
set "ADMIN_EMAIL="
set /p "ADMIN_EMAIL=Administrator email: "
if "%ADMIN_EMAIL%"=="" (
  echo [ERROR] Email is required.
  pause
  exit /b 1
)
set "ADMIN_PASSWORD="
set /p "ADMIN_PASSWORD=Administrator password: "
if "%ADMIN_PASSWORD:~11,1%"=="" (
  echo [ERROR] Password must be at least 12 characters.
  pause
  exit /b 1
)

set "DATABASE_URL=jdbc:sqlite:./data/minassa.db"
set "MINASSA_API_URL=http://localhost:8080"

echo.
echo [1/3] Building local Java API and SQLite database dependencies...
call mvn -B -f backend/pom.xml test package
if errorlevel 1 (
  echo [ERROR] API build failed.
  pause
  exit /b 1
)

echo.
echo [2/3] Building Windows desktop application...
call mvn -B -f desktop/pom.xml test package
if errorlevel 1 (
  echo [ERROR] Desktop build failed.
  pause
  exit /b 1
)

echo.
echo [3/3] Starting local API...
start "Minassa Local API" /D "%~dp0" cmd /k "java -jar backend\target\exam-platform-api-2.0.0.jar"

echo Waiting for API health check...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$deadline=(Get-Date).AddSeconds(90); do { try { $r=Invoke-RestMethod 'http://localhost:8080/api/health' -TimeoutSec 3; if ($r.status -eq 'ok') { exit 0 } } catch {}; Start-Sleep -Seconds 2 } while ((Get-Date) -lt $deadline); exit 1"
if errorlevel 1 (
  echo [ERROR] API did not become ready. Check the Minassa Local API window.
  pause
  exit /b 1
)

echo.
echo Local database: %~dp0data\minassa.db
echo API: http://localhost:8080
echo Starting Minassa desktop...
echo Close the "Minassa Local API" window when you finish.
echo.
java -jar desktop\target\minassa-desktop-1.0.0.jar
