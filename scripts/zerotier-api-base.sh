#!/usr/bin/env bash
# Paper backend URL via ZeroTier or public IP:port-forward (home server).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=scripts/load-mobile-env.sh
source "$ROOT/scripts/load-mobile-env.sh"
if [[ -n "${ZEROTIER_API_BASE:-}" ]]; then
  echo "${ZEROTIER_API_BASE}"
  exit 0
fi
# Prefer ZT virtual IP + backend port 8180 (not router port-forward 21238).
if [[ -n "${PK_ZEROTIER_IP:-}" ]]; then
  echo "http://${PK_ZEROTIER_IP}:8180"
  exit 0
fi
HOST="${PK_ZEROTIER_HOST:-10.68.74.16}"
PORT="${PK_ZEROTIER_PORT:-8180}"
echo "http://${HOST}:${PORT}"
