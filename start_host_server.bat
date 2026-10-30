@echo off
title Reign Electronics & Mali Mali — Host Server Controller
color 0B
cd /d "%~dp0"

echo =====================================================================
echo      REIGN ELECTRONICS ^& MALI MALI — HOST SERVER CONTROLLER
echo =====================================================================
echo.

:: 1. Verify PostgreSQL Database Service
echo [*] Checking PostgreSQL service...
powershell -NoProfile -Command ^
    "$svc = Get-Service *postgres* -ErrorAction SilentlyContinue | Select-Object -First 1;" ^
    "if ($svc -and $svc.Status -eq 'Running') {" ^
    "    Write-Host '  [v] PostgreSQL is active and running.' -ForegroundColor Green;" ^
    "} elseif ($svc) {" ^
    "    Write-Host '  [*] Starting PostgreSQL service...' -ForegroundColor Yellow;" ^
    "    Start-Service $svc.Name;" ^
    "} else {" ^
    "    Write-Host '  [!] PostgreSQL service not found. System will fallback to SQLite.' -ForegroundColor Yellow;" ^
    "}"

:: 2. Ensure Windows Firewall Rule for Port 5000
netsh advfirewall firewall show rule name="ReignServer5000" >nul 2>&1
if %errorlevel% neq 0 (
    echo [*] Registering Windows Firewall inbound rule for port 5000...
    netsh advfirewall firewall add rule name="ReignServer5000" dir=in action=allow protocol=TCP localport=5000 >nul 2>&1
)

:: 3. Detect Active Local LAN IP (Wi-Fi / Ethernet)
set "LAN_IP=127.0.0.1"
for /f "tokens=2 delims=:" %%A in ('ipconfig ^| findstr /c:"IPv4 Address" ^| findstr /v "127.0.0.1"') do (
    for /f "tokens=1" %%B in ("%%A") do set "LAN_IP=%%B"
)

:: 4. Check & Start Waitress Production Backend on Port 5000
netstat -ano | findstr :5000 | findstr LISTENING >nul 2>&1
if %errorlevel% neq 0 (
    echo [*] Starting Reign Waitress Production Server on port 5000...
    start "Reign Enterprise Server (Port 5000)" cmd /k "cd /d %~dp0 && .\backend\.venv\Scripts\python.exe .\backend\wsgi.py"
    timeout /t 3 /nobreak >nul
) else (
    echo [v] Reign backend server is already active on port 5000.
)

:: 5. Check & Start Ngrok Tunnel (for remote access outside Wi-Fi)
set "NGROK_EXE=C:\Users\HP\AppData\Local\Programs\Python\Python313\Scripts\ngrok.exe"
if exist "%NGROK_EXE%" (
    tasklist /fi "imagename eq ngrok.exe" | findstr /i "ngrok.exe" >nul 2>&1
    if %errorlevel% neq 0 (
        echo [*] Starting ngrok public tunnel...
        start "Reign Ngrok Tunnel" /min "%NGROK_EXE%" http 5000
        timeout /t 3 /nobreak >nul
    ) else (
        echo [v] Ngrok tunnel is already running.
    )
)

:: 6. Display Host Server Control Dashboard
echo.
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$lanIp = '%LAN_IP%';" ^
    "$ngrokUrl = $null;" ^
    "try {" ^
    "    $res = Invoke-RestMethod -Uri 'http://127.0.0.1:4040/api/tunnels' -TimeoutSec 2 -ErrorAction SilentlyContinue;" ^
    "    if ($res.tunnels) { $ngrokUrl = $res.tunnels[0].public_url; }" ^
    "} catch {};" ^
    "Write-Host '=====================================================================' -ForegroundColor Cyan;" ^
    "Write-Host '       THIS PC IS NOW HOSTING THE REIGN SYSTEM AS THE SERVER         ' -ForegroundColor Green;" ^
    "Write-Host '=====================================================================' -ForegroundColor Cyan;" ^
    "Write-Host '';" ^
    "Write-Host '  1. LOCAL ACCESS (On this PC):' -ForegroundColor Yellow;" ^
    "Write-Host '     Storefront:    http://localhost:5000' -ForegroundColor White;" ^
    "Write-Host '     Admin Portal:  http://localhost:5000/admin/' -ForegroundColor White;" ^
    "Write-Host '     API Endpoint:  http://localhost:5000/api' -ForegroundColor White;" ^
    "Write-Host '';" ^
    "Write-Host '  2. WI-FI / LAN ACCESS (Phones, Tablets & PCs on same Wi-Fi):' -ForegroundColor Yellow;" ^
    "Write-Host \"     Storefront:    http://${lanIp}:5000\" -ForegroundColor White;" ^
    "Write-Host \"     Admin Portal:  http://${lanIp}:5000/admin/\" -ForegroundColor White;" ^
    "Write-Host \"     Android API:   http://${lanIp}:5000/api\" -ForegroundColor White;" ^
    "Write-Host '';" ^
    "if ($ngrokUrl) {" ^
    "    Write-Host '  3. REMOTE INTERNET ACCESS (Anywhere on 4G/Mobile Data):' -ForegroundColor Yellow;" ^
    "    Write-Host \"     Public Online: $ngrokUrl\" -ForegroundColor Green;" ^
    "    Write-Host \"     Admin Online:  $ngrokUrl/admin/\" -ForegroundColor Green;" ^
    "    Write-Host \"     API Online:    $ngrokUrl/api\" -ForegroundColor Green;" ^
    "    Write-Host '';" ^
    "};" ^
    "Write-Host '  * Admin Login:     admin@reignshop.com' -ForegroundColor Gray;" ^
    "Write-Host '=====================================================================' -ForegroundColor Cyan;"

echo.
echo Server is running. You can keep this window open or minimize it.
echo To stop the server at any time, run: stop_host_server.bat
echo.
pause
