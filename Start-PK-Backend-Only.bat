@echo off
cd /d "%~dp0"
title PK Trading - Backend JAR
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-backend-jar.ps1"
echo.
echo Backend log: logs\evolution-runtime.log
echo API: http://localhost:8180
pause
