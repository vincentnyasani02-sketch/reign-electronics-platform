@echo off
setlocal EnableDelayedExpansion
title Reign Electronics & Mali Mali — Server & Ngrok Live Console
color 0B
cd /d "%~dp0"

echo =====================================================================
echo    REIGN ELECTRONICS & MALI MALI — SERVER & NGROK LIVE GATEWAY
echo =====================================================================
echo.

:: 1. Verify and Start PostgreSQL Service
echo [*] Checking PostgreSQL database service...
powershell -NoProfile -Command "$svc = Get-Service *postgres* -ErrorAction SilentlyContinue | Select-Object -First 1; if ($svc -and $svc.Status -ne 'Running') { Write-Host '  [*] Starting PostgreSQL database service...' -ForegroundColor Yellow; Start-Service $svc.Name } elseif ($svc) { Write-Host '  [v] PostgreSQL is active and running.' -ForegroundColor Green }"

:: 2. Terminate any stale background ngrok to guarantee fresh visible window
echo [*] Ensuring fresh live console for Ngrok...
taskkill /f /im ngrok.exe >nul 2>&1

:: 3. Check & Start Waitress Production Backend on Port 5000
netstat -ano | findstr :5000 | findstr LISTENING >nul 2>&1
if %errorlevel% neq 0 (
    echo [*] Starting Reign Waitress Production Server on port 5000...
    start "Reign Backend Live Console (Port 5000)" cmd /k "cd /d %~dp0backend && .venv\Scripts\python.exe wsgi.py"
) else (
    echo [*] Restarting Backend Server to attach live request console...
    powershell -NoProfile -Command "$p = (Get-NetTCPConnection -LocalPort 5000 -ErrorAction SilentlyContinue).OwningProcess; if ($p) { Stop-Process -Id $p -Force -ErrorAction SilentlyContinue }" >nul 2>&1
    timeout /t 1 /nobreak >nul
    start "Reign Backend Live Console (Port 5000)" cmd /k "cd /d %~dp0backend && .venv\Scripts\python.exe wsgi.py"
)

echo [*] Waiting for backend to initialize...
for /l %%i in (1,1,15) do (
    curl.exe -s http://127.0.0.1:5000/api/health >nul 2>&1
    if !errorlevel! equ 0 (
        echo  [v] Backend server is healthy on port 5000.
        goto :backend_ready
    )
    timeout /t 1 /nobreak >nul
)
:backend_ready

:: 4. Start Interactive Ngrok Tunnel in Dedicated Visible Window
echo.
echo [*] Launching Ngrok interactive live console...
start "Ngrok Live Request Stream (Port 5000)" cmd /k "ngrok http 5000"

:: 5. Retrieve Active Ngrok Public URL from local API
echo [*] Capturing live Ngrok public URL...
set "NGROK_URL="
for /l %%i in (1,1,15) do (
    timeout /t 1 /nobreak >nul
    for /f "tokens=*" %%u in ('powershell -NoProfile -ExecutionPolicy Bypass -Command "try { (Invoke-RestMethod -Uri 'http://127.0.0.1:4040/api/tunnels' -TimeoutSec 2).tunnels[0].public_url } catch {}" 2^>nul') do (
        if not "%%u"=="" (
            set "NGROK_URL=%%u"
            goto :ngrok_captured
        )
    )
)

:ngrok_captured
if defined NGROK_URL (
    echo !NGROK_URL! > "%TEMP%\reign_ngrok_url.txt"
    echo  [v] Ngrok Public HTTPS URL: !NGROK_URL!
    
    :: Copy to Windows Clipboard for effortless pasting
    powershell -NoProfile -Command "Set-Clipboard -Value '!NGROK_URL!'" >nul 2>&1
    echo  [v] Copied to clipboard! (Ready to paste into mobile app or browser)
    
    :: Update backend .env PUBLIC_URL
    powershell -NoProfile -Command "$f='backend\.env'; if (Test-Path $f) { (Get-Content $f) -replace 'PUBLIC_URL=.*', 'PUBLIC_URL=!NGROK_URL!' -replace 'NGROK_URL=.*', 'NGROK_URL=!NGROK_URL!' | Set-Content $f }" >nul 2>&1
) else (
    echo  [!] Ngrok window is running. Inspect the interactive window for the URL.
)

:: 5. Detect Active Wi-Fi / LAN IP
set "LAN_IP=192.168.100.174"
for /f "tokens=2 delims=:" %%A in ('ipconfig ^| findstr /c:"IPv4 Address" ^| findstr /v "127.0.0.1"') do (
    for /f "tokens=1" %%B in ("%%A") do set "LAN_IP=%%B"
)

:: 6. Display Full Server & Connection Dashboard
echo.
echo =====================================================================
echo             REIGN ELECTRONICS SERVER IS NOW LIVE!
echo =====================================================================
echo.
echo   [1] LOCAL ACCESS (On this PC):
echo       Admin Portal:   http://localhost:5000/admin/
echo       Storefront:     http://localhost:5000/
echo       API Health:     http://localhost:5000/api/health
echo.
echo   [2] LOCAL WI-FI ACCESS (Phone / Android App on Same Wi-Fi):
echo       Mobile API:     http://!LAN_IP!:5000/api
echo       Admin on Phone: http://!LAN_IP!:5000/admin/
echo.
if defined NGROK_URL (
    echo   [3] NGROK PUBLIC ONLINE ACCESS (Anywhere on the Internet):
    echo       Public Store:   !NGROK_URL!/
    echo       Public Admin:   !NGROK_URL!/admin/
    echo       Android API:    !NGROK_URL!/api
    echo.
)
echo   [4] NGROK LIVE INSPECTION CONSOLE:
echo       Web Dashboard:  http://127.0.0.1:4040
echo.
echo   * Admin Login:     admin@reignshop.com / ReignPassword2026!
echo =====================================================================
echo.

:: 7. Automatically Open Admin Portal in Default Browser
if defined NGROK_URL (
    echo [*] Opening Online Admin Portal via Ngrok URL...
    start "" "!NGROK_URL!/admin/"
) else (
    echo [*] Opening Local Admin Portal...
    start "" "http://127.0.0.1:5000/admin/"
)

echo.
echo =====================================================================
echo  [*] LIVE REQUEST STREAMS:
echo      1. Ngrok Console window: Shows all requests coming through Ngrok
echo      2. Ngrok Web Dashboard: http://127.0.0.1:4040
echo      3. Server Console window: Shows all local + Wi-Fi + remote requests
echo =====================================================================
echo.
echo Press any key to minimize this launcher (services keep running)...
pause >nul
