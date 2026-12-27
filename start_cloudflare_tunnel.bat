@echo off
setlocal EnableDelayedExpansion
title Reign Cloudflare Tunnel — Public Internet Gateway
color 0B

echo.
echo  =========================================================================
echo    REIGN ELECTRONICS ^& MALI MALI — CLOUDFLARE GLOBAL EDGE TUNNEL
echo    Enterprise-Grade Public Internet Access (No Port Forwarding Needed)
echo  =========================================================================
echo.

cd /d "%~dp0"

REM ── Check if cloudflared is installed ─────────────────────────────────────
set CF_EXE=C:\Program Files (x86)\cloudflared\cloudflared.exe
if not exist "%CF_EXE%" (
    echo  [ERROR] Cloudflared not found at: %CF_EXE%
    echo.
    echo  To install cloudflared:
    echo  1. Download from: https://github.com/cloudflare/cloudflared/releases
    echo  2. Install to: C:\Program Files (x86)\cloudflared\
    echo  3. Re-run this script.
    echo.
    pause
    exit /b 1
)

REM ── Check if backend is running ───────────────────────────────────────────
curl -s -o nul -w "%%{http_code}" http://127.0.0.1:5000/api/health > "%TEMP%\reign_cf_health.txt" 2>nul
set /p HC=<"%TEMP%\reign_cf_health.txt"
if not "%HC%"=="200" (
    echo  [WARNING] Backend server is not running!
    echo  Start DEPLOY_PRODUCTION.bat first, then re-run this tunnel script.
    echo.
    set /p LAUNCH="  Launch DEPLOY_PRODUCTION.bat now? (Y/N): "
    if /i "!LAUNCH!"=="Y" (
        start "" "%~dp0DEPLOY_PRODUCTION.bat"
        timeout /t 8 /nobreak >nul
    )
)

echo  [OK] Connecting to Cloudflare Anycast Edge Network...
echo  [OK] Your public HTTPS URL will appear below in ~5 seconds:
echo.
echo  ─────────────────────────────────────────────────────────────────────────
echo  Look for the line starting with: https://
echo  Copy that URL and share it with your customers / configure M-PESA below.
echo  ─────────────────────────────────────────────────────────────────────────
echo.

REM ── Start tunnel and capture output to a temp log ─────────────────────────
set LOG="%TEMP%\cloudflare_tunnel_output.log"
del /f /q %LOG% >nul 2>&1
start "" /B "%CF_EXE%" tunnel --protocol http2 --url http://127.0.0.1:5000 --logfile %LOG% --loglevel info

REM ── Wait for URL to appear in output ──────────────────────────────────────
echo  [WAIT] Negotiating edge connection...
for /l %%i in (1,1,15) do (
    timeout /t 1 /nobreak >nul
    for /f "tokens=*" %%m in ('powershell -NoProfile -Command "(Select-String -Path '%TEMP%\cloudflare_tunnel_output.log' -Pattern 'https://[a-zA-Z0-9-]+\.trycloudflare\.com' -ErrorAction SilentlyContinue | Select-Object -First 1).Matches[0].Value" 2^>nul') do (
        if not "%%m"=="" set "CF_URL=%%m"
    )
    if defined CF_URL goto :url_found
)

:url_found
if defined CF_URL (
    echo !CF_URL! > "%TEMP%\reign_cf_url.txt"
    echo  =========================================================================
    echo.
    echo    Your Public HTTPS URL: !CF_URL!
    echo.
    echo    Web Storefront:  !CF_URL!/
    echo    Admin Portal:    !CF_URL!/admin/
    echo    API Health:      !CF_URL!/api/health
    echo    M-PESA Callback: !CF_URL!/api/payments/callback
    echo.
    echo  =========================================================================
    echo.

    REM Update MPESA callback in .env
    set "CALLBACK=!CF_URL!/api/payments/callback"
    powershell -NoProfile -Command "$f='backend\.env'; if (Test-Path $f) { (Get-Content $f) -replace 'MPESA_CALLBACK_URL=.*', 'MPESA_CALLBACK_URL=!CALLBACK!' -replace 'PUBLIC_URL=.*', 'PUBLIC_URL=!CF_URL!' | Set-Content $f }" >nul 2>&1

    echo  [OK] M-PESA Callback URL auto-configured: !CALLBACK!
    echo  [OK] PUBLIC_URL updated in backend/.env
    echo  [OK] Tunnel endpoint saved to %TEMP%\reign_cf_url.txt
    echo.
    echo  Press any key to open your live store in the browser...
    pause >nul
    start !CF_URL!
) else (
    echo  [INFO] Cloudflare tunnel is running.
    echo  Inspect the log at: %LOG%
    echo.
)

echo.
echo  The tunnel is running in the background. Do NOT close this window.
echo  Press Ctrl+C to stop the tunnel when done.
echo.
pause
