@echo off
setlocal
cd /d "%~dp0"

echo Stopping containers ...
docker compose down
if errorlevel 1 (
    echo [ERROR] docker compose down failed.
    pause
    exit /b 1
)

echo.
echo Stopped. MySQL data is kept in volume "portfolio-mysql-data".
echo To remove the data as well: docker compose down -v
echo.
pause
