@echo off
cd /d "%~dp0"
net session >nul 2>&1
if errorlevel 1 (
  echo Right-click this file and choose "Run as administrator"
  pause
  exit /b 1
)
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Open-Firewall-8180.ps1"
pause
