# PK Trading Implementation History

> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).
> Rebuilt from `git log --all` in REPO (45 commits), `docs/phases/*.md`, HO and KN. No Development History doc exists (gap G-1).
> "Implemented" = code exists in git. "Tested" = tests or logs cited. "Paper/live" = only where evidence exists.

## 1. Timeline

```mermaid
flowchart LR
  A[Before 2026-05-25<br/>phases 1-136<br/>NOT IN GIT] --> B[2026-05-25..29<br/>initial commit, phases 137-221<br/>dual runtime, Flutter]
  B --> C[2026-06-07<br/>phases 222-241<br/>daily candles, swing scanner,<br/>paper orders, readiness]
  C --> D[2026-11-29..12-05<br/>Python scanners, v2,<br/>catalyst, LEAPS, research]
  D --> E[2026-12-02..06<br/>Flutter scanner screen,<br/>session freshness, fail-closed]
  E --> F[2026-12-08<br/>PKJ-025 integration,<br/>strategy-aware tabs,<br/>scanning fix, security]
```

## 2. Git history by period (REPO, `git log --all`)

| Date | Commit | Branch | What (commit message) |
|---|---|---|---|
| 2026-05-25 | e92d756 | main | Initial commit (already contains phases 137-169) |
| 2026-05-26 | 40057c5 | main (head) | Canonical autonomous execution terminology doc |
| 2026-05-26 | f73b7f2 | phase-181 | Paper execution research, live trader stack, Flutter app (phases 181-185) |
| 2026-05-29 | db87d63 | intraday-scanner | Intraday scanner, dual runtime, IBKR stream stabilization (phases 186-221) |
| 2026-06-07 | e1f96a6 | origin/intraday-scanner | Swing intelligence, trading readiness, mobile viewer mode (phases 222-241) |
| 2026-12-02 | 5d098ed | intraday-scanner | WIP scanner/telemetry/readiness from Mac tree |
| 2026-12-02..03 | c109b5e..be10b20 | mobile-scanner-screen | Flutter Stock Scanner screen, Tailscale default, READY TO BUY / WAIT badges, PRICE NOT LIVE |
| 2026-12-04 | 08ab4be | feature/mac-flutter-ready-sync | READY badge fixes, deal-capped handling |
| 2026-12-05 | ac4fe5d, f105f80, 916a3dc | agent-d-flutter-data-ux | Price source, ET time, missing inputs, rvolStatus |
| 2026-12-05 | 41cc0b8 | feature/scanner-session-quality | Session-aware freshness and data quality |
| 2026-12-05 | 9732619 | feature/restore-three-scanners | Keep SCAN on own endpoint |
| 2026-12-05..06 | df01a32, 046ff07, de12318, 287b933, a5b1997, de25876, 55dea45 | develop | Production backend onto develop with startup safety; drop unusable bars; **fail closed before every broker order** (55dea45) |
| 2026-12-07 | 18b8bb7 | origin/fix/live-bar-builder-trades-volume | Live candle OHLC/volume from trade data |
| 2026-12-08 | 9bb6e90, da5e6b4 | feature/pkj025-mobile | Flutter Strategy tab; all tabs strategy-aware |
| 2026-12-08 | 3a5c655 | feature/pkj025-daily-swing | **Integrate PKJ-025 daily swing strategy** |
| 2026-12-08 | c7edee6, ae7d050, ad4a2ed | same | Strategy-aware portfolio endpoints; reconciliation fixes (entry-time sizing, benchmark log, blocked setups) |
| 2026-12-08 | 729fdad, 5a1df23 | same | Docs: reconciliation, universe proposal, tab audit; replay + U3 switch |
| 2026-12-08 | f2ad167 | same | Intraday exit price, costs, realized $ P&L columns |
| 2026-12-08 | 554a546, 0592ef7 | same | scanning-on-startup option; fix so it survives the ready event |
| 2026-12-08 | 3f69dc8 | same | Remove plaintext DB password from docs (credential rotated) |
| 2026-12-08 | c98b6cc | same | Merge feature/pkj025-mobile |
| 2026-12-08 | 6aba699 | same (head) | Handoff update |
| 2026-12-08 | 4d5aba8 | backup/mac-flutter-wip-2026-12-08 | Backup of 22 uncommitted Mac Flutter files (not for merge) |

Nothing merged into `main` or `develop` after these dates (HO F).

## 3. Modules: objective, implementation, status, evidence

| # | Module | Objective | Implemented (where) | Status / evidence | Remaining |
|---|---|---|---|---|---|
| 1 | Intraday signal engine | 5m live bars; MOM_BUY, PULL_BUY, CONT_BUY, OPEN_MOM_BUY; ranking; auto-paper hook | `IntradaySignalEngineStrategy`, `livetrader/LiveTraderAutoExecutionHook` (HO A, C5) | Implemented. Paused for new auto-paper entries while PKJ-025 is active. `paper_execution_records` has 1 old record (HO G5). **No paper track record** | Proven edge: none (PKJ-004..021 intraday research failed) |
| 2 | Autonomous execution / IBKR orders | Paper orders via IBKR with safety gates | Phases 137-169, 181-184, 196-201, 210, 221, 232-239; `paper/PaperOrderPlacementService`; develop 55dea45 fail-closed | Implemented in code. Phase 239 policy: IBKR paper only, manual exits. Current simulator: blocked ports, simulated fills, execution OFF (HO E). **No live orders** (HO hard rule 1) | Live trading not approved |
| 3 | Risk controls | Kill switch, execution off at start, max positions | `RuntimeBootstrap.onReady` forces execution/auto/Telegram/kill switch OFF (HO E); portfolio orchestration max 1 position (PROJECT_MEMORY, outdated) | Implemented; verified at startup (HO E) | Position-sizing/drawdown review suggested (RR-013) |
| 4 | Python scanners | Daily pattern scan, ranking, sizing | `F:\pk-research\scanner` (frozen backup), `F:\pk-research\scanner_v2` (primary since 1 Dec), `F:\pk-research\ai_scanner`, `F:\pk-research\ai_leaps`, `F:\pk-research\catalyst_scanner`, `F:\pk-research\sector_pulse` | Research tools; no orders; LEAPS tests 37/37 (KN 02). Picks do not beat random entry (RR-011, RR-014) | App integration plan is draft only (`F:\pk-research\scanner\INTEGRATION_PLAN.md`) |
| 5 | Java daily swing scanner | Daily long/short swing ranking | Phases 222-230; `com.tradingbot.swing.scanner`, cron 06:30 NY (KN swing audit) | Implemented; audited 5 Dec. 3 inherited test failures in `swing.daily.trend` (HO G4) | Outcome validation (phase 228) results NOT AVAILABLE |
| 6 | PKJ-025 daily swing | Long-only RSI-2 dip in uptrend | `com.tradingbot.strategy.pkj025`, `DailyOrderRouter` (simulated fills), scheduler 06:30/17:30 NY (HO C1) | **Simulator only.** Replay 138 trades PF 1.22; U3 81 trades PF 1.17 (HO C2). Research FAIL (PKJ-048) | Keep as simulator; not for live |
| 7 | Pine scripts | TradingView validation | `docs/strategies/pine/PKR_PKJ025_Daily_Swing.pine` v2; PR `overnight\*.pine`, `phase3\*.pine`, `tradingview\PKR_SPY200_*`; PR `new_strategy\PK_ORB_*`, `PK_Quality_Entry_*` | Research only. Phase 186/214/217/218 TV bridges in code (titles only checked) | SPY Trend ADJ unsaved in TV (HO) |
| 8 | SPY 200-day trend | Drawdown overlay | PR `tradingview\` scripts + paper setup | Research; paper routine written; **no paper results found** | Paper test only if PK approves |
| 9 | Angular dashboard | Research/replay + live views | `frontend/` (28 app dirs in `pk-pkj025`; 25 in main tree); `/strategy` route `StrategyConsoleComponent` (HO D) | Served on :4300; not rebuilt since PKJ-025 console (HO B3); 9 template warnings, no spec tests (HO G4) | Rebuild when needed |
| 10 | Java/Spring Boot backend | Core platform | Spring Boot 3.3.5, Java 21, :8180 (HO B3); 846 main / 78 test Java files in Mac `pk-pkj025` (main tree on backup branch: 328 / 1) | 402 tests, 3 known failures, H2 only (HO G4) | Fix 3 failing tests (inherited) |
| 11 | PostgreSQL | Candles, signals, strategy tables | PG 16, DB `trading_signals`, Hibernate ddl-auto=update, no Flyway (HO B4) | 110,141 daily_candle rows; snapshots + rollback scripts (HO B4-B5) | Schema migrations tool absent |
| 12 | Market data | IBKR streams + Yahoo research | Phases 191, 194, 216, 219, 222; fix 18b8bb7 | TRA-12 issues: Gateway auto-logoff, single-retry reconnect, 8-stream cap, 30-min backfill gap, signal engine stuck (KN 04, CHAT-based) | TRA-12 unresolved; Gateway 1047 support ends 15 Dec 2026 (KN 01, unverified) |
| 13 | Schedulers | Scans, PKJ-025 runs | `NanoScannerScheduler` 1s (PROJECT_MEMORY); swing 06:30; PKJ-025 06:30/17:30 + startup catch-up (HO) | Implemented | - |
| 14 | Flutter mobile | Live trader + scanner viewer | `pk-live-trader-mobile/` (135 Dart files in `pk-pkj025`; 48 in main tree); 7 tabs at da5e6b4 (HO D) | 91 tests passed at 9bb6e90; da5e6b4 REQUIRES VERIFICATION (HO G4) | Mac WIP backed up, not merged (4d5aba8) |

## 4. Architecture decisions on record

| Decision | Source |
|---|---|
| One app hosting several independently validated strategies on shared portfolio/risk/P&L | HO A |
| Exactly one active strategy (`strategy_selection`); intraday paused when PKJ-025 active | HO A, C5 |
| Fresh process never enables paper or auto execution | HO E |
| Simulator uses closed IBKR ports and simulated fills | HO E |
| Canonical branch `feature/pkj025-daily-swing`; no merges to main/develop without approval | HO 0a, hard rules |
| Original Python scanner stays byte-identical as backup; v2 primary | `F:\pk-research\scanner_v2\README.md` |
| News/catalysts can only make decisions stricter | `F:\pk-research\catalyst_scanner\README.md` |
| TradingView normal candles with realistic costs as primary backtest; no Heikin Ashi proof | HO A, hard rule 8 |

## 5. Known bugs and unfinished work

| Item | Status | Source |
|---|---|---|
| Scanning OFF after restart | Fix 0592ef7 verified on 3 restarts (HO); **PK: keep open** | HO 0; PK official |
| 3 failing backend tests | Inherited, open | HO G4 |
| TRA-12 Gateway/stream issues | Open, no doc | KN 04 |
| `run-sim.ps1` not versioned | Open | HO 0 |
| Selection audit shows `grokbot-stepC-verify` as changed_by | Open note | HO G6 |
| Intraday historical P&L record id 1 lacks exit price | Not reconstructable | HO G5 |
| Scanner app integration | Draft plan only | `F:\pk-research\scanner\INTEGRATION_PLAN.md` |
| Flutter test re-run at da5e6b4 | Needed | HO G4 |
| PROJECT_MEMORY.md outdated | Needs refresh | REPO docs |
