#!/usr/bin/env bash
# Build JAR + frontend, then pack one folder/ZIP for Windows (F:\StartTradingApp).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BUNDLE_SRC="$ROOT/deploy/windows-production"
OUT="$ROOT/dist/pk-windows-production"
ZIP="$ROOT/dist/pk-windows-production.zip"

echo "=== Package Windows production bundle ==="
echo "[1/3] Build artifacts..."
"$ROOT/build-production.sh"

JAR="$(ls -1 "$ROOT/target"/pktradingIBKR-*.jar 2>/dev/null | grep -v '.original' | head -1)"
if [[ -z "${JAR}" || ! -f "${JAR}" ]]; then
  echo "ERROR: JAR missing after build"
  exit 1
fi

DIST_ROOT="$ROOT/frontend/dist/trading-dashboard"
DIST_SRC="$DIST_ROOT"
if [[ -d "$DIST_ROOT/browser" ]]; then
  DIST_SRC="$DIST_ROOT/browser"
fi
if [[ ! -f "$DIST_SRC/index.html" ]]; then
  echo "ERROR: frontend dist missing index.html in $DIST_SRC"
  exit 1
fi

echo "[2/3] Assemble $OUT ..."
rm -rf "$OUT"
mkdir -p "$OUT/target" "$OUT/logs" "$OUT/config" "$OUT/frontend/dist/trading-dashboard/browser"

cp -f "$JAR" "$OUT/target/"
cp -R "$DIST_SRC/." "$OUT/frontend/dist/trading-dashboard/browser/"

for f in README-FIRST.txt run-production.ps1 build-production.ps1 run-backend-jar.ps1 stop-backends.ps1 \
  stop-frontend.ps1 start-frontend.ps1 \
  Start-PK-Trading.bat Start-PK-Backend-Only.bat Stop-PK-Trading.bat \
  Start-PK-Frontend.bat Stop-PK-Frontend.bat View-Logs.bat \
  Open-Firewall-8180.ps1 Open-Firewall-8180.bat; do
  cp -f "$BUNDLE_SRC/$f" "$OUT/"
done

LOCAL_PROPS="$ROOT/src/main/resources/application-local.properties"
EXAMPLE_PROPS="$ROOT/src/main/resources/application-local.properties.example"
if [[ -f "$LOCAL_PROPS" ]]; then
  cp -f "$LOCAL_PROPS" "$OUT/config/application-local.properties"
  echo "  Config: included your Mac application-local.properties"
else
  cp -f "$EXAMPLE_PROPS" "$OUT/config/application-local.properties"
  echo "  WARN: No src/main/resources/application-local.properties on this Mac."
  echo "        Bundled example - edit config/application-local.properties (DB password) before first run on laptop."
fi
cp -f "$BUNDLE_SRC/config/README.txt" "$OUT/config/README.txt" 2>/dev/null || true
touch "$OUT/logs/.gitkeep"

echo "[3/3] ZIP -> $ZIP"
rm -f "$ZIP"
mkdir -p "$(dirname "$ZIP")"
(
  cd "$(dirname "$OUT")"
  zip -qr "$(basename "$ZIP")" "$(basename "$OUT")"
)

echo ""
echo "Done."
echo "  Folder: $OUT"
echo "  ZIP:    $ZIP"
echo ""
echo "Copy the ZIP to the laptop, extract to F:\\StartTradingApp (entire folder)."
echo "Config is in config\\application-local.properties (auto-loaded on start)."
echo "Double-click Start-PK-Trading.bat"
