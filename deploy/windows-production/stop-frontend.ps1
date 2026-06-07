# Stop production Angular static server on port 4300 only (backend 8180 stays up).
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

Stop-ListenersOnPort -Port 4300

Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -eq 'node.exe' -and $_.CommandLine -match 'serve' } |
    ForEach-Object {
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
        Write-Host "Stopped node serve PID $($_.ProcessId)"
    }

Write-Host "Frontend stopped (4300). Backend on 8180 was not touched."
