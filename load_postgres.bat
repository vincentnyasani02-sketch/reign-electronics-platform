@echo off
cd /d "%~dp0\backend"
call load_postgres.bat %1
