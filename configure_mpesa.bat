@echo off
title Reign Electronics — M-Pesa STK Push Setup & Diagnostics
color 0A
cd /d "%~dp0"

echo =====================================================================
echo       REIGN ELECTRONICS — SAFARICOM M-PESA STK PUSH SETUP
echo =====================================================================
echo.

.\backend\.venv\Scripts\python.exe backend\configure_mpesa.py
echo.
echo Options:
echo   1. Send a Test STK Push prompt to a phone number
echo   2. Update M-Pesa Daraja Credentials in .env
echo   3. Exit
echo.

set /p OPT="Select an option (1-3): "

if "%OPT%"=="1" (
    echo.
    set /p PHONE="Enter Kenyan phone number (e.g. 0712345678 or 254712345678): "
    set /p AMT="Enter amount in KSh (default 1): "
    if "%AMT%"=="" set AMT=1
    .\backend\.venv\Scripts\python.exe backend\configure_mpesa.py --test "%PHONE%" --amount %AMT%
    echo.
    pause
    exit /b
)

if "%OPT%"=="2" (
    echo.
    echo -----------------------------------------------------------------
    echo Enter your Safaricom Daraja Developer credentials below:
    echo (Leave blank to keep existing default)
    echo -----------------------------------------------------------------
    set /p M_ENV="Environment (sandbox or production) [default: sandbox]: "
    if "%M_ENV%"=="" set M_ENV=sandbox
    set /p M_KEY="Consumer Key: "
    set /p M_SEC="Consumer Secret: "
    set /p M_CODE="Business Shortcode / Paybill / Till [default: 174379]: "
    if "%M_CODE%"=="" set M_CODE=174379
    set /p M_PASS="Passkey [default: sandbox passkey]: "
    if "%M_PASS%"=="" set M_PASS=bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919
    set /p M_TYPE="Transaction Type (1=Paybill / 2=Buy Goods Till) [default: 1]: "
    if "%M_TYPE%"=="2" (set M_TYPE=CustomerBuyGoodsOnline) else (set M_TYPE=CustomerPayBillOnline)

    .\backend\.venv\Scripts\python.exe backend\configure_mpesa.py --set --env "%M_ENV%" --key "%M_KEY%" --secret "%M_SEC%" --shortcode "%M_CODE%" --passkey "%M_PASS%" --type "%M_TYPE%"
    echo.
    pause
    exit /b
)

pause
