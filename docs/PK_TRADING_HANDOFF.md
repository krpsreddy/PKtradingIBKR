# PK Trading - project handoff

Written 2026-12-08 (America/Toronto) on the Windows laptop from the repos, the database, running processes and evidence files.
Every fact below was checked on 2026-12-08 unless it is marked **NEEDS VERIFICATION**. No secrets are included; none may be added (see Hard rules).
This file is uncommitted until PK approves it.

## 0. Read this first

| # | Item |
|---|---|
| 1 | **Scanning now stays ON after startup (fixed 2026-12-08, commit `0592ef7`, pushed).** `RuntimeBootstrap.onReady()` no longer resets scanning; it starts OFF unless `live-trader.scanning-on-startup=true` (`run-sim.ps1` passes it). Execution, auto-execution, Telegram and kill switch are still forced OFF at startup. Verified on the running jar (sha256 `2DBF7250...1BE9`) across restarts at +30s, +2m, +5m (3 restarts, last one after the credential rotation); evidence in `F:\pk-pkj025-evidence\gb66-scanfix-20261208-1447\`. Rollback: `ROLLBACK.md` section GB-66. |
| 2 | `run-sim.ps1` and `gb64\universe-u3.txt` are **outside the repo** (`F:\pk-pkj025-evidence\`, not a git repository). They are not version-controlled. |
| 3 | The simulator runs the PKJ-025 daily strategy on a 14-ETF universe. Nothing is connected to IBKR and no orders are placed. |
| 4 | Pushed work needs PK's approval for every commit, push, merge and deploy. |

## 0a. Canonical location, sync rule, security (updated 2026-12-08 ~15:40 ET)

| Item | Status |
|---|---|
| Canonical repo and branch | GitHub `krpsreddy/PKtradingIBKR`, branch `feature/pkj025-daily-swing` (backend, Angular, Flutter, docs, journal). `feature/pkj025-mobile` was merged into it (no `main`/`develop` merge). Windows working copy: `F:\pk-pkj025`. Mac working copy: `/Users/pk/IdeaProjects/pk-pkj025`. |
| Do not develop in | `F:\pktradingIBKR` (May code; it only holds the shared git store, `lib\TwsApi.jar` and `application-local.properties`), `F:\pk-pkj025-baseline`, `F:\pk-pkj025-fixes`, the Mac main tree on `feature/scanner-session-quality`. |
| Sync rule | Every change: commit -> `git pull --ff-only` -> push, each with PK's approval. After a push, on the other machine run `git fetch origin && git status --porcelain` (must be clean) then `git pull --ff-only origin feature/pkj025-daily-swing` and compare `git rev-parse HEAD` on both machines with `git rev-parse origin/feature/pkj025-daily-swing`. Never `reset --hard`, never force-push. Files outside git (`run-sim.ps1`, `ROLLBACK.md`, research) are machine-specific; compare with `Get-FileHash` / `shasum -a 256`. |
| Security cleanup (done) | The database password had been written in plaintext in `docs/SESSION_HANDOFF.md` and `docs/OLD_LAPTOP_SETUP_GUIDE*.md`. The Postgres role password was rotated on the Windows laptop (random 40-character value, never printed). The new value lives only in `F:\pktradingIBKR\src\main\resources\application-local.properties` (gitignored, read by `run-sim.ps1` through `SPRING_CONFIG_IMPORT`). The plaintext was replaced by a pointer in the active docs. The old value is still in earlier git commits and in old copies of the docs; it no longer works. |
| Mac handoff files | `docs/HANDOFF.md`, `docs/HANDOFF_TRADING_BOT.md` (scanner-side history) are preserved on the Mac backup branch `backup/mac-flutter-wip-2026-12-08` (not merged). |
| Research status | R1 (PKJ-034): Python holdouts passed (PF 1.98 / 1.92 / 1.51), independent validation (TradingView, paper) is the next step. T2 (PKJ-035): kept as experimental (16 dev trades only). R2 (PKJ-037): holdout A is survivorship-inflated; the rerun with point-in-time membership including delisted stocks has not been done. PKJ-025, its 14-ETF universe and the intraday engine are unchanged. |

## A. Project objective

PK Trading is one application meant to host several independently validated trading strategies that share portfolio, risk, positions, P&L, simulator and analytics infrastructure.

| Strategy | Timeframe | Status |
|---|---|---|
| Intraday signal engine (`INTRADAY_SIGNAL_ENGINE`) | 5m live bars; signals MOM_BUY, PULL_BUY, CONT_BUY, OPEN_MOM_BUY | The original engine: scanner, ranking and an auto-paper hook; positions in `paper_execution_records` |
| PKJ-025 (`PKJ-025`) | Daily (1D) | Added 2026-12-08. Long-only RSI-2 dip in an uptrend; simulator only; positions in `strategy_position` |

Shared infrastructure now exposed read-only: `/api/portfolio/positions`, `/api/portfolio/pnl`, `/api/strategies/health`, `/api/strategies/{id}/trades`. Exactly one strategy is "active" (stored in `strategy_selection`); the intraday engine is paused for new auto-paper entries whenever it is not the active one.

Goals (from PK's instructions, not yet built): more strategies with different behaviour from PKJ-025, each validated on separate development, validation and untouched periods, with realistic costs, and integrated only after independent validation. Candidates are in the Strategy Discovery Journal (section 7). PK prefers TradingView Strategy Tester (normal candles, realistic fills and costs) as the primary backtest environment, wants small test batches that stop early when failing, and does not accept synthetic Heikin Ashi fills as proof.

## B. Repositories, branches and deployment

### B1. Repositories

| Item | Value | Verified |
|---|---|---|
| Backend remote | `https://github.com/krpsreddy/PKtradingIBKR.git` (origin) | `git remote -v` |
| Backend working tree | `F:\pk-pkj025`, branch `feature/pkj025-daily-swing` | yes |
| Flutter app | Folder `pk-live-trader-mobile/` **inside the same repo** (present in the backend tree and on origin branch `feature/pkj025-mobile`). | `git ls-tree`, `git ls-remote` |
| Flutter on the Mac | `/Users/pk/IdeaProjects/pk-pkj025-mobile` (worktree of the Mac clone of the same remote; a worktree of `feature/pkj025-daily-swing` is added for the merged code, see section 0a) | verified 2026-12-08 |
| Other local worktrees on the laptop | `F:\pktradingIBKR` (phase-181-paper-execution-research 6006c6f), `F:\pk-pine-faithful`, `F:\pk-pkj025-baseline` (detached 55dea45), `F:\pk-pkj025-fixes` (fix/pkj025-reconciliation ae7d050), `C:\Users\Purushotham\intraday_recovery_backfill\ws_d_flutter` | `git worktree list` |

### B2. Remote heads (git ls-remote, 2026-12-08 ~12:55)

| Branch | Head |
|---|---|
| `feature/pkj025-daily-swing` | 554a546465fd73ae9e1d4fb9f485961e1e557a8f |
| `feature/pkj025-mobile` | da5e6b4c1eb00cf703fa3cc6c145f19e3858f250 |
| `develop` | 55dea454078346b489f9d06ebd28242f66ba2bf5 |
| `main` | 40057c538a5cf02fdcb50c8070707b0b396c1355 |
| other | agent-d-flutter-data-ux 916a3dc, feature/mac-flutter-ready-sync 08ab4be, feature/scanner-session-quality 41cc0b8, fix/live-bar-builder-trades-volume 18b8bb7, intraday-scanner e1f96a6, phase-181-paper-execution-research 6006c6f |

`fix/pkj025-reconciliation` (ae7d050) exists only locally (worktree `F:\pk-pkj025-fixes`); its content is in the pushed branch through merge ad4a2ed.
Mode/line-ending noise: 49 `.sh` files show as modified with 0 content change (`core.filemode=true`, `core.autocrlf=true`). They are never staged.

### B3. Simulator deployment (verified live)

| Item | Value |
|---|---|
| Backend | Spring Boot 3.3.5, Java 21, port **8180**, PID **5852** (started 2026-12-08 12:48:19 ET), jar `F:\pk-windows-production\target\pktradingIBKR-1.0.0-SNAPSHOT.jar` |
| Jar sha256 | `F94D8311D72880EABF06C473A883B3AB2BD29BC94B93E3E36C7FB5DE041DBCD4` (built from 554a546) |
| Frontend | Angular build served by `npx serve` on port **4300**, PID 2616. Not rebuilt since the PKJ-025 console was added. |
| Live IB Gateway | Listening on **4001**, PID 9820. Never touched by this work. The simulator process has no socket to 4001/4002/7496/7497. |
| Start script | `F:\pk-pkj025-evidence\run-sim.ps1` (outside the repo) |
| Strategy selection | PKJ-025 active (`strategy_selection`) |

### B4. Database

Postgres 16 on this laptop (`localhost:5432` for psql here; the app connects to `192.168.2.17:5432`, which is this machine's LAN address). Database **`trading_signals`**, user `pk`, schema `public`. Hibernate `ddl-auto=update`; there is no Flyway or Liquibase. The password is not documented here. Non-interactive `psql -h localhost -U pk -d trading_signals -w` works from this laptop (how it authenticates: **NEEDS VERIFICATION**). Never open `application-local.properties`, `.env`, `pin.txt`, `session_secret.txt` or `settings.json`.

| Table (public) | Columns |
|---|---|
| `strategy_signal` | id, benchmark_rising, close_price, created_at, idempotency_key (unique), origin, reason, rsi, signal_date, signal_type, sma_exit, sma_trend, status, strategy_id, symbol |
| `strategy_order` | id, created_at, execute_on, execution_source, fill_price, filled_at, idempotency_key (unique), origin, position_id, quantity, route_decision, side, signal_date, signal_id, status, strategy_id, symbol, updated_at |
| `strategy_position` | id, commission, created_at, entry_date, entry_order_id, entry_price, entry_signal_date, exit_date, exit_order_id, exit_price, exit_reason, exit_signal_date, last_close, last_mark_date, quantity, realized_pnl, status, strategy_id, symbol, updated_at |
| `strategy_run_state` | strategy_id (key), benchmark_status, evaluated_symbols, last_evaluated_session, last_message, last_run_at, last_status, missing_candles |
| `strategy_selection` | id (singleton 1), active_strategy_id, changed_at, changed_by, previous_strategy_id |
| `strategy_benchmark_session` | id, benchmark_close, benchmark_symbol, blocked_setups, blocked_symbols, lookback_sessions, origin, passed, session_date, sma, sma_length, sma_lookback, status, strategy_active, strategy_id, updated_at; unique (strategy_id, session_date) |
| `strategy_blocked_setup` | id, close_price, created_at, origin, reason, rsi, session_date, sma_trend, strategy_id, symbol; unique (strategy_id, session_date, symbol) |
| `daily_candle` | id, close, created_at, date, high, low, open, source, symbol, volume; unique (symbol, date). 110,141 rows: source `IBKR` 40,256 and `YF-GB61` 69,885 |
| `paper_execution_records` (intraday) | existing columns plus, since f2ad167, nullable `exit_price`, `exit_price_source`, `transaction_costs`, `realized_pnl` |

### B5. Backups and rollback

| What | Where |
|---|---|
| Rollback runbook | `F:\pk-pkj025-evidence\ROLLBACK.md` (every deploy since the first, newest last) |
| Jar and config backups | `F:\pk-pkj025-evidence\backup-20261208-0147` (original jar 474938A1..., config, frontend-dist), `-0757` (original jar + frontend-dist), `-0837` (jar 0938C61A...), `-0905` (jar D6223C08...), `-1230` (jar 987B55A1..., config, run-sim.ps1), `-1245` (jar 987B55A1..., run-sim.ps1 before the scan-on-startup change) |
| DB schemas | `gb60_backup.daily_candle_split` (1,506 rows; pre-split-fix candles), `gb61_backup.etf_inserted_ids` (69,885) and `etf_rowcounts_before`, `gb64_backup` (7 strategy tables as of the 136-trade state) |
| Replay snapshots (each = 7 strategy tables) | `pkj025_snap_136_presplitfix`, `pkj025_snap_141_orig_currentdata`, `pkj025_snap_138_orig`, `pkj025_snap_u3_initial` (equals public now) |
| Scripts | `F:\pk-pkj025-evidence\gb64\` : backup.sql, restore.sql, checksums.sql, business_md5.sql, reset_pkj025.sql, universe-original.txt, universe-original-asof-reference.txt, universe-u3.txt, checksum outputs |
| ETF load rollback | `F:\pk-pkj025-evidence\etf\rollback_etfs.sql` (deletes exactly the 69,885 inserted ids, only if still tagged YF-GB61) |
| Split fix rollback | `F:\pk-pkj025-evidence\fixes\db\rollback.sql` |
| Dropped on 2026-12-08 (approved) | test schemas `gb64_rbtest`, `pkj025_fixtest` (pre-drop table counts in `gb64\predrop-rowcounts.txt`) |

## C. Strategies

### C1. PKJ-025 (code: `com.tradingbot.strategy.pkj025`, doc: `docs/strategies/PKJ-025.md`)

Daily bars only, completed candles only, no look-ahead. Signals are evaluated after the close; orders fill at the **next session open** in the simulator.

| Rule | Value (from `Pkj025Properties` / `Pkj025DailyService`) |
|---|---|
| Entry (session S close) | close > SMA(200) **and** RSI(2) < 15 (Wilder, Pine `ta.rsi` seeding) **and** benchmark SPY SMA(50) > its own value 10 sessions earlier |
| Exit | close > SMA(5) (sell at next open), or 10 sessions held (`CLOSE_ABOVE_SMA5`, `MAX_HOLD`) |
| Execution | next session open; buy price = open + $0.02, sell price = open - $0.02 |
| Sizing | qty = min( floor(equity x 10% / buy price), floor(cash / (price x (1 + 0.04%))) ); equity is cash plus open positions marked at their last close; a new position is valued at its fill price until that day's close (no same-day close look-ahead) |
| Limits | 10 open positions, one position per symbol, candidates ordered by lowest RSI then symbol; blocked orders get status BLOCKED |
| Initial equity | $100,000 (simulator account) |
| Min history | 210 bars |
| Costs (simulator) | commission 0.04% of notional per side **plus** $0.02/share slippage per side |
| Costs (Pine file) | `docs/strategies/pine/PKR_PKJ025_Daily_Swing.pine` v2 uses 0.06% per side (0.04% commission + 0.02% slippage as a percent), slippage 0. The two models differ slightly; the journal measured PF 1.144 vs 1.138 on the same trades |
| Excluded symbols | 40 energy names (XLE, XOP, OIH, ... see `Pkj025Properties.excludedSymbols`) |
| Scheduler | cron `0 30 6,17 * * MON-SAT` America/New_York plus a startup catch-up (`recoverOnStartup`) |
| Replay | `POST /api/strategies/PKJ-025/replay?from=&to=` only when `strategy.pkj025.replay-enabled=true`; max 400 sessions; must start after the last evaluated session |

**Universe now active in the simulator (U3, 14 index and sector ETFs, XLE excluded):**
`SPY, QQQ, IWM, DIA, XLK, XLF, XLV, XLY, XLP, XLI, XLB, XLU, XLRE, XLC`.
It is passed by `run-sim.ps1` as `--strategy.pkj025.universe=...` from `gb64\universe-u3.txt`. The property default is an empty list, meaning auto: every symbol with at least 210 candles, minus the excluded list. All other parameters are unchanged from the original integration.

### C2. Current simulator results and replay snapshots

All runs replay 2026-06-01..2026-12-07 (132 sessions) on $100,000. Each is kept as a DB snapshot schema.

| Snapshot | Universe and data | Trades | PF | Realized P&L | Why it differs |
|---|---|---|---|---|---|
| `pkj025_snap_136_presplitfix` (= `gb64_backup`) | auto universe, candles before the split fix, old same-day sizing | 136 | 1.14 | $4,718.60 | CRWD (4:1), KLAC (10:1) and MNST (2:1) pre-split rows were never back-adjusted, so those names barely traded; 17 trades were 1-2 shares off from sizing with the same-day close |
| `pkj025_snap_138_orig` | auto universe as of the reference data (IWM inert: only 251 stale rows), split-fixed candles, entry-time sizing | **138** | **1.22** | **$7,373.34** | Matches the independent reference (0 trade differences) |
| `pkj025_snap_141_orig_currentdata` | auto universe with today's data | 141 | 1.20 | $6,598.17 | The ETF load gave IWM current candles; IWM trades take slots and displace others (net +3 trades) |
| `pkj025_snap_u3_initial` (**active**) | U3, 14 ETFs | **81** | **1.17** | **$744.22** | Independent engine: 81/81 trades, $744.20, PF 1.169. Max closed-trade drawdown 2.39%. 13 symbols traded (XLC none). Last entry 2026-10-15 |

Replays are idempotent: a repeat is rejected ("must start after the last evaluated session"), and a reset plus re-run gave identical row checksums (`gb64\business_md5.sql`), with no duplicate signal/order keys or (symbol, entry_date) positions.

### C3. Long-run reference (GB-61, `F:\pk-pkj025-evidence\ETF_VALIDATION.md`, independent Python engine, not the Java code)

| U3, 2007-2026 | Trades | PF | Win % | Max DD | CAGR | Exposure |
|---|---|---|---|---|---|---|
| DB candles | 2,413 | 1.35 | 64.4 | 12.5% | 2.11% | 17.3% |
| yfinance | 2,414 | 1.35 | 64.4 | 12.5% | 2.11% | 17.3% |

Sub-periods (DB): 2007-2012 PF 1.15, 2013-2019 PF 1.22, 2020-2026 PF 1.54. The backup universe U2 (48 sector-capped S&P 100 names) had PF 1.11 and max DD 20.4%.
The simulator window (about 5 months) is not comparable: PF 1.17 on 81 trades is within the range the long run shows (2026 alone: 149 trades, PF 1.25).

### C4. Known limitations of PKJ-025 / U3

| Limitation | Detail |
|---|---|
| Low exposure | About 17% on average; 14 correlated ETFs fill the 10 slots rarely (158 skipped signals in 20 years) |
| Profit concentrated in VIX 20-30 | PF 2.63 there (+$40.9k of +$51.5k); PF only 1.04 when VIX < 20. VIX series is yfinance `^VIX`, not in the DB |
| Weak years | 2007 PF 0.49, 2012 0.58, 2018 0.32, 2022 0.50 |
| SPY filter blocking | SPY SMA50 has not been rising since 2026-10-26 (last pass 2026-10-23). Every session since fails, so there are 0 entries, 0 open positions, and 29 blocked setups. The strategy is "OK_ENTRIES_BLOCKED" |
| Not a proof | About 2,400 overlapping trades in highly correlated instruments; the window was already seen in earlier research |
| Costs | Simulator and Pine cost models differ (see C1) |
| Simulator only | No broker route: `DailyOrderRouter` simulates fills |

### C5. Intraday engine and strategy gating

Existing pipeline (5m live bars, scanner, ranking, paper execution) is unchanged. Gate:
`LiveTraderAutoExecutionHook.maybeExecute` returns early (line 60) when `!strategySelectionService.isIntradayActive()`, before the auto-execution and PAPER_RESEARCH checks. With PKJ-025 active, new intraday auto-paper entries are therefore paused. `StrategySelectionService` stores the choice in `strategy_selection`; a fresh database defaults to `INTRADAY_SIGNAL_ENGINE` (`strategy.selection.default`).
Intraday positions live in `paper_execution_records`. Dollar P&L fields were added in f2ad167 (see G5).

## D. The seven tabs

The mobile app (Flutter, `pk-live-trader-mobile`, Riverpod + Dio; default backend 100.82.103.68:8180 from `app_config.dart`) has these `AppShellTab`s at da5e6b4: Intraday, Swing, Positions, PnL, Monitor, Scanner, Strategy. The Angular dashboard has its own `/strategy` route (`StrategyConsoleComponent`) but is not the 7-tab app. Behaviour below is from the Phase A/B audit (`docs/strategies/research/TABS_AUDIT.md`) plus the endpoints in the code. The Mac is closed, so the Flutter code was read from git (`origin/feature/pkj025-mobile`); on-device behaviour at da5e6b4 was not re-tested here (**NEEDS VERIFICATION**).

| Tab | Behaviour | Main endpoints | Effect of strategy selection |
|---|---|---|---|
| Intraday | The existing live terminal: top opportunities, runtime controls, paper execution status. Shows an "entries paused" banner when PKJ-025 is active. | `/api/mobile/dashboard`, `/api/quotes`, `/api/paper-execution/mode` and `/status`, `/api/live-trader/runtime`, `/api/live-trader/snapshot` | Banner only; engine keeps scanning if scanning is on, but auto-paper entries are paused |
| Swing | `SwingTabHost`: with PKJ-025 active it shows the PKJ-025 workspace (1D header, SPY filter state, signals, pending next-open orders, open positions, trade history, performance) with a toggle to the legacy swing scanner. With intraday active it shows the legacy BEST/LONGS/SHORTS/PORTFOLIO view. | `/api/strategies/PKJ-025/dashboard`, `/trades?limit=all`, `/benchmark-history`, `/blocked-setups`; legacy `/api/swing/longs`, `/shorts`, `/portfolio` | Switches the workspace |
| Positions | Open positions across strategies with strategy badges and filter chips (All / Intraday / PKJ-025). PKJ-025 rows are read-only (exit buttons only for intraday). | `/api/portfolio/positions?strategy=ALL\|INTRADAY_SIGNAL_ENGINE\|PKJ-025`, `/api/mobile/dashboard`, `/api/positions/{id}/exit-*` (intraday only) | Both strategies are always listed; the active one is flagged |
| PnL | Combined dollars on top (sum of dollars that exist, with per-strategy bases and `dollarCoverage`), then the old section relabelled "LIVE P&L . INTRADAY". | `/api/portfolio/pnl`, `/api/paper-execution/analytics`, `/api/mobile/dashboard` | Active flag changes; totals do not |
| Monitor | Health panel on top (strategy status, SPY filter, candle freshness, platform sim-only, broker status), then the existing monitor. | `/api/strategies/health`, `/api/broker/status`, `/api/system/trading-readiness`, `/api/scanner/missed-opportunities` and others | Shows both strategies; the inactive one shows PAUSED/not active |
| Scanner | Scanner V2 results with attribution chips when PKJ-025 has a signal, pending order or open position on a symbol. It talks to a separate FastAPI Scanner V2 server, not the Java backend. | Scanner V2 server `http://100.82.103.68:8765` (`/api/session`, `/api/status`, `/api/scan`, `/api/settings`) | Overlay only |
| Strategy | Selector and dashboard; switching refreshes the other tabs. | `GET /api/strategies`, `GET`/`POST /api/strategies/active`, `GET /api/strategies/{id}/dashboard` | This is where the active strategy is chosen |

Backend endpoints for the shared model: `StrategyController` (`/api/strategies`, `/active`, `/{id}/dashboard`, `/{id}/run`, `/{id}/replay`, `/{id}/evidence`, `/{id}/benchmark-history`, `/{id}/blocked-setups`), `StrategyInsightsController` (`/health`, `/{id}/trades?limit=all|N&offset=`), `PortfolioController` (`/api/portfolio/positions`, `/pnl`), `LiveTraderController` (`/api/live-trader/...`), `PaperExecutionController` (`/api/paper-execution/...`). `benchmark-history` and `blocked-setups` return 400 for any id other than PKJ-025.

## E. Runtime and operational configuration

`run-sim.ps1` starts the jar with these overrides: `--ibkr.host=127.0.0.1 --ibkr.port=1 --ibkr.paper-port=2 --ibkr.live-port=3 --ibkr.paper-gateway-port=5 --ibkr.live-gateway-port=6` (closed ports), `--paper-execution.simulated-fills-only=true`, `--runtime.execution-mode=MANUAL_ASSIST`, `--live-trader.execution-mode=MANUAL_ASSIST`, `--live-trader.auto-paper-enabled=false`, `--live-trader.live-execution-enabled=false`, `--paper-execution.research.enabled=false`, plus `--strategy.pkj025.universe=<U3 list>` and `--live-trader.scanning-on-startup=true`. Environment: profile `evolution`, `SPRING_CONFIG_IMPORT` pointing to an existing local properties file (its contents were never opened).

| Setting | Intended | Verified state at ~12:57 ET |
|---|---|---|
| Scanning | ON at startup | **OFF** (see section 0, item 1) |
| Execution mode | OFF | OFF |
| Auto-execution | OFF | false |
| Live trading | OFF | `live-execution-enabled=false` in the start arguments |
| Telegram / kill switch | off | false / false |
| Active strategy | PKJ-025 | PKJ-025 |
| Intraday entries | paused | `INTRADAY_SIGNAL_ENGINE` status PAUSED ("Auto-paper entries paused: PKJ-025 is the active strategy") |
| Connections | Postgres only | Backend's outbound sockets: Postgres (5 connections); 0 to IB ports; broker DISCONNECTED on the blocked port 2 |
| Orders | none | `paper_execution_records` still has 1 old record (id 1); no order lines in the log |

`RuntimeBootstrap.onReady` runs `executionControl.disable()` and applies scanning=false, execution OFF, auto-execution false at every start by design ("a fresh process never enables paper or auto execution"). `PUT /api/live-trader/runtime/scanning` is the only call that turns scanning on at runtime; it touches nothing else and is rejected while the kill switch is on. The runtime state is in memory only.

Intraday realized P&L, `runtime`-level state and scanning are the only things held in memory; strategy selection and all strategy_* data are in Postgres.

## F. Git history

| Commit | Repo / branch | Parent(s) | What | Push status (2026-12-08) |
|---|---|---|---|---|
| 55dea45 | PKtradingIBKR `develop` head | de25876 | "Fail closed before every broker order..." - base of all this work | on origin/develop |
| **3a5c655** | PKtradingIBKR, `feature/pkj025-daily-swing` (also an ancestor of `fix/pkj025-reconciliation`) | 55dea45 | "feat: integrate PKJ-025 daily swing strategy" (07:53). It is a **backend** commit (not Flutter, not a separate repo) | pushed (ancestor of the branch head) |
| c7edee6 | same branch | 3a5c655 | Strategy-aware read-only positions, P&L, health, trade-history endpoints (Phase B) | pushed |
| ae7d050 | local branch `fix/pkj025-reconciliation` (`F:\pk-pkj025-fixes`) | 3a5c655 | Reconciliation fixes: entry-time sizing, benchmark session and blocked-setup logging | not pushed as a branch; contained in the pushed branch via ad4a2ed |
| **ad4a2ed** | `feature/pkj025-daily-swing` | c7edee6, ae7d050 | Merge of fix/pkj025-reconciliation into the feature branch | pushed |
| 729fdad | same branch | ad4a2ed | Docs: reconciliation findings, split/sizing fixes, benchmark logging, universe proposal, tab audit | pushed |
| f2ad167 | same branch | 729fdad | Intraday exit price, transaction costs and realized dollar P&L columns | pushed |
| 5a1df23 | same branch | f2ad167 | Docs: replay results and U3 switch | pushed |
| 554a546 | same branch | 5a1df23 | `live-trader.scanning-on-startup` (scanner only, default false) + 2 tests | pushed (remote head). Does not achieve its goal on its own: see section 0 |
| 9bb6e90 | PKtradingIBKR, `feature/pkj025-mobile` | 55dea45 | Flutter: add Strategy tab for PKJ-025 | contained in pushed branch |
| **da5e6b4** | PKtradingIBKR, `feature/pkj025-mobile` (Flutter code under `pk-live-trader-mobile/`) | 9bb6e90 | Flutter: make all tabs strategy-aware for PKJ-025 (22 files, +1,617/-165 vs 9bb6e90) | pushed (remote head). It does not contain 3a5c655; the two feature branches are siblings off develop 55dea45 |

**Discrepancy: "4ad2ed".** There is no commit 4ad2ed in this repository (`git cat-file` fails). The merge commit is **ad4a2ed** (the digits were transposed). The only commit with that role is ad4a2ed above.
Flutter and backend share one GitHub repository; the Flutter work is on a separate branch, and the Mac clone path above is only the working directory used for it (**NEEDS VERIFICATION** of its remote).
Nothing has been merged into `develop` or `main`. The two feature branches are still unmerged siblings.

## G. Outstanding items and limitations

### G1. Research candidates (from `docs/strategies/STRATEGY_DISCOVERY_JOURNAL.md`; repo copy 904 lines, box mirror `/workspace/pk_strategy_journal/JOURNAL.md` 924 lines)

| Code | Journal id | What | Journal status |
|---|---|---|---|
| R1 | PKJ-034 | Monthly sector ETF rotation: top 2 of 9 SPDR sectors by 63-day return while SPY > SMA200, else cash | Passed holdouts (Python); not yet TradingView or paper tested. Holdout A PF 1.92 (170 trades), B 1.51 (224), dev PF 1.98 on only 30 trades; monthly correlation 0.37 with PKJ-025; "strongest ETF candidate; small dev sample" |
| T1 | PKJ-036 | 6-month time-series momentum per ETF | Passed holdouts (Python); few trades, long holds; not yet TV/paper tested |
| T2 | PKJ-035 | Dual momentum SPY/QQQ/IWM/EFA with an IEF fallback, top 2, 126-day | Passed holdouts (Python); very small dev sample (16 trades); 2022 hurt the bond fallback; correlation 0.40; not yet TV/paper tested |
| R2 | PKJ-037 | Monthly stock RS rotation, top 5 of 17 stocks by 126-day return, SPY filter | Passed (Python) **with a survivorship caveat**: the 17 symbols were picked in 2026 (holdout A PF 7.07 is inflated); B (15 unseen stocks) PF 1.64, seen validation 1.23; overlaps PKJ-026; treat as a variant, not a new edge |
| O1, S1 | PKJ-038, PKJ-039 | Weekly reversal; turn of the month | Watch |
| H2, M1, P1-P3, V1, H1 | PKJ-040, PKJ-041 | | Rejected |
| PKJ-026 | RS rotation (N4) | | Passed screening; TV check inconclusive; needs a portfolio-level paper test |

None of R1, T2, R2 has been independently validated beyond the Python holdouts, and none is integrated. The independent-validation and valid-historical-universe work for them has not been started; status as of this writing is "not started" (**NEEDS VERIFICATION** against any work after this document). Recommended order from PK: R1, T2, R2 (survivorship), then new families. Standards are in the PK instruction summary in section A.

### G2. Universe and data quality

| Item | Detail |
|---|---|
| ETF data source | 69,885 rows loaded from **public yfinance** (`auto_adjust=False`, split-adjusted, not dividend-adjusted), tagged `source='YF-GB61'`, because IB Gateway was unavailable. Insert-only; SPY, QQQ and IWM were back-filled before 2024-12/2025-05. Rollback script and id list exist (B5). No second independent price source was reachable, so the 11 newly loaded ETFs rest on yfinance alone plus checks (DB vs yfinance 0.0000%; IBKR/YF overlap median deviation 0.000-0.004%, max 1.13%). Reload from IBKR when the gateway is available is an open decision. |
| Volume | YF-GB61 volume is consolidated; IBKR rows of the same symbols are about 0.5-0.65x. PKJ-025 does not use volume. |
| Checks re-run 2026-12-08 | 0 duplicate (symbol, date); 0 missing sessions; all 14 current to 2026-12-07; 0 bad OHLC rows; split dates continuous (IWM 2005-06-09, XLF 2016-09-19, XLK/XLY/XLB/XLU 2025-12-05); IBKR/YF seams consistent; 143 daily moves above 8% (genuine market days) |
| Stale symbols in the old auto universe | 96 of 136 symbols had no candle after 2026-05-29 (before U3 only 40 were current); stock candles are not refreshed. U3 symbols are all current. |
| HON | Excluded. DB rows (251, IBKR, 2025-05-30..2026-05-29) are on the old share basis; DB = 0.9535 x yfinance (Solstice spin-off adjusted, not the Aerospace spin-off with a 1-for-2 reverse split on 2026-06-29). Not modified; reload needed. Report: `F:\pk-pkj025-evidence\HON_CHECK.md`. CBRS has one day 0.5% off. |
| Splits fixed in `daily_candle` | CRWD 4:1, KLAC 10:1, MNST 2:1 (753 rows; backup `gb60_backup`; `fixes\db\rollback.sql`). Re-scan after any future hydration (`fixes\split_scan.py`). |
| Survivorship | U3 nearly free of it; the old auto/hindsight universe and U1/U2 are not. |

### G3. Strategy-level caveats
See C4 (SPY filter blocking since 2026-10-26, low exposure, VIX concentration).

### G4. Tests and repo hygiene

| Item | Detail |
|---|---|
| Inherited test failures | 3, all in `com.tradingbot.swing.daily.trend`: `DailyTrendPersistenceServicePartialTest` (2: `shortHistory_persistsRegimeWithWarning_only`, `benchmarkUnavailable_doesNotWriteScoreOrRsRows`) and `DailyTrendComputationEngineBenchmarkTest.load`. They existed before this work. Last full run (H2 only): 402 tests, 3 failures. |
| 49 mode-only files | Shell scripts with 0 content change, left unstaged; do not commit them. |
| Angular build | 9 template warnings pre-existing; no spec tests. |
| Flutter tests | 91 passing at 9bb6e90 + local changes (Phase B run); at da5e6b4 not re-run here: **NEEDS VERIFICATION**. |
| Untracked/unstaged | none other than the 49 files, plus this document (untracked). |

### G5. Intraday dollar P&L limits
`paper_execution_records` had no exit price before f2ad167. Since then, closes through `markClose` record `exit_price`, `exit_price_source` (BROKER_FILL, LAST_PRICE, MANUAL), `transaction_costs` (0.04% per side plus optional per-share, `paper-execution.costs.*`) and `realized_pnl`, only when fill price, exit price and quantity exist. The one historical closed record (id 1, fill 324.2691, qty 1, realizedR 0.0635) has no exit price and is **not reconstructable**; `/api/portfolio/pnl` shows `dollarCoverage` 0/1 for intraday. The existing `realizedR` is computed as (exit - fill) / fill, a percent return, not a true R multiple; it was left unchanged. History is limited to the latest 2000 records. Combined P&L adds only dollars that exist; equity bases of the two strategies are different and are not summed.

### G6. Operational caveats

| Item | Detail |
|---|---|
| Scanning reset | Section 0, item 1. |
| `run-sim.ps1` not versioned | Section 0, item 2. Its parameters: `-Replay`, `-NoScheduler`, `-ScanOnStartup <bool>` (default true), `-UniverseFile <file>` (default `gb64\universe-u3.txt`; empty string = auto universe). |
| Credential exposure | `docs/SESSION_HANDOFF.md` on `develop` (identical on this branch) contains a credential reported as exposed (4 lines match credential keywords). Rotation of that credential is advised. The value must not be copied anywhere. The nature of the secret: **NEEDS VERIFICATION** by PK. |
| Selection audit | `strategy_selection.changed_by` currently shows `grokbot-stepC-verify` (a verification switch on 2026-12-08), not a person. |
| Frontend | Angular on :4300 was last rebuilt before GB-60; not rebuilt for later backend changes (none needed). |
| Scheduler | PKJ-025 scheduler is enabled (06:30 and 17:30 ET, Mon-Sat) and also runs a catch-up at startup. |

## H. How to continue

### H1. Start the simulator
```
powershell -NoProfile -ExecutionPolicy Bypass -File F:\pk-pkj025-evidence\run-sim.ps1
# options: -Replay  -NoScheduler  -ScanOnStartup $false  -UniverseFile "<path to comma list, or empty for auto>"
```
Stop first (only the backend on :8180): `Stop-Process -Id (Get-NetTCPConnection -LocalPort 8180 -State Listen).OwningProcess`. Do not stop :4001 (IB Gateway) or :4300 unless needed. Build: `mvn -o -q package -DskipTests` with `JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot` and `C:\tools\apache-maven-3.9.9\bin\mvn.cmd` (not on PATH); Angular via `build-production.ps1` or `npx ng build --configuration=evolution` in `frontend`.
After starting, wait for `ApplicationReadyEvent` (about 45 s; the runtime endpoint answers earlier) before judging the runtime flags.

### H2. Health
```
GET http://127.0.0.1:8180/api/live-trader/runtime
GET /api/strategies/active          GET /api/strategies/health
GET /api/strategies/PKJ-025/evidence   GET /api/strategies/PKJ-025/dashboard
GET /api/portfolio/positions        GET /api/portfolio/pnl
GET /api/strategies/PKJ-025/trades?limit=all
```
Checks: PKJ-025 active; 14/14 universe candles current; no connection from the backend to 4001/4002/7496/7497 (`Get-NetTCPConnection -OwningProcess <pid>`); `paper_execution_records` count unchanged.

### H3. Tests (H2 in-memory only)
```
Remove-Item Env:SPRING_CONFIG_IMPORT, Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
cd F:\pk-pkj025; mvn -o test        # expect 402 tests, only the 3 known failures
```
`src/test/resources/application.properties` uses `jdbc:h2:mem` with `create-drop`. **Never** run the full suite with the production datasource or `SPRING_CONFIG_IMPORT` set. PKJ-025 fixtures are in `src/test/resources/pkj025/`.

### H4. Switch strategies
```
POST /api/strategies/active   {"strategyId":"INTRADAY_SIGNAL_ENGINE"|"PKJ-025","changedBy":"<who>"}
```
The switch listener cancels pending PKJ-025 entries (log: "cancelled 0 pending entries"). Selection persists in `strategy_selection`.

### H5. Journal
Read `docs/strategies/STRATEGY_DISCOVERY_JOURNAL.md` (index at line 14; PKJ-025 entry ~268; Phase 3 candidates PKJ-034..041 from line 430; reconciliation and replay entries near the end). Update it for every experiment, including rejected ones; mirror to the box journal (summary only, never source or data).

### H6. Restore a previous version
1. Stop the backend on :8180.
2. Jar: copy the wanted `backup-<timestamp>\pktradingIBKR-1.0.0-SNAPSHOT.jar` over `F:\pk-windows-production\target\`, then verify the sha256 against `ROLLBACK.md`.
3. Data: `psql -h localhost -U pk -d trading_signals -v snap=<snapshot schema> -v dst=public -f F:\pk-pkj025-evidence\gb64\restore.sql` (one transaction; replaces the 7 strategy tables). Verify with `psql -v s=public -f gb64\checksums.sql` against `gb64\checksums-*.txt`.
4. Start with `run-sim.ps1` (`-UniverseFile ""` returns to the auto universe).
Candle changes: `fixes\db\rollback.sql` (split fix) and `etf\rollback_etfs.sql` (ETF load). Strategy tables are additive; do not drop them.

## What we did today (2026-12-08)

All times are laptop-local (America/Toronto, ET). Sources: git log (Windows `F:\pk-pkj025` and the Mac), `F:\pk-pkj025-evidence\FOLDER_AUDIT_2026-12-08.md` and `ROLLBACK.md`.
Items that could only be checked from the chat are marked **unverified**.

```mermaid
flowchart LR
  A[Morning<br/>07:51-09:05<br/>PKJ-025 integration<br/>+ intraday P&L f2ad167] --> B[12:30-13:00<br/>Replay 138 trades<br/>U3 14-ETF universe<br/>scanning-on-startup 554a546]
  B --> C[~14:38-15:00<br/>Folder / handoff audit<br/>scanning fix 0592ef7]
  C --> D[15:20-15:45<br/>DB password rotated<br/>plaintext removed<br/>mobile branch merged<br/>Mac Flutter WIP backed up]
  D --> E[~16:00<br/>R1 vs SPY200<br/>PKJ-042]
  E --> F[~17:00-18:30<br/>Stock-300 phase 1-2<br/>TradingView reconciliation<br/>1D-only checks]
  F --> G[~18:35-19:05<br/>Phase 3 robustness<br/>Strategy discovery<br/>PKJ-043..046]
  G --> H[~19:05-19:20<br/>S&P 100 validation<br/>PKJ-047/048]
  H --> I[19:29<br/>This handoff update]
```

| Time (ET) | Work | Result | Status |
|---|---|---|---|
| 07:51 | PKJ-025 strategy tab in Flutter (`9bb6e90`) | Strategy tab added | done, pushed |
| 07:53 | PKJ-025 daily swing integration in the backend (`3a5c655`) | PKJ-025 selectable and running in the simulator | done, pushed |
| 08:53 | Flutter: all tabs strategy-aware (`da5e6b4`) | 7 tabs react to the active strategy | done, pushed |
| 08:54-08:55 | Portfolio endpoints (`c7edee6`), reconciliation fixes (`ae7d050`, merge `ad4a2ed`), docs (`729fdad`) | Entry-time sizing, benchmark session and blocked-setup logging | done, pushed |
| 09:04 | **f2ad167** intraday exit price, transaction costs, realized dollar P&L | Pushed to `origin/feature/pkj025-daily-swing` (confirmed by the folder audit) | done, deployed 09:05 (ROLLBACK.md) |
| 12:30-12:40 | GB-64: simulator replay (138 trades, PF 1.22) and the U3 14-ETF universe switch (`5a1df23`) | U3 active in the simulator | done |
| 12:47-~13:00 | GB-65: `live-trader.scanning-on-startup` (`554a546`) | not enough on its own: GB-66 fixed the reset |
| ~13:00 | **Scanning turned off after a restart** | A startup step in `RuntimeBootstrap.onReady()` reset scanning to OFF | root cause found |
| 14:38-14:54 | GB-66: scanning survives startup (`0592ef7`) | Scanning stays ON after restarts (verified at +30s, +2m, +5m) | done, pushed (GB-67) |
| ~15:00 | **Project-folder and handoff audit** (`F:\pk-pkj025-evidence\FOLDER_AUDIT_2026-12-08.md`) | Canonical working copy: **`F:\pk-pkj025`**, branch `feature/pkj025-daily-swing`. Don't develop in `F:\pktradingIBKR` (May code) | done |
| 15:20-15:45 | **DB credential exposure and rotation** (GB-67) | Postgres role `pk` password rotated (never printed). New value only in the gitignored `application-local.properties` | done |
| 15:28 | **Plaintext passwords removed** from handoff and setup guides (`3f69dc8`) | Replaced by a pointer | done, pushed (old value still in git history, no longer works) |
| 15:28 | **Mac: 22 uncommitted Flutter files backed up** | Backup branch `backup/mac-flutter-wip-2026-12-08` (`4d5aba8`, not for merge) and folder `~/pk-backups/mac-flutter-wip-20261208-1530` on the Mac | done (backup) |
| 15:28 | `feature/pkj025-mobile` merged into `feature/pkj025-daily-swing` (`c98b6cc`) | Backend, Angular, Flutter, docs and journal on one branch | done, pushed |
| 15:29 | Handoff updated and committed (`6aba699`) | This file's current committed version | done, pushed |
| ~16:00 | R1 vs SPY200 (journal PKJ-042) | Simple SPY 200-day trend preferred over R1 rotation | research done, **journal entry uncommitted** |
| ~17:00-18:30 | Stock-300 validation, phases 1-2; **TradingView reconciliation**; **1D-only checks** | See "Strategy research: status" below | done |
| ~18:30 | **TradingView account-window issue** | The checks ran in the incognito window (old **krpsreddy** account), which was closed without saving. The normal window (**kpreddy554**) still has PKJ-025 saved, and SPY Trend ADJ runs unsaved on SPY daily with the end date off | resolved (from the parent chat; not re-checked) |
| ~18:35-19:05 | Phase 3 robustness; strategy discovery (PKJ-043 to PKJ-046) | See below | done, uncommitted |
| ~19:05-19:20 | S&P 100 validation of MB2, PKJ-025 and SPY Trend A (PKJ-047/048) | All three FAIL | done, uncommitted |

## Strategy research: status as of 2026-12-08 (~19:30 ET)

**Research only.** No production, scanner, validated-strategy or Pine changes. No orders. IB Gateway untouched.

### R1. Timeline of the research

```mermaid
flowchart TD
  P1[Stock-300 phase 1<br/>data coverage, 300-stock universe] --> P2[Phase 2<br/>portfolio: scanner baseline vs PKJ-025<br/>vs SPY Trend A/B]
  P1 --> TV[TradingView reconciliation<br/>15 stocks, 1D]
  P2 --> R1[R1 vs SPY200<br/>PKJ-042]
  P2 --> P3[Phase 3 robustness<br/>survivorship, costs, 10-slot]
  P3 --> SD[Strategy discovery<br/>4 families, PKJ-043..046]
  SD --> SP[S&P 100 validation<br/>MB2, PKJ-025, SPY Trend A<br/>PKJ-047/048]
  SP --> D{Next decision:<br/>new family / paper overlay /<br/>paid data / commit}
```

### R2. Common setup

| Item | Setting |
|---|---|
| Candles | **Daily (1D) only**, verified for the data files, Pine scripts and engines |
| Execution | Signal at the daily close, fill at the **next trading day's open** |
| Data | Existing Yahoo daily files `F:\pk-research\data_long\px` (2000-01-03 to 2026-11-27); no downloads |
| Portfolio | $100,000, max 10 positions, 10% each, daily mark-to-market |
| Costs | Base 0.06%/side; stress 0.10%/side + 0.05% slippage; S&P 100 phase: IBKR Tiered + 5 bp slippage (stress 3x + 15 bp) |

### R3. TradingView reconciliation (15 stocks, 1D, ADJ off, 2001-01-02 to 2026-11-27)

| Rules | Trade counts identical | Notes |
|---|---|---|
| PKJ-025 Daily Swing | **13 of 15** | VZ and CMCSA off by one trade; max PF gap 0.045 |
| SPY Trend A (stock's own SMA200) | **15 of 15** | max PF gap 0.017 |
| SPY Trend B (plus SPY regime gate) | **15 of 15** | SPY Trend A/B together: **30 of 30** |

- The validated SPY200 ADJ Pine script trades SPY only. The stock variants used an unsaved research copy.
- File: `F:\pk-research\stock300_validation\RECON_TV_RESULTS.md`.

### R4. Phase 1 and 2 (300-stock universe, 2001-2026)

OOS 2016-2026, base 0.06%/side:

| Strategy | CAGR | Max DD | PF |
|---|---|---|---|
| Scanner baseline (pattern replay) | 11.4% | 41% | 1.35 |
| PKJ-025 | 11.3% | 24% | 1.24 |
| SPY Trend A | 8.5% | 15% | 2.54 |
| SPY Trend B (SPY gate) | 6.4% | 14% | 1.97 |
| SPY total return | 14.3% | 34% | – |

- No strategy beat holding SPY on return. The benefit is much smaller drawdowns.
- PKJ-025 falls to 2.4% a year at stress costs.

### R5. Phase 3 robustness

| Strategy | Decision |
|---|---|
| SPY Trend A as a 10-position stock picker | **FAIL**: drawdown like the market; no better than random 10 stocks |
| SPY Trend A **1/N** (each stock held or cash) | **MORE VALIDATION REQUIRED**: risk-reduction overlay only (DD 15-20% vs 34-55% for SPY) |
| PKJ-025 at realistic execution | **FAIL**: thin edge; fails with ATR-scaled slippage or a one-day delay |

### R6. R1 vs SPY200 (PKJ-042)

- R1 sector rotation vs simple SPY 200-day trend: same CAGR, but R1 has higher volatility and 6x the turnover.
- **Simple SPY trend preferred.** R1 stays a research candidate.

### R7. Strategy discovery (PKJ-043 to PKJ-046), 300 stocks, dev 2001-10 / val 2011-15 / OOS 2016-26

| Journal | Candidate | OOS CAGR | Classification |
|---|---|---|---|
| PKJ-043 | MB2 Donchian 100/50 | 15.6% | **PROMISING** (corr 0.69 with SPY200 A) |
| PKJ-043 | MB1 6-month-high + SPY filter | 14.4% | EXPERIMENTAL |
| PKJ-044 | MR1 Bollinger, MR2 RSI(14) | 11.3% / 8.0% | EXPERIMENTAL (overlaps PKJ-025) |
| PKJ-045 | SH1 stock short, SH2 SPY short | −6.1% / −4.4% | REJECTED |
| PKJ-046 | VE1 squeeze, VE2 range expansion | 7.4% / 10.9% | EXPERIMENTAL |

- No candidate passed. No independent, repeatable edge was found.

### R8. S&P 100 validation (PKJ-047/048), historical S&P 100 members, 5y primary / 3y secondary

| Strategy | 5y CAGR / DD | 3y CAGR | SPY 5y / 3y | Verdict |
|---|---|---|---|---|
| MB2 | 2.66% / 25.8% | −0.42% | 11.17% / 18.46% | **FAIL**, dropped |
| PKJ-025 | 3.91% / 22.1% | 9.68% | 11.17% / 18.46% | **FAIL** |
| SPY Trend A (random-pick median) | 8.43% / 23.8% | 15.14% | 11.17% / 18.46% | **FAIL** on top-10 concentration only; most robust to costs but trails SPY |

- Survivorship: today's S&P 100 list gives MB2 17.0% vs 2.7% on historical membership (5y).

### R9. Verdict summary per strategy

| Strategy | Current verdict | Role |
|---|---|---|
| MB2 Donchian 100/50 | FAIL (S&P 100); PROMISING in discovery on the survivor 300 | Drop; move to the next strategy family |
| PKJ-025 | FAIL at realistic costs and execution | Stays the simulator strategy; research does not support live use |
| SPY Trend A 10-slot | FAIL | Not a stock picker |
| SPY Trend A 1/N | MORE VALIDATION REQUIRED | Drawdown-control overlay; paper-trade candidate |
| R1 sector rotation | Research candidate (PKJ-042) | Behind the simple SPY trend |
| Shorts (SH1, SH2) | REJECTED | – |
| Mean reversion, volatility expansion | EXPERIMENTAL | Not independent of existing strategies |

### R10. Key data limits

| Limit | Detail |
|---|---|
| Survivorship | 482 removed S&P 500 names have no Yahoo data. The 300-stock universe was chosen from 2026 survivors |
| Historical S&P 100 file | `F:\pk-research\research\universe_compare_20261203\agent1_universe\membership_sp100.csv` (Wikipedia revision history). **Reliable from 2019-03-20**; approximate before that |
| Delisted data | No free source with full delisted daily history was found (paid: Norgate, CRSP, Sharadar) |
| Other gaps | No VIX file in `data_long`; no borrow data (shorts assumed 0.5%/yr) |
| Scanner baseline | Replays patterns only; its library was partly in-sample |

### R11. Where everything lives

| What | Path |
|---|---|
| Journal | `F:\pk-pkj025\docs\strategies\STRATEGY_DISCOVERY_JOURNAL.md` (PKJ-042 to PKJ-048 added, uncommitted) |
| Stock-300 phase 1 / 2 / TV recon | `F:\pk-research\stock300_validation\PHASE1_REPORT.md`, `PHASE2_REPORT.md`, `RECON_TV_RESULTS.md` (+ `phase2\`) |
| Stock-300 phase 3 | `F:\pk-research\stock300_validation\PHASE3_REPORT.md` (+ `phase3\`) |
| R1 vs SPY200 | `F:\pk-pine-research\phase5_r1_vs_spy\R1_VS_SPY200_REPORT.md` |
| Strategy discovery | `F:\pk-research\strategy_discovery\STRATEGY_DISCOVERY_REPORT.md`, `RULES_<family>.md` |
| S&P 100 validation | `F:\pk-research\mb2_validation\MB2_VALIDATION_REPORT.md`, `CRITERIA.md` |
| Historical S&P 100 / 500 membership | `F:\pk-research\research\universe_compare_20261203\agent1_universe\` |
| Folder audit | `F:\pk-pkj025-evidence\FOLDER_AUDIT_2026-12-08.md` |

### R12. Uncommitted and open decisions

| Item | Status |
|---|---|
| Journal entries PKJ-042 to PKJ-048 | **Uncommitted** (293 added lines, no lines removed) |
| This handoff section | **Uncommitted** after this update (committed version: 6aba699) |
| Commit approval | **Pending**: PK decides whether to commit the journal and handoff |
| Next strategy family | Open: move on from MB2 instead of re-optimizing it |
| Paid survivorship-free data | **PK's call** |
| Paper-trade SPY Trend A 1/N as a risk overlay | Open option (no rule changes, paper only) |
| TradingView | kpreddy554 keeps PKJ-025 saved; SPY Trend ADJ is unsaved |


### R13. Update 2026-12-08 (late evening): new-edge batch C1/C2/C3 - CLOSED

- Counting (frozen rules SHA256 A5044E6D...1B0474, data quality passed): C1 and C2 84 monthly cohorts each; C3 59 S&P 100 events (too few), S&P 500 side check 266.
- C1 seasonality (PKJ-059), 1y: net -3.88% vs SPY +9.52%, EW S&P 100 +13.61%; max DD -34.2%; PF 0.99. **REJECTED** 2026-12-08.
- C2 overnight/daytime (PKJ-060), 1y: net +13.94%, PF 1.36, max DD -15.3%. 3y: net +30.09% (CAGR 9.16%) vs SPY +67.34%, EW +66.58%; yearly vs EW -6.6, -20.1, +0.5 pts; beat EW in 2 of 25 rolling 12-month windows; without top 5 trades +6.2%. **REJECTED** 2026-12-08; no 5-year test.
- C3 insider clusters (PKJ-061): not tested (too few S&P 100 signals).
- Batch closed. Lesson: making money is not an edge unless it beats holding the market (SPY and EW S&P 100) after costs and realistic execution; no rescue by tuning; next focus is a genuinely independent stock-selection edge.
- Nothing approved for live trading; no production changes.
- Reports: `F:\pk-research\stage1_new_edges_signal_counts_v2\REPORT.md`, `F:\pk-research\stage2_seasonality_c1_1y\REPORT_C1_1Y.md`, `F:\pk-research\stage2_overnight_c2_1y\REPORT_C2_1Y.md`, `F:\pk-research\stage2_overnight_c2_3y\REPORT_C2_3Y.md`.
## Hard rules (PK's standing rules)

1. No live orders, ever. Never connect the backend to a live IBKR account. The simulator uses blocked ports and simulated fills; the live gateway (:4001, PID 9820) is never touched.
2. Never run the full Maven suite against the production database (H2 only).
3. The original scanner `F:\pk-research\scanner` and the original Pine/Python Scanner V2 stay unchanged.
4. Every commit, push, merge and deploy needs PK's approval (commit, pull, push each time); no merges into shared branches (`main`, `develop`), no force-push; routine reversible decisions can be made without asking, but stop at irreversible loss, editing original Pine scripts, overwriting saved layouts, publishing, strategy logic, Java code changes without approval, the production DB, IBKR or live execution.
5. No secrets, passwords, PINs or credentialed connection strings in documents, logs or journals. Never open `pin.txt`, `session_secret.txt`, `settings.json`, `.env` or `application-local.properties`.
6. Keep source code, DB exports and trading data on the laptop (and the Mac); only the summary journal goes to the box.
7. Do not save large outputs containing project source, database records or telemetry to external storage; process locally and report summaries.
8. Judge strategies on normal candles with realistic fills and costs; never accept synthetic Heikin Ashi fills as proof.