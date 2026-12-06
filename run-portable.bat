@echo off
setlocal
cd /d "%~dp0"
title Minassa Local

set "JAVA=%~dp0runtime\bin\java.exe"
if not exist "%JAVA%" (
  echo [ERROR] Bundled Java runtime was not found.
  pause
  exit /b 1
)
if not exist data mkdir data

echo ==========================================
echo          MINASSA - LOCAL APP
echo ==========================================
echo This version runs locally and uses SQLite.
echo Enter the first administrator account.
echo Password must contain at least 12 characters.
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
echo Starting local database API...
start "Minassa Local API" /D "%~dp0" cmd /k ""%JAVA%" -jar "%~dp0app\exam-platform-api-2.0.0.jar""

echo Waiting for local API...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$deadline=(Get-Date).AddSeconds(90); do { try { $r=Invoke-RestMethod 'http://localhost:8080/api/health' -TimeoutSec 3; if ($r.status -eq 'ok') { exit 0 } } catch {}; Start-Sleep -Seconds 2 } while ((Get-Date) -lt $deadline); exit 1"
if errorlevel 1 (
  echo [ERROR] API did not start. Check the Minassa Local API window.
  pause
  exit /b 1
)

echo.
echo Database: %~dp0data\minassa.db
echo Starting Minassa...
"%JAVA%" -jar "%~dp0app\minassa-desktop-1.0.0.jar"
echo.
echo Close the Minassa Local API window to stop the local server.
pause
