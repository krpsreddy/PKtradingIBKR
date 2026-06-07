# Run once as Administrator on the Windows trading laptop.
# Allows LAN + ZeroTier + Tailscale to reach the backend on port 8180.
#Requires -RunAsAdministrator

$ErrorActionPreference = "Stop"

$rules = @(
    @{ Name = "PK Trading API 8180"; Port = 8180 },
    @{ Name = "PK Trading UI 4300"; Port = 4300 }
)

foreach ($r in $rules) {
    $existing = Get-NetFirewallRule -DisplayName $r.Name -ErrorAction SilentlyContinue
    if ($existing) {
        Write-Host "Rule already exists: $($r.Name)"
        continue
    }
    New-NetFirewallRule -DisplayName $r.Name `
        -Direction Inbound `
        -Action Allow `
        -Protocol TCP `
        -LocalPort $r.Port `
        -Profile Any `
        -Enabled True | Out-Null
    Write-Host "Created firewall rule: $($r.Name) TCP $($r.Port) (all profiles)"
}

Write-Host ""
Write-Host "Verify backend is listening:"
Write-Host "  netstat -an | findstr :8180"
Write-Host ""
Write-Host "On this PC (should work):"
Write-Host "  http://localhost:8180/api/live-trader/live-scan?limit=1"
Write-Host "  http://192.168.2.17:8180/api/live-trader/live-scan?limit=1"
Write-Host ""
Write-Host "From Mac/iPhone with ZeroTier ON (test there, not only on Windows):"
Write-Host "  http://10.68.74.16:8180/api/live-trader/live-scan?limit=1"
