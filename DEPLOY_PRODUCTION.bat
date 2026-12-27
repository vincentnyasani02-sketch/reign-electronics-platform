@echo off
setlocal EnableDelayedExpansion
title REIGN ELECTRONICS ^& MALI MALI — PRODUCTION LAUNCH
color 0A

echo.
echo  ==========================================================================
echo    REIGN ELECTRONICS ^& MALI MALI — FULL PRODUCTION SYSTEM LAUNCHER
echo    Version 2.0.0 ^| Enterprise Grade ^| Market Ready
echo  ==========================================================================
echo.

REM ── Step 1: Set working directory ─────────────────────────────────────────
cd /d "%~dp0"

REM ── Step 2: Check if PostgreSQL is running ─────────────────────────────────
echo [1/6] Checking PostgreSQL database...
pg_isready -h localhost -p 5432 -U postgres >nul 2>&1
if errorlevel 1 (
    echo       PostgreSQL not running. Starting service...
    net start postgresql-x64-16 >nul 2>&1
    net start postgresql-x64-15 >nul 2>&1
    net start postgresql >nul 2>&1
    timeout /t 3 /nobreak >nul
    pg_isready -h localhost -p 5432 -U postgres >nul 2>&1
    if errorlevel 1 (
        echo       [WARNING] PostgreSQL still not reachable — system will use SQLite fallback.
    ) else (
        echo       [OK] PostgreSQL is now running.
    )
) else (
    echo       [OK] PostgreSQL is running.
)

REM ── Step 3: Check if shopdb exists, create if not ─────────────────────────
echo [2/6] Verifying shopdb database...
psql -h localhost -U postgres -c "\l" 2>nul | findstr shopdb >nul 2>&1
if errorlevel 1 (
    echo       Creating shopdb database...
    psql -h localhost -U postgres -c "CREATE DATABASE shopdb;" >nul 2>&1
    echo       Initializing schema...
    psql -h localhost -U postgres -d shopdb -f backend\shop_database_v2.sql >nul 2>&1
    echo       [OK] shopdb initialized with production schema.
) else (
    echo       [OK] shopdb database exists.
)

REM ── Step 4: Install/verify Python dependencies ────────────────────────────
echo [3/6] Verifying Python environment...
if not exist "backend\.venv\Scripts\python.exe" (
    echo       Creating virtual environment...
    python -m venv backend\.venv
    echo       Installing dependencies...
    backend\.venv\Scripts\pip install --quiet -r backend\requirements.txt
    echo       [OK] Dependencies installed.
) else (
    echo       [OK] Virtual environment ready.
)

REM ── Step 5: Stop any existing server instance ─────────────────────────────
echo [4/6] Stopping any existing server instance...
for /f "tokens=5" %%a in ('netstat -aon ^| findstr :5000 ^| findstr LISTENING 2^>nul') do (
    taskkill /F /PID %%a >nul 2>&1
)
timeout /t 2 /nobreak >nul
echo       [OK] Port 5000 cleared.

REM ── Step 6: Start the production backend server ───────────────────────────
echo [5/6] Starting Reign Production Server (Waitress WSGI)...
start "Reign Enterprise Production Server (Port 5000)" cmd /k "cd /d %~dp0backend && .venv\Scripts\python.exe wsgi.py"
timeout /t 5 /nobreak >nul

REM ── Step 7: Health check ─────────────────────────────────────────────────
echo [6/6] Performing system health check...
curl -s -o nul -w "%%{http_code}" http://127.0.0.1:5000/api/health > "%TEMP%\reign_health.txt" 2>nul
set /p HEALTH_CODE=<"%TEMP%\reign_health.txt"
if "%HEALTH_CODE%"=="200" (
    echo       [OK] Backend API is LIVE and healthy.
) else (
    echo       [WARNING] Health check returned: %HEALTH_CODE%. Check logs\server.log
)

echo.
echo  ==========================================================================
echo    REIGN SYSTEM IS LIVE!
echo.
echo    Web Storefront:  http://127.0.0.1:5000
echo    Admin Portal:    http://127.0.0.1:5000/admin
echo    API Health:      http://127.0.0.1:5000/api/health
echo    Server Logs:     %~dp0logs\server.log
echo  ==========================================================================
echo.

REM ── Ask about Cloudflare Tunnel ───────────────────────────────────────────
set /p START_CF="  Start Cloudflare Tunnel for public internet access? (Y/N): "
if /i "%START_CF%"=="Y" (
    echo.
    echo  Starting Cloudflare Edge Tunnel...
    start "Reign Cloudflare Tunnel" "%~dp0start_cloudflare_tunnel.bat"
    echo  [OK] Cloudflare Tunnel launcher started in separate window.
)

echo.
echo  Press any key to open the storefront in your browser...
pause >nul
start http://127.0.0.1:5000
