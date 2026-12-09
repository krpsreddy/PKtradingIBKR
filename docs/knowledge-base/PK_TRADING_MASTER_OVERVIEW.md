# PK Trading Master Overview

> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).
> One-page map of the whole platform. Detail lives in the other knowledge-base files.
> Status words: RESEARCH (study only), IMPLEMENTED (code in git), SIMULATOR (simulated fills), PAPER (IBKR paper account), LIVE (real money).
> **No strategy has a LIVE status. No real-money results exist in any source read.**

## 1. Platform map

```mermaid
flowchart TB
  IB[IB Gateway :4001<br/>never touched by research] --> BE
  YF[Yahoo / yfinance<br/>research data] --> PY
  BE[Spring Boot backend :8180<br/>Java 21] --> PG[(PostgreSQL 16<br/>trading_signals)]
  BE --> NG[Angular dashboard :4300]
  BE --> FL[Flutter app<br/>pk-live-trader-mobile]
  PY[Python research + scanners<br/>F:\pk-research] --> V2[Scanner v2 API :8765]
  V2 --> FL
  PR[Pine / TradingView<br/>F:\pk-pine-research] -.validation.-> PY
```

## 2. The 11 areas at a glance

| # | Area | Objective | Status (evidence) | Result in one line | Detail |
|---|---|---|---|---|---|
| 1 | Intraday scanner + signal engines | 5m momentum/pullback buys | IMPLEMENTED; paused when PKJ-025 active (HO C5) | Intraday Pine/Python research: all failed (PKJ-004..021) | History s3 #1 |
| 2 | Execution, IBKR, orders, risk | Gated paper orders | IMPLEMENTED (paper path + fail-closed 55dea45); OFF at startup | No paper track record found; no live orders | History s3 #2-3 |
| 3 | Swing long/short | Daily swing ranking | IMPLEMENTED (Java scanner, phases 222-230); audited 5 Dec | Outcome validation NOT AVAILABLE | History s3 #5 |
| 4 | Python scanners | Daily picks, AI, LEAPS, catalysts | RESEARCH tools; v2 primary since 1 Dec | Picks vs random +0.009R (no edge, RR-011) | Register RR-004..015 |
| 5 | PKJ-025 + Pine | RSI-2 dip in uptrend | SIMULATOR (Java), Pine v2 | Research FAIL on PIT S&P 100 (PKJ-048) | Journal |
| 6 | SPY 200-day trend + paper | Drawdown control | RESEARCH; paper routine written | Lower drawdown, lower return than SPY; no paper results found | Journal PKJ-042 |
| 7 | Discovery, backtests, rejections | Find a real edge | RESEARCH | **No strategy has passed all validation gates** | Journal, Register |
| 8 | YouTube / academic / practitioner | Evidence base | RESEARCH (CV1-CV3) | Ideas only; trader claims unverified | Journal s5 |
| 9 | Angular, Spring Boot, Postgres, data, schedulers | Platform | IMPLEMENTED; 402 tests, 3 failing | TRA-12 data issues open | History s3 #9-13 |
| 10 | Flutter app | Mobile viewer | IMPLEMENTED; 7 strategy-aware tabs | 91 tests at 9bb6e90; da5e6b4 unverified | History s3 #14 |
| 11 | Architecture, bugs, unfinished | - | See History s4-s5 | Scanning restart kept open | Status file |

## 3. Research funnel (all strategy work to date)

```mermaid
flowchart LR
  I[Ideas<br/>CV1-CV3, trader rules,<br/>overnight grids] --> S[Screen<br/>Python, yfinance]
  S -->|most fail| X1[REJECTED]
  S --> H[Holdouts / PIT test<br/>costs + benchmark]
  H -->|fail| X2[REJECTED / FAIL]
  H --> T[TradingView check]
  T --> P[Paper]
  P --> L[Live]
  style P stroke-dasharray: 5 5
  style L stroke-dasharray: 5 5
```

| Stage | Count reached | Example |
|---|---|---|
| Ideas logged | PKJ-001..048 + PROPOSED 049..061 + RR studies | - |
| Passed screen | Some (PKJ-025, R1, R2, T1, T2, MB2, S1) | - |
| Passed PIT + costs + benchmark | **0** | PKJ-047/048 FAIL; S1 3y vs SPY fail |
| Paper with results | **0 found** | SPY Trend setup only |
| Live | **0** | - |

## 4. Benchmarks used

| Benchmark | Where | Example value (source) |
|---|---|---|
| SPY buy & hold | All tests | 2023-12..2026-12: +62.49% (S1 3y report) |
| Equal-weight S&P 100 | Stage 2 | 1y: +9.06% (weekly reversal) |
| Random entry / placebo | Scanner research | v2 picks vs random +0.009R (RR-011) |
| SPY 200-day trend | ETF strategies | CAGR 8.06%, max DD 25.9%, 17 trades (adj. close, TV recon) |

## 5. Hard rules (HO, PK)

| # | Rule |
|---|---|
| 1 | No live orders; research and decision support only |
| 2 | Original Python scanner untouched (backup); v2 primary |
| 3 | No changes to code, DB, broker account without PK's approval |
| 4 | Do not claim a feature complete unless verified in code and tests |
| 5 | Record every completed research task only after PK review |
| 6 | Never invent results; NOT AVAILABLE when missing |
| 7 | Run analysis on PK's machines; no copies on the bot box |
