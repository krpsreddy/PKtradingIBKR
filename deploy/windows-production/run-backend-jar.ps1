# Evolution backend from fat JAR only (port 8180). Logs -> logs\evolution-runtime.log
param(
    [switch]$Foreground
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

$Jar = Get-ChildItem -Path (Join-Path $Root "target\pktradingIBKR-*.jar") -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '\.original$' } |
    Select-Object -First 1
if (-not $Jar) {
    Write-Host "JAR not found. Run build-production.ps1 or copy a full bundle."
    exit 1
}

Get-NetTCPConnection -LocalPort 8180 -ErrorAction SilentlyContinue |
    ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'pktradingIBKR' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 1

$env:SPRING_PROFILES_ACTIVE = "evolution"
$env:PK_APP_VARIANT = "evolution"
if (-not $env:IBKR_PORT) { $env:IBKR_PORT = "4002" }

Write-Host '=== PK Evolution backend - JAR ==='
Write-Host "JAR:     $($Jar.Name)"
Write-Host "API:     http://localhost:8180"
Write-Host "IBKR:    port $env:IBKR_PORT - Gateway paper=4002"
Write-Host "Log:     logs\evolution-runtime.log"
Write-Host "Stop:    Stop-PK-Trading.bat"
Write-Host ""

$LocalProps = Join-Path $Root "config\application-local.properties"
if (Test-Path $LocalProps) {
    $env:SPRING_CONFIG_IMPORT = "optional:file:./config/application-local.properties"
}

if ($Foreground) {
    java -jar $Jar.FullName 2>&1 | Tee-Object -FilePath $LogFile
} else {
    $javaCmd = "java -jar `"$($Jar.FullName)`" >> `"$LogFile`" 2>&1"
    Start-Process -FilePath "cmd.exe" -ArgumentList "/c", $javaCmd `
        -WorkingDirectory $Root `
        -WindowStyle Hidden
    Write-Host "Backend started in background."
    Write-Host "Tail log:  Get-Content logs\evolution-runtime.log -Wait"
}
