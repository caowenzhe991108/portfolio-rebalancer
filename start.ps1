#Requires -Version 5.1
<#
    Portfolio Rebalancer - one click start (PowerShell version of start.bat)
    Usage: right click -> Run with PowerShell, or: powershell -ExecutionPolicy Bypass -File .\start.ps1
#>

$ErrorActionPreference = 'Stop'
Set-Location -Path $PSScriptRoot

$appPort = '8080'
if (Test-Path (Join-Path $PSScriptRoot '.env')) {
    foreach ($line in Get-Content (Join-Path $PSScriptRoot '.env')) {
        if ($line -match '^\s*APP_PORT\s*=\s*(\d+)') { $appPort = $Matches[1] }
    }
}

function Stop-WithMessage([string]$Message) {
    Write-Host "[ERROR] $Message" -ForegroundColor Red
    Read-Host 'Press Enter to exit'
    exit 1
}

Write-Host '============================================================' -ForegroundColor DarkGray
Write-Host ' Portfolio Rebalancer - one click start' -ForegroundColor Cyan
Write-Host '============================================================' -ForegroundColor DarkGray

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Stop-WithMessage 'docker command not found. Install Docker Desktop first: https://www.docker.com/products/docker-desktop/'
}

docker info > $null 2>&1
if ($LASTEXITCODE -ne 0) {
    Stop-WithMessage 'Docker engine is not running. Start Docker Desktop, wait for "Engine running", then retry.'
}

Write-Host '[1/3] Building images and starting containers (first run may take a few minutes) ...' -ForegroundColor Cyan
docker compose up -d --build
if ($LASTEXITCODE -ne 0) {
    Stop-WithMessage 'docker compose failed. Check the output above, or run: docker compose logs'
}

$healthUrl = "http://localhost:$appPort/api/health"
Write-Host "[2/3] Waiting for $healthUrl ..." -ForegroundColor Cyan

$ready = $false
for ($i = 0; $i -lt 90; $i++) {
    try {
        $response = Invoke-WebRequest -Uri $healthUrl -UseBasicParsing -TimeoutSec 3
        if ($response.StatusCode -eq 200) { $ready = $true; break }
    }
    catch {
        Start-Sleep -Seconds 2
    }
}

if ($ready) {
    Write-Host '[OK] Backend and database are healthy.' -ForegroundColor Green
}
else {
    Write-Host '[WARN] Health check not passed within 180s, opening the page anyway.' -ForegroundColor Yellow
    Write-Host '       Run: docker compose logs -f backend' -ForegroundColor Yellow
}

$url = "http://localhost:$appPort"
Write-Host "[3/3] Opening $url ..." -ForegroundColor Cyan
Start-Process $url
docker compose ps

Write-Host ''
Write-Host 'Done. Run stop.bat (or: docker compose down) to stop.' -ForegroundColor Green
