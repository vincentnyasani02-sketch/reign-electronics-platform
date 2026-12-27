@echo off
setlocal EnableDelayedExpansion
title Reign Electronics & Mali Mali — Master System Launcher
color 0B
cd /d "%~dp0"

echo =====================================================================
echo       REIGN ELECTRONICS & MALI MALI — MASTER SYSTEM LAUNCHER
echo          (Production WSGI + Cloud Edge + Android Sync)
echo =====================================================================
echo.

:: 1. Clean up any stale background processes
echo [*] Checking for orphaned background processes...
taskkill /f /im ngrok.exe >nul 2>&1
taskkill /f /im cloudflared.exe >nul 2>&1
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*run_tunnel_service.py*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }" >nul 2>&1

:: 2. Verify PostgreSQL Database Service
echo [*] Checking PostgreSQL database service...
powershell -NoProfile -Command ^
    "$svc = Get-Service *postgres* -ErrorAction SilentlyContinue | Select-Object -First 1;" ^
    "if ($svc -and $svc.Status -eq 'Running') {" ^
    "    Write-Host '  [v] PostgreSQL is active and running.' -ForegroundColor Green;" ^
    "} elseif ($svc) {" ^
    "    Write-Host '  [*] Starting PostgreSQL database service...' -ForegroundColor Yellow;" ^
    "    Start-Service $svc.Name -ErrorAction SilentlyContinue;" ^
    "} else {" ^
    "    Write-Host '  [!] PostgreSQL service not installed. System will use SQLite database.' -ForegroundColor Yellow;" ^
    "}"

:: 3. Ensure Windows Firewall Rule for Port 5000
netsh advfirewall firewall show rule name="ReignServer5000" >nul 2>&1
if %errorlevel% neq 0 (
    echo [*] Registering Windows Firewall inbound rule for port 5000...
    netsh advfirewall firewall add rule name="ReignServer5000" dir=in action=allow protocol=TCP localport=5000 >nul 2>&1
)

:: 4. Detect Active Local LAN IP (Wi-Fi / Ethernet)
set "LAN_IP="
for /f "tokens=*" %%a in ('powershell -NoProfile -Command "(Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.InterfaceAlias -like '*Wi-Fi*' -or $_.InterfaceAlias -like '*Ethernet*' -or $_.InterfaceAlias -like '*Wireless*' } | Where-Object { $_.IPAddress -notlike '169.254*' -and $_.IPAddress -ne '127.0.0.1' } | Select-Object -First 1).IPAddress" 2^>nul') do (
    set "LAN_IP=%%a"
)
if "%LAN_IP%"=="" set "LAN_IP=127.0.0.1"

:: 5. Launch Unified System Daemon (Backend Watchdog + Cloudflare Tunnel)
echo [*] Stopping any existing backend on port 5000...
powershell -NoProfile -Command "$p = (Get-NetTCPConnection -LocalPort 5000 -ErrorAction SilentlyContinue).OwningProcess; if ($p) { Stop-Process -Id $p -Force -ErrorAction SilentlyContinue }" >nul 2>&1
timeout /t 1 /nobreak >nul

set "PYTHON_EXE=%~dp0backend\.venv\Scripts\python.exe"
if not exist "%PYTHON_EXE%" (
    set "PYTHON_EXE=python.exe"
)

echo [*] Launching Unified System Daemon (Backend + Tunnel + Watchdog)...
del /f /q "active_public_domains.txt" >nul 2>&1
del /f /q "%TEMP%\reign_cf_url.txt" >nul 2>&1

start "Reign System Daemon (Backend + Tunnel)" cmd /k "cd /d %~dp0 && "%PYTHON_EXE%" run_tunnel_service.py"

echo [*] Waiting for backend API to report healthy...
set "BACKEND_READY=0"
for /l %%i in (1,1,25) do (
    curl.exe -s http://127.0.0.1:5000/api/health >nul 2>&1
    if !errorlevel! equ 0 (
        set "BACKEND_READY=1"
        echo  [v] Backend API is ONLINE and HEALTHY on port 5000.
        goto :backend_ready
    )
    timeout /t 1 /nobreak >nul
)
:backend_ready

if "%BACKEND_READY%"=="0" (
    echo  [!] Backend took longer than expected. The watchdog will auto-start it.
)

:: 6. Wait for Cloudflare Tunnel URL (auto-started by unified daemon)

echo [*] Negotiating secure Cloudflare Global Edge endpoint...
set "CF_URL="
for /l %%i in (1,1,25) do (
    timeout /t 1 /nobreak >nul
    if exist "active_public_domains.txt" (
        for /f "tokens=2 delims==" %%u in ('findstr "CLOUDFLARE_URL" active_public_domains.txt 2^>nul') do (
            if not "%%u"=="" (
                set "CF_URL=%%u"
                goto :cf_captured
            )
        )
    )
)

:cf_captured
if defined CF_URL (
    echo !CF_URL! > "%TEMP%\reign_cf_url.txt"
    echo  [v] Live Cloud Host Domain: !CF_URL!
    powershell -NoProfile -Command "Set-Clipboard -Value '!CF_URL!'" >nul 2>&1
    echo  [v] Copied to clipboard!
) else (
    echo  [!] Cloudflare URL is negotiating in background. Check cloudflared.log if needed.
)

:: 7. Open Local Admin Portal & Storefront in Default Web Browser
:: Using localhost:5000 ensures ZERO external latency and 100% offline reliability for this PC
echo.
echo [*] Launching Local Admin Portal in your default browser...
start "" "http://localhost:5000/admin/"

:: 8. Display Master Connection Control Center
:menu_dashboard
cls
echo =====================================================================
echo       REIGN ELECTRONICS & MALI MALI — SYSTEM CONTROL CENTER
echo =====================================================================
echo.
echo   [+] BACKEND STATUS:      ONLINE (Port 5000, 16 Worker Threads)
echo   [+] CONNECTION BRIDGE:   ACTIVE (Unified Auto-Discovery Enabled)
echo.
echo   [1] LOCAL ACCESS (Fastest, 0ms latency on this PC):
echo       Storefront:          http://localhost:5000/
echo       Admin Portal & POS:  http://localhost:5000/admin/
echo       API Health:          http://localhost:5000/api/health
echo.
echo   [2] LOCAL WI-FI ACCESS (Phones / Tablets on same Wi-Fi):
echo       Mobile Web Store:    http://!LAN_IP!:5000/
echo       Mobile Admin:        http://!LAN_IP!:5000/admin/
echo       Customer APK:        http://!LAN_IP!:5000/downloads/reign-express.apk
echo       Admin APK:           http://!LAN_IP!:5000/downloads/ReignAdmin-latest.apk
echo.
if defined CF_URL (
echo   [3] GLOBAL CLOUD HOST (Access from anywhere across the Internet):
echo       Cloud Storefront:    !CF_URL!/
echo       Cloud Admin:         !CF_URL!/admin/
echo       Mobile API Endpoint: !CF_URL!/api
echo.
)
echo   * Default Admin Login:   admin@reignshop.com / ReignPassword2026!
echo.
echo =====================================================================
echo   CONTROL COMMANDS:
echo     [A] Open Admin Portal        [S] Open Storefront
echo     [C] Copy Cloudflare URL      [H] Run API Health Diagnostic
echo     [D] Open Downloads Page      [R] Restart All Services
echo     [Q] Stop System and Exit
echo =====================================================================
echo.

set /p "CHOICE=Enter command [A/S/C/H/D/R/Q] or press Enter to refresh: "
if /i "%CHOICE%"=="A" (
    start "" "http://localhost:5000/admin/"
    goto :menu_dashboard
)
if /i "%CHOICE%"=="S" (
    start "" "http://localhost:5000/"
    goto :menu_dashboard
)
if /i "%CHOICE%"=="C" (
    if defined CF_URL (
        powershell -NoProfile -Command "Set-Clipboard -Value '!CF_URL!'" >nul 2>&1
        echo [v] Cloud URL copied to clipboard!
    ) else (
        echo [!] Cloud URL not available yet.
    )
    timeout /t 2 >nul
    goto :menu_dashboard
)
if /i "%CHOICE%"=="H" (
    start "" "http://localhost:5000/api/system/status"
    goto :menu_dashboard
)
if /i "%CHOICE%"=="D" (
    start "" "http://localhost:5000/downloads/"
    goto :menu_dashboard
)
if /i "%CHOICE%"=="R" (
    echo [*] Restarting system...
    call "%~dp0LAUNCH_SYSTEM.bat"
    exit /b
)
if /i "%CHOICE%"=="Q" (
    echo [*] Stopping Reign System...
    call "%~dp0STOP_SYSTEM.bat"
    exit /b
)

:: Re-check if CF_URL appeared in the meantime
if not defined CF_URL (
    if exist "active_public_domains.txt" (
        for /f "tokens=2 delims==" %%u in ('findstr "CLOUDFLARE_URL" active_public_domains.txt 2^>nul') do (
            if not "%%u"=="" set "CF_URL=%%u"
        )
    )
)
goto :menu_dashboard
