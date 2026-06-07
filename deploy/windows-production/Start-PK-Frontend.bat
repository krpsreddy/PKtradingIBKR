@echo off
cd /d "%~dp0"
title PK Trading - Frontend Only
echo Starting web UI on port 4300 (backend 8180 unchanged)...
echo Do not run .ps1 from Git Bash - use this .bat file.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-frontend.ps1"
if errorlevel 1 (
  echo.
  echo FAILED. See logs\frontend-prod.log
  pause
  exit /b 1
)
echo.
echo Open http://localhost:4300/replay-lab
echo Stop UI only: Stop-PK-Frontend.bat
pause
