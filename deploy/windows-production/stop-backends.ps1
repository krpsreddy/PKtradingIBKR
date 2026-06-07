# Stop PK backends (8180/8080) and production frontend (4300).
$Root = $PSScriptRoot
if ($Root) { Set-Location $Root }

function Stop-ListenersOnPort {
    param([int]$Port)
    $stopped = @{}
    Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue |
        ForEach-Object {
            $ownerId = $_.OwningProcess
            if ($ownerId -le 0 -or $stopped.ContainsKey($ownerId)) { return }
            $p = Get-Process -Id $ownerId -ErrorAction SilentlyContinue
            if (-not $p) { return }
            Stop-Process -Id $ownerId -Force -ErrorAction SilentlyContinue
            $stopped[$ownerId] = $true
            Write-Host "Stopped port $Port - $($p.ProcessName) PID $ownerId"
        }
}

# Frontend: npx serve (node), not java
Stop-ListenersOnPort -Port 4300

# Backends: JAR on 8180 / 8080
Stop-ListenersOnPort -Port 8180
Stop-ListenersOnPort -Port 8080

Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
    Where-Object {
        ($_.Name -eq 'java.exe' -and $_.CommandLine -match 'TradingBotApplication|spring-boot:run|pktradingIBKR') -or
        ($_.Name -eq 'node.exe' -and $_.CommandLine -match 'serve')
    } |
    ForEach-Object {
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
        Write-Host "Stopped $($_.Name) PID $($_.ProcessId)"
    }

Write-Host "Done."
