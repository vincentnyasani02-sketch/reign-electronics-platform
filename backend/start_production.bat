@echo off
title Reign Electronics & Mali Mali - Production Server
cd /d "%~dp0"

echo ========================================================
echo  REIGN ELECTRONICS & MALI MALI - PRODUCTION SERVER
echo  Starting Waitress Enterprise WSGI & PostgreSQL backend...
echo ========================================================

.\.venv\Scripts\python.exe wsgi.py
pause
