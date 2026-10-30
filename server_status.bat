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
    "$portListening = (Get-NetTCPConnection -LocalPort 5000 -State Listen -ErrorAction SilentlyContinue);" ^
    "if ($portListening) {" ^
    "    Write-Host '  [v] Port 5000 is LISTENING (PID: ' $portListening.OwningProcess ')' -ForegroundColor Green;" ^
    "    try {" ^
    "        $health = Invoke-RestMethod -Uri 'http://127.0.0.1:5000/api/health' -TimeoutSec 3;" ^
    "        Write-Host '  [v] Health Status: ' $health.status -ForegroundColor Green;" ^
    "        Write-Host '  [v] Active DB:     ' $health.database -ForegroundColor Green;" ^
    "    } catch {" ^
    "        Write-Host '  [!] Port open but health endpoint did not respond.' -ForegroundColor Yellow;" ^
    "    };" ^
    "} else {" ^
    "    Write-Host '  [X] Server is NOT RUNNING on port 5000.' -ForegroundColor Red;" ^
    "};" ^
    "Write-Host '';" ^
    "Write-Host \"Active Local Wi-Fi / LAN IP: $lanIp\" -ForegroundColor Cyan;" ^
    "Write-Host \"Web Storefront URL:          http://${lanIp}:5000\" -ForegroundColor White;" ^
    "Write-Host \"Admin Portal URL:            http://${lanIp}:5000/admin/\" -ForegroundColor White;" ^
    "Write-Host \"API Endpoint Base:           http://${lanIp}:5000/api\" -ForegroundColor White;" ^
    "Write-Host '=====================================================================' -ForegroundColor Gray;"

echo.
pause
