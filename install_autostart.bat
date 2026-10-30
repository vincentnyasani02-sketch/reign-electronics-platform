@echo off
title Reign Electronics — Install Auto-Start on Windows Boot
color 0A
cd /d "%~dp0"

echo =====================================================================
echo    REIGN ELECTRONICS — CONFIGURE AUTO-START ON WINDOWS BOOT
echo =====================================================================
echo.
echo This will configure your PC so the Reign Server starts automatically
echo in the background whenever you log into Windows.
echo.

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ws = New-Object -ComObject WScript.Shell;" ^
    "$startupPath = [System.Environment]::GetFolderPath('Startup');" ^
    "$shortcutPath = Join-Path $startupPath 'ReignHostServer.lnk';" ^
    "$targetScript = Join-Path (Get-Location).Path 'start_server_background.vbs';" ^
    "$shortcut = $ws.CreateShortcut($shortcutPath);" ^
    "$shortcut.TargetPath = 'wscript.exe';" ^
    "$shortcut.Arguments = '\"' + $targetScript + '\"';" ^
    "$shortcut.WorkingDirectory = (Get-Location).Path;" ^
    "$shortcut.Description = 'Reign Electronics Unified Host Server';" ^
    "$shortcut.Save();" ^
    "Write-Host '[v] Auto-start configured successfully!' -ForegroundColor Green;" ^
    "Write-Host '    Shortcut created at:' $shortcutPath -ForegroundColor Cyan;"

echo.
echo Your PC will now automatically host the server on every system start!
echo.
pause
