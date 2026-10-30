@echo off
title Reign Electronics — Remove Auto-Start
color 0E
cd /d "%~dp0"

echo =====================================================================
echo    REIGN ELECTRONICS — REMOVE AUTO-START FROM WINDOWS BOOT
echo =====================================================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$startupPath = [System.Environment]::GetFolderPath('Startup');" ^
    "$shortcutPath = Join-Path $startupPath 'ReignHostServer.lnk';" ^
    "if (Test-Path $shortcutPath) {" ^
    "    Remove-Item $shortcutPath -Force;" ^
    "    Write-Host '[v] Auto-start shortcut removed successfully.' -ForegroundColor Green;" ^
    "} else {" ^
    "    Write-Host '[i] Auto-start shortcut was not found.' -ForegroundColor Yellow;" ^
    "}"

echo.
timeout /t 3
