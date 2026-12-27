@echo off
title Reign Electronics & Mali Mali — Stop System Controller
color 0C
cd /d "%~dp0"

echo =====================================================================
echo         REIGN ELECTRONICS & MALI MALI — STOPPING SYSTEM
echo =====================================================================
echo.

:: 1. Terminate process on Port 5000 (Waitress Backend)
echo [*] Releasing port 5000...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :5000 ^| findstr LISTENING 2^>nul') do (
    echo  [*] Terminating process PID %%a on port 5000...
    taskkill /f /pid %%a >nul 2>&1
)

:: 2. Terminate Cloudflared & Ngrok tunnels
echo [*] Terminating tunnel processes...
taskkill /f /im cloudflared.exe >nul 2>&1
taskkill /f /im ngrok.exe >nul 2>&1

:: 3. Terminate python tunnel service
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*run_tunnel_service.py*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }" >nul 2>&1

:: 4. Clean up status files
del /f /q "active_public_domains.txt" >nul 2>&1
del /f /q "%TEMP%\reign_cf_url.txt" >nul 2>&1

echo.
echo [v] Reign System stopped successfully. All ports and tunnels closed.
echo.
timeout /t 3
