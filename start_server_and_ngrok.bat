@echo off
title Reign Electronics - Server & Ngrok Admin Launcher
color 0A
cd /d "%~dp0"

echo =====================================================================
echo           REIGN ELECTRONICS & MALI MALI - ADMIN LAUNCHER
echo =====================================================================
echo.

:: 1. Check & Start Backend Server on Port 5000
netstat -ano | findstr :5000 >nul 2>&1
if %errorlevel% neq 0 (
    echo [*] Starting Waitress backend server on port 5000...
    start "Reign Backend Server (Port 5000)" cmd /k "cd /d %~dp0 && .\backend\.venv\Scripts\python.exe .\backend\wsgi.py"
    timeout /t 4 /nobreak >nul
) else (
    echo [v] Backend server is already running on port 5000.
)

:: 2. Check & Start Ngrok Tunnel
tasklist /fi "imagename eq ngrok.exe" | findstr /i "ngrok.exe" >nul 2>&1
if %errorlevel% neq 0 (
    echo [*] Starting ngrok tunnel on port 5000...
    start "Ngrok Tunnel" /min "C:\Users\HP\AppData\Local\Programs\Python\Python313\Scripts\ngrok.exe" http 5000
    timeout /t 4 /nobreak >nul
) else (
    echo [v] Ngrok tunnel is already active.
)

:: 3. Query Ngrok Public URL and Open Admin Page
echo [*] Fetching online tunnel URL...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$attempts = 0;" ^
    "$ngrokUrl = $null;" ^
    "while ($attempts -lt 10 -and -not $ngrokUrl) {" ^
    "    try {" ^
    "        $res = Invoke-RestMethod -Uri 'http://127.0.0.1:4040/api/tunnels' -TimeoutSec 3;" ^
    "        $ngrokUrl = $res.tunnels[0].public_url;" ^
    "    } catch {" ^
    "        Start-Sleep -Seconds 1;" ^
    "        $attempts++;" ^
    "    }" ^
    "};" ^
    "if ($ngrokUrl) {" ^
    "    $adminUrl = $ngrokUrl + '/admin/';" ^
    "    Write-Host '=====================================================================' -ForegroundColor Cyan;" ^
    "    Write-Host '   SUCCESS! YOUR ADMIN PORTAL IS LIVE ONLINE VIA NGROK:' -ForegroundColor Green;" ^
    "    Write-Host \"   Admin URL: $adminUrl\" -ForegroundColor Yellow;" ^
    "    Write-Host \"   API Base:  $ngrokUrl/api\" -ForegroundColor Yellow;" ^
    "    Write-Host '=====================================================================' -ForegroundColor Cyan;" ^
    "    Start-Process $adminUrl;" ^
    "} else {" ^
    "    Write-Host 'Could not retrieve ngrok URL automatically. Opening local admin portal...' -ForegroundColor Red;" ^
    "    Start-Process 'http://127.0.0.1:5000/admin/';" ^
    "}"

echo.
echo Press any key to close this launcher window (services keep running in background)...
pause >nul
