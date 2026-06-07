@echo off
cd /d "%~dp0"
if not exist logs\evolution-runtime.log (
  echo No log yet. Start the app first.
  pause
  exit /b 1
)
powershell.exe -NoProfile -Command "Get-Content '%~dp0logs\evolution-runtime.log' -Wait -Tail 80"
