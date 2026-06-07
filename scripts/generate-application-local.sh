#!/usr/bin/env bash
# Create src/main/resources/application-local.properties from example (once per machine).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/src/main/resources/application-local.properties"
EXAMPLE="$ROOT/src/main/resources/application-local.properties.example"

if [[ -f "$DEST" ]]; then
  echo "Already exists: $DEST"
  exit 0
fi

cp -f "$EXAMPLE" "$DEST"
echo "Created $DEST"
echo "Edit spring.datasource.password, telegram.*, FINNHUB_API_KEY, then re-run package-windows-bundle.sh"
