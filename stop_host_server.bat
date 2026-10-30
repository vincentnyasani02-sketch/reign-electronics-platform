@echo off
title Reign Electronics — Stop Host Server
color 0C
cd /d "%~dp0"

echo =====================================================================
echo           REIGN ELECTRONICS — STOPPING HOST SERVER
echo =====================================================================
echo.

:: 1. Terminate process on Port 5000
echo [*] Checking for processes listening on port 5000...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :5000 ^| findstr LISTENING') do (
    echo [*] Terminating PID %%a on port 5000...
    taskkill /f /pid %%a >nul 2>&1
)

:: 2. Terminate any orphaned ngrok processes
tasklist /fi "imagename eq ngrok.exe" | findstr /i "ngrok.exe" >nul 2>&1
if %errorlevel% equ 0 (
    echo [*] Terminating ngrok tunnel process...
    taskkill /f /im ngrok.exe >nul 2>&1
)

echo.
echo [v] Reign Server and tunnels stopped successfully.
echo.
timeout /t 3
