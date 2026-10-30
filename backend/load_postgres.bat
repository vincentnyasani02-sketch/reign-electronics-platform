@echo off
REM ========================================================
REM Reign Electronics - PostgreSQL Loader Script
REM Usage: load_postgres.bat [POSTGRES_PASSWORD]
REM ========================================================

cd /d "%~dp0"

set PGPASS=%1
if "%PGPASS%"=="" (
    echo.
    echo ========================================================
    echo  REIGN ELECTRONICS - POSTGRESQL DATABASE LOADER
    echo ========================================================
    echo.
    echo Please enter your PostgreSQL 'postgres' user password:
    set /p PGPASS="Password: "
)

.\.venv\Scripts\python.exe load_postgres.py --password "%PGPASS%" --dbname shopdb
echo.
pause
