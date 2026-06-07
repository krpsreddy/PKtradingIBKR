# Start production Angular static server on port 4300 only (backend must already run on 8180).
$ErrorActionPreference = "Stop"
$Root = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($Root)) {
    $Root = Split-Path -Parent $MyInvocation.MyCommand.Path
}
Set-Location $Root

$LogDir = Join-Path $Root "logs"
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
$FrontLog = Join-Path $LogDir "frontend-prod.log"

$Dist = Join-Path $Root "frontend\dist\trading-dashboard\browser"
if (-not (Test-Path (Join-Path $Dist "index.html"))) {
    $Dist = Join-Path $Root "frontend\dist\trading-dashboard"
}
if (-not (Test-Path (Join-Path $Dist "index.html"))) {
    throw "Frontend not built. Copy frontend\dist\trading-dashboard\browser from Mac or run .\build-production.ps1"
}

Get-NetTCPConnection -LocalPort 4300 -ErrorAction SilentlyContinue |
    ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 1

Write-Host ""
Write-Host "=== PK Trading - Frontend only ==="
Write-Host "Folder:   $Dist"
Write-Host "URL:      http://localhost:4300/replay-lab"
Write-Host "LAN:      http://<this-pc-ip>:4300/replay-lab"
Write-Host "API:      http://localhost:8180 (must already be running)"
Write-Host "Log:      logs\frontend-prod.log"
Write-Host "Stop:     Stop-PK-Frontend.bat"
Write-Host ""

$serveCmd = "npx --yes serve -s `"$Dist`" -l 4300 >> `"$FrontLog`" 2>&1"
Start-Process -FilePath "cmd.exe" -ArgumentList "/c", $serveCmd `
    -WorkingDirectory $Root `
    -WindowStyle Hidden

Write-Host "Frontend starting on :4300"
Start-Sleep -Seconds 2
try {
    Invoke-WebRequest -Uri "http://localhost:4300/" -UseBasicParsing -TimeoutSec 5 | Out-Null
    Write-Host "Frontend OK."
} catch {
    Write-Host "WARN: Frontend slow to start - check logs\frontend-prod.log"
}
