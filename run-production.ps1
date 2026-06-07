# One-click: JAR backend (8180) + static frontend (4300). Builds if artifacts missing.
param(
    [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$Root = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($Root)) {
    $Root = Split-Path -Parent $MyInvocation.MyCommand.Path
}
Set-Location $Root

$LogDir = Join-Path $Root "logs"
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
$LogFile = Join-Path $LogDir "evolution-runtime.log"
$FrontLog = Join-Path $LogDir "frontend-prod.log"

$Jar = Get-ChildItem -Path (Join-Path $Root "target\pktradingIBKR-*.jar") -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '\.original$' } |
    Select-Object -First 1
$Dist = Join-Path $Root "frontend\dist\trading-dashboard\browser"
if (-not (Test-Path (Join-Path $Dist "index.html"))) {
    $Dist = Join-Path $Root "frontend\dist\trading-dashboard"
}

$NeedBuild = (-not $Jar) -or (-not (Test-Path (Join-Path $Dist "index.html")))
if ($NeedBuild -and -not $SkipBuild) {
    Write-Host "Artifacts missing - running build-production.ps1 ..."
    & (Join-Path $Root "build-production.ps1")
    $Jar = Get-ChildItem -Path (Join-Path $Root "target\pktradingIBKR-*.jar") |
        Where-Object { $_.Name -notmatch '\.original$' } | Select-Object -First 1
}

if (-not $Jar -or -not (Test-Path (Join-Path $Dist "index.html"))) {
    throw "Build failed or artifacts missing. Run .\build-production.ps1 or copy dist\pk-windows-production.zip from Mac."
}

foreach ($port in 8180, 4300) {
    Get-NetTCPConnection -LocalPort $port -ErrorAction SilentlyContinue |
        ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
}
Start-Sleep -Seconds 1

$env:SPRING_PROFILES_ACTIVE = "evolution"
$env:PK_APP_VARIANT = "evolution"
if (-not $env:IBKR_PORT) { $env:IBKR_PORT = "4002" }

Write-Host ""
Write-Host "=== PKtradingIBKR PRODUCTION ==="
Write-Host "Backend:  http://localhost:8180"
Write-Host 'Frontend: http://localhost:4300  - Replay Lab / Edge Lab'
Write-Host 'Mobile:   http://<this-pc-ip>:8180  - or ZeroTier Home in app'
Write-Host "Logs:     logs\evolution-runtime.log"
Write-Host "          logs\frontend-prod.log"
Write-Host "Stop:     .\stop-backends.ps1"
Write-Host ""

$LocalProps = Join-Path $Root "config\application-local.properties"
if (Test-Path $LocalProps) {
    $env:SPRING_CONFIG_IMPORT = "optional:file:./config/application-local.properties"
    Write-Host "Config:   config\application-local.properties"
} else {
    Write-Host "WARN:     config\application-local.properties missing - DB password may be empty"
}

$javaCmd = "java -jar `"$($Jar.FullName)`" >> `"$LogFile`" 2>&1"
Start-Process -FilePath "cmd.exe" -ArgumentList "/c", $javaCmd `
    -WorkingDirectory $Root `
    -WindowStyle Hidden

Write-Host "Waiting for backend..."
$ready = $false
foreach ($i in 1..45) {
    try {
        Invoke-WebRequest -Uri "http://localhost:8180/api/live-trader/runtime" -UseBasicParsing -TimeoutSec 2 | Out-Null
        $ready = $true
        break
    } catch { Start-Sleep -Seconds 1 }
}
if ($ready) { Write-Host "Backend OK." } else { Write-Host "WARN: Backend slow to start - check logs\evolution-runtime.log" }

$serveDist = $Dist
$serveCmd = "npx --yes serve -s `"$serveDist`" -l 4300 >> `"$FrontLog`" 2>&1"
Start-Process -FilePath "cmd.exe" -ArgumentList "/c", $serveCmd `
    -WorkingDirectory $Root `
    -WindowStyle Hidden

Write-Host "Frontend starting on :4300"
Write-Host ""
Write-Host "Open browser: http://localhost:4300/replay-lab"
Write-Host "Tail backend log: Get-Content logs\evolution-runtime.log -Wait"
