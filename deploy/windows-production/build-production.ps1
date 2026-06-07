# One-time (or after code changes): fat JAR + Angular static files (Windows).
$ErrorActionPreference = "Stop"
$Root = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($Root)) {
    $Root = Split-Path -Parent $MyInvocation.MyCommand.Path
}
Set-Location $Root

Write-Host "=== Build production artifacts ==="

Write-Host '[1/2] Backend JAR - Maven package...'
& mvn -q package -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Maven package failed" }

$Jar = Get-ChildItem -Path (Join-Path $Root "target\pktradingIBKR-*.jar") -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '\.original$' } |
    Select-Object -First 1
if (-not $Jar) { throw "JAR not found under target\" }
Write-Host "  -> $($Jar.FullName)"

Write-Host '[2/2] Frontend - Angular evolution...'
Push-Location (Join-Path $Root "frontend")
if (-not (Test-Path "node_modules")) {
    Write-Host '  npm install - first time...'
    & npm install
    if ($LASTEXITCODE -ne 0) { throw "npm install failed" }
}
& npx ng build --configuration=evolution
if ($LASTEXITCODE -ne 0) { throw "ng build failed" }
Pop-Location

$Dist = Join-Path $Root "frontend\dist\trading-dashboard\browser"
if (-not (Test-Path (Join-Path $Dist "index.html"))) {
    $Dist = Join-Path $Root "frontend\dist\trading-dashboard"
}
if (-not (Test-Path (Join-Path $Dist "index.html"))) {
    throw "Frontend build missing index.html in dist"
}

Write-Host ""
Write-Host "Done."
Write-Host "  Backend JAR: $($Jar.FullName)"
Write-Host "  Frontend:    $Dist"
Write-Host ""
Write-Host "Run: Start-PK-Trading.bat"
