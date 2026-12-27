@echo off
title Reign Electronics — Server Health Status
color 0E
cd /d "%~dp0"

echo =====================================================================
echo           REIGN ELECTRONICS — HOST SERVER STATUS CHECK
echo =====================================================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$lanIp = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.InterfaceAlias -like '*Wi-Fi*' -or $_.InterfaceAlias -like '*Ethernet*' } | Where-Object { $_.IPAddress -notlike '169.254*' -and $_.IPAddress -ne '127.0.0.1' } | Select-Object -First 1).IPAddress;" ^
    "if (-not $lanIp) { $lanIp = '127.0.0.1' };" ^
    "$portListening = (Get-NetTCPConnection -LocalPort 5000 -State Listen -ErrorAction SilentlyContinue);" ^
    "if ($portListening) {" ^
    "    Write-Host '  [v] Port 5000 is LISTENING (PID: ' $portListening.OwningProcess ')' -ForegroundColor Green;" ^
    "    try {" ^
    "        $health = Invoke-RestMethod -Uri 'http://127.0.0.1:5000/api/health' -TimeoutSec 3;" ^
    "        Write-Host '  [v] Local Health Status: ' $health.status -ForegroundColor Green;" ^
    "        Write-Host '  [v] Active Database:     ' $health.database -ForegroundColor Green;" ^
    "    } catch {" ^
    "        Write-Host '  [!] Port open but health endpoint did not respond.' -ForegroundColor Yellow;" ^
    "    };" ^
    "} else {" ^
    "    Write-Host '  [X] Server is NOT RUNNING on port 5000.' -ForegroundColor Red;" ^
    "};" ^
    "$cfProc = Get-Process -Name 'cloudflared' -ErrorAction SilentlyContinue;" ^
    "if ($cfProc) {" ^
    "    Write-Host '  [v] Cloudflared process is RUNNING (PID: ' $cfProc.Id ')' -ForegroundColor Green;" ^
    "} else {" ^
    "    Write-Host '  [X] Cloudflare Tunnel daemon is NOT RUNNING.' -ForegroundColor Red;" ^
    "};" ^
    "$cfUrl = $null;" ^
    "if (Test-Path 'active_public_domains.txt') {" ^
    "    $line = Get-Content 'active_public_domains.txt' | Where-Object { $_ -match '^CLOUDFLARE_URL=' } | Select-Object -First 1;" ^
    "    if ($line) { $cfUrl = $line.Split('=', 2)[1].Trim() };" ^
    "};" ^
    "Write-Host '';" ^
    "Write-Host \"Local LAN IP (Wi-Fi):        $lanIp\" -ForegroundColor Cyan;" ^
    "Write-Host \"Local Storefront URL:        http://${lanIp}:5000/\" -ForegroundColor White;" ^
    "Write-Host \"Local Admin Portal URL:      http://${lanIp}:5000/admin/\" -ForegroundColor White;" ^
    "Write-Host \"Local API Endpoint Base:     http://${lanIp}:5000/api\" -ForegroundColor White;" ^
    "if ($cfUrl) {" ^
    "    Write-Host '';" ^
    "    Write-Host \"Cloud Host Public URL:       $cfUrl\" -ForegroundColor Cyan;" ^
    "    Write-Host \"Public Admin Portal:         $cfUrl/admin/\" -ForegroundColor Cyan;" ^
    "    try {" ^
    "        $resp = Invoke-WebRequest -Uri \"$cfUrl/api/health\" -UseBasicParsing -TimeoutSec 5;" ^
    "        if ($resp.StatusCode -eq 200) {" ^
    "            Write-Host '  [v] Public Cloud Host endpoint is REACHABLE and HEALTHY!' -ForegroundColor Green;" ^
    "        } else {" ^
    "            Write-Host ('  [!] Cloud Host returned HTTP status: ' + $resp.StatusCode) -ForegroundColor Yellow;" ^
    "        };" ^
    "    } catch {" ^
    "        Write-Host '  [!] Cloud Host is not reachable (DNS or edge offline).' -ForegroundColor Yellow;" ^
    "    };" ^
    "} else {" ^
    "    Write-Host '';" ^
    "    Write-Host '  [!] No active Cloudflare URL recorded. Start start_host_server.bat to activate.' -ForegroundColor Yellow;" ^
    "};" ^
    "Write-Host '=====================================================================' -ForegroundColor Gray;"

echo.
pause
