@echo off
cd /d "%~dp0"
title PK Trading - Production
echo Starting PK Trading (backend + web UI)...
echo Do not run .ps1 from Git Bash - use this .bat file.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-production.ps1"
if errorlevel 1 (
  echo.
  echo FAILED. See logs\evolution-runtime.log
  pause
  exit /b 1
)
echo.
echo Running. Open http://localhost:4300/replay-lab
echo Logs: logs\evolution-runtime.log
echo Stop: run stop-backends.ps1 or Stop-PK-Trading.bat
pause
