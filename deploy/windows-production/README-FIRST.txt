PK Trading - Windows production folder
======================================

Copy this ENTIRE folder to the laptop (e.g. F:\StartTradingApp).
Use USB, ZIP, or robocopy. Do NOT copy-paste script text from a browser.

REQUIRED on the laptop (install once):
  - Java 21 (Temurin)
  - PostgreSQL 16 (database trading_signals)
  - IBKR Gateway (paper API port 4002)
  - Node.js LTS (for npx serve on port 4300)
  - config\application-local.properties (included in ZIP from Mac packager)
  - ZeroTier (Authorized) for iPhone/Mac remote access
  - Firewall: right-click Open-Firewall-8180.bat -> Run as administrator

ZERO TIER (iPhone / Mac -> Windows server):
  Windows ZT IP: 10.68.74.16
  API URL: http://10.68.74.16:8180
  Test from Mac/iPhone Safari (NOT from Windows browser to 10.68.74.16):
    http://10.68.74.16:8180/api/live-trader/live-scan?limit=1
  LAN also works: http://192.168.2.17:8180

START (double-click):
  Start-PK-Trading.bat

STOP:
  Stop-PK-Trading.bat        (backend + frontend)
  Stop-PK-Frontend.bat       (frontend :4300 only — keeps API on :8180)

FRONTEND ONLY (after copying new browser\ files):
  Stop-PK-Frontend.bat
  Start-PK-Frontend.bat

LOGS:
  logs\evolution-runtime.log
  logs\frontend-prod.log

URLS (on the Windows laptop):
  Web UI:  http://localhost:4300/replay-lab
  API:     http://localhost:8180

From Mac/phone on same Wi-Fi (after rebuild with latest frontend):
  Web UI:  http://192.168.2.17:4300/replay-lab
  API:     http://192.168.2.17:8180  (UI auto-uses this host, not localhost)

IMPORTANT:
  - Do NOT run ./run-production.ps1 from Git Bash (bash strips $ variables).
  - Always use Start-PK-Trading.bat or:
      powershell.exe -NoProfile -ExecutionPolicy Bypass -File run-production.ps1

If this folder has no JAR or frontend dist yet, on your Mac run:
  ./scripts/package-windows-bundle.sh
Then copy the generated ZIP from dist\pk-windows-production.zip
