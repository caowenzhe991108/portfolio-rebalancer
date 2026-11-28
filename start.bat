@echo off
setlocal EnableExtensions
cd /d "%~dp0"

set "APP_PORT=8080"
for /f "usebackq tokens=1,* delims==" %%A in (".env") do (
    if /i "%%A"=="APP_PORT" set "APP_PORT=%%B"
)

echo ============================================================
echo  Portfolio Rebalancer - one click start
echo ============================================================
echo.

where docker >nul 2>&1
if errorlevel 1 (
    echo [ERROR] docker command not found.
    echo         Install Docker Desktop first: https://www.docker.com/products/docker-desktop/
    echo.
    pause
    exit /b 1
)

docker info >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Docker engine is not running.
    echo         Start Docker Desktop, wait until it says "Engine running", then retry.
    echo.
    pause
    exit /b 1
)

docker compose version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Docker Compose v2 is required. Update Docker Desktop to a recent version.
    echo.
    pause
    exit /b 1
)

echo [1/3] Building images and starting containers (first run may take a few minutes) ...
docker compose up -d --build
if errorlevel 1 (
    echo.
    echo [ERROR] docker compose failed. Check the output above, or run: docker compose logs
    echo.
    pause
    exit /b 1
)

echo.
echo [2/3] Waiting for http://localhost:%APP_PORT%/api/health ...
set "READY="
for /l %%i in (1,1,90) do (
    if not defined READY (
        curl -s -o NUL -f "http://localhost:%APP_PORT%/api/health" >nul 2>&1
        if not errorlevel 1 set "READY=1"
    )
    if not defined READY timeout /t 2 /nobreak >nul
)

if defined READY (
    echo [OK] Backend and database are healthy.
) else (
    echo [WARN] Health check not passed within 180s, opening the page anyway.
    echo        Run: docker compose logs -f backend
)

echo.
echo [3/3] Opening http://localhost:%APP_PORT% ...
start "" "http://localhost:%APP_PORT%"
echo.
docker compose ps
echo.
echo Done. Run stop.bat to stop, or: docker compose logs -f
echo.
pause
exit /b 0
