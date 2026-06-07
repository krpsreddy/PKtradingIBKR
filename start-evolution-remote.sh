#!/usr/bin/env bash
# Evolution + remote PostgreSQL (192.168.2.17). IBKR/scanner/execution unchanged from evolution profile.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

export SPRING_PROFILES_ACTIVE=evolution,remote
export PK_APP_VARIANT=evolution
export IBKR_PORT="${IBKR_PORT:-7497}"

echo "=== PKtradingIBKR EVOLUTION + REMOTE DB ==="
echo "Backend:  http://localhost:8180"
echo "DB host:  192.168.2.17:5432 (profile: remote)"
echo "Profiles: ${SPRING_PROFILES_ACTIVE}"
echo "Test:     curl -s http://localhost:8180/api/system/db-test | jq ."
echo ""

"$ROOT/start-evolution.sh"
