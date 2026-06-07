# Phase 229 — Swing Portfolio Builder

Transforms ranked scanner output into a **recommended portfolio** with allocations, cash target, sector limits, and risk score. This is the intended input for Phase 230 paper trading and Phase 231 auto execution.

## Components

| Class | Role |
|-------|------|
| `PositionQualityScorer` | 0–100 score: 25% trend, 25% entry, 20% validation, 15% move, 15% risk |
| `SectorExposureEngine` | Cluster symbols (SEMIS, AI, …), max 2 per sector (configurable) |
| `SwingPortfolioBuilder` | Selects positions, allocation bands, cash % |
| `PortfolioRiskEngine` | Portfolio risk 0–100 → LOW / MEDIUM / HIGH / EXTREME |
| `SwingPortfolioService` | Cached portfolio; rebuild from scanner cache |

## APIs

- `GET /api/swing/portfolio?capital=25000`
- `GET /api/swing/portfolio/risk`
- `GET /api/swing/portfolio/exposure`
- `POST /api/swing/portfolio/rebuild`

## Config (`application.properties`)

```properties
swing.portfolio.default-capital=25000
swing.portfolio.max-positions-per-sector=2
swing.portfolio.max-positions=8
swing.portfolio.min-allocation-score=70
```

## Mobile

Swing tab: **SCANNER | VALIDATION | PORTFOLIO**

## Verify

```bash
curl -s 'http://localhost:8180/api/swing/portfolio/rebuild' -X POST | jq '{cashPct, riskLevel, positions: [.positions[] | {symbol, allocationPct, positionScore}]}'
```

Restart: `./start-evolution.sh`
