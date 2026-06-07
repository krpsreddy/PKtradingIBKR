# Phase 231 — Mobile Viewer Mode

## Architecture

- **Backend (producer):** `MobileDashboardPublisher` refreshes in-memory dashboard every **5s** from cached scanner/feed — never calls `LiveScannerService.refresh()`.
- **Mobile (viewer):** `GET /api/mobile/dashboard` only — no tier1/quotes/live-scan polling.

## Backend

| Component | Path |
|-----------|------|
| Publisher | `com.tradingbot.mobile.MobileDashboardPublisher` |
| API | `GET /api/mobile/dashboard` |
| Cache read | `LiveScannerService.peekSnapshot()` |

Payload: runtime, tier1, liveScan, positions, PnL, integrity (ops), market, paper status, advisories, top bearish, stream state, analytics.

Auto paper execution runs on publisher tick (not on mobile GET).

## Mobile refresh policy

| Tab | Policy |
|-----|--------|
| Intraday | Load on open + 30s + pull-to-refresh |
| Swing | Load once + pull-to-refresh |
| Positions | 30s + pull-to-refresh |
| PnL | 30s (shared dashboard) |
| Monitor | 15s |

Removed: 3–5s tier1, live-scan, quotes, snapshot polling.

## Verify

1. Restart backend — confirm `MobileDashboardPublisher` logs no errors.
2. Open app — `GET /api/mobile/dashboard` only (not `/tier1`, `/quotes` spam).
3. Scanner generation still advances with phone disconnected.
4. DB active connections stay well below pool max under mobile use.
