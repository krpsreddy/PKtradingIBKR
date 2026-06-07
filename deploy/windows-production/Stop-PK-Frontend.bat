@echo off
cd /d "%~dp0"
title PK Trading - Stop Frontend
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0stop-frontend.ps1"
pause
