# TABS_AUDIT - PKJ-025 integration across Flutter tabs (Phase A, read-only)

Date: 2026-12-08. No code changed, no commits, no restarts, no strategy switch. Only GET calls to localhost:8180.
Flutter: Mac /Users/pk/IdeaProjects/pk-pkj025-mobile/pk-live-trader-mobile, branch feature/pkj025-mobile @ 9bb6e90 (clean tree).
Backend: F:\pk-pkj025, branch feature/pkj025-daily-swing @ 3a5c655. Simulator :8180 up, active strategy = PKJ-025.

## 1. Bottom line

- Only the Strategy tab knows about strategies. The other 6 tabs never read the active strategy.
- Zero references to strategy providers/APIs outside features/strategy, models/strategy_dashboard.dart and services/api/strategy_api.dart.
- Backend: the only place that reads the active strategy outside lib/strategy is LiveTraderAutoExecutionHook (skips new intraday auto-paper entries when intraday is not active).
- No backend endpoint returns positions or P&L across strategies, and none returns strategy health.

## 2. Tab by tab

Legend: INTRA = legacy intraday signal engine. SWING = existing daily swing (Java package com.tradingbot.swing.daily.trend + swing scanner). PKJ = PKJ-025 APIs. SHARED = shared portfolio/position data (paper_execution_records).

| Tab | Screen file (lib/features/...) | Providers / repos | Endpoints called (base :8180 unless noted) | Source class | Strategy-aware? |
|---|---|---|---|---|---|
| Intraday | intraday/intraday_screen.dart | liveTerminalProvider (services/polling/live_trader_repository.dart), selectedOpportunityProvider | GET /api/mobile/dashboard (tier1, liveScan, runtime, analytics, topBearish...), /api/quotes, /api/paper-execution/mode+status, /api/live-trader/runtime(+execution,+scanning,+kill-switch) | INTRA + SHARED | No |
| Swing | swing/swing_screen.dart (+ swing_portfolio_screen, swing_validation_screen) | swingStateProvider, swingPortfolioProvider, swingValidationProvider (services/polling/swing_*repository.dart) | GET /api/swing/longs, /shorts, /refresh, /trade-plan/{sym}, /intelligence/{sym}, /portfolio, /portfolio/rebuild, /validation/dashboard (services/api/swing_api.dart) | SWING only | No |
| Positions | positions/positions_screen.dart, position_detail_screen.dart | liveTerminalProvider.snapshot.activePositions | GET /api/mobile/dashboard; /api/quotes; POST /api/positions/{id}/exit-market, exit-limit, exit-cancel | SHARED (paper_execution_records) = INTRA positions only | No |
| PnL | pnl/pnl_screen.dart | liveTerminalProvider (snapshot.pnl, analytics, quotes, paperStatus), monitorProvider.analytics | GET /api/mobile/dashboard, /api/paper-execution/analytics, /api/quotes | SHARED, INTRA only | No |
| Monitor | monitor/monitor_screen.dart | monitorProvider (services/polling/monitor_repository.dart), liveTerminalProvider, brokerConnectionProvider | GET /api/mobile/dashboard, /api/scanner/missed-opportunities, /rvol-health, /false-negative-outcomes, /api/broker/status, /api/system/trading-readiness, /api/live-trader/ops, /stream-state | INTRA + platform (broker, readiness) | No |
| Scanner | scanner/scanner_v2_screen.dart, scanner_v2_controller.dart | scannerV2ControllerProvider; own client (services/api/scanner_v2_api.dart) | Different server: FastAPI Scanner V2 on http://100.82.103.68:8765 (/api/session, /api/status, /api/scan, /api/settings). Not the Java backend. | Scanner V2 (separate process, F:\pk-research\scanner stays untouched) | No |
| Strategy | strategy/strategy_screen.dart | strategyControllerProvider (local to the screen; loads only when the tab is visible) | GET /api/strategies, POST /api/strategies/active, GET /api/strategies/{id}/dashboard (services/api/strategy_api.dart) | PKJ (+ selector) | Yes (only one) |

Shell: lib/core/navigation/app_shell_tab.dart builds each tab with a const screen (swing => const SwingScreen()). lib/screens/shell_screen.dart _applyTabPolicy only sets quote/monitor polling per tab. Neither reads strategy state.

## 3. Why activating PKJ-025 does not change the Swing tab

| # | Cause | Evidence |
|---|---|---|
| 1 | Swing tab is hard-wired to the legacy swing scanner. | AppShellTab.swing => const SwingScreen(); it has 4 sub-tabs BEST / LONGS / SHORTS / PORTFOLIO. |
| 2 | Its only data calls are /api/swing/* | swing_api.dart. Backend DailySwingController -> DailySwingScannerService -> daily candles + DailySymbolIntelligenceEngine (swing.daily.trend). SwingPortfolioController -> SwingPortfolioService builds a model portfolio from that scanner. None of it reads strategy_* tables or the selection. |
| 3 | No app-wide "active strategy" state. | The selection lives in StrategyController, created inside strategy_screen.dart, loaded only when the Strategy tab is visible. No other widget can watch it. |
| 4 | Selecting a strategy only POSTs /api/strategies/active. | Backend effect: persists selection, fires StrategySwitchListener (Pkj025DailyService), and the intraday auto-paper hook stops opening entries. No navigation or UI side effect on the phone. |
| 5 | PKJ-025 data is only exposed through /api/strategies/PKJ-025/dashboard, which only the Strategy tab calls. | Verified live: 75.5 KB in 154 ms. |

Live check right now: /api/swing/longs still returns the legacy list (1 long, symbol CAR) while PKJ-025 is active. PKJ-025 dashboard: 0 open, 0 exit candidates, 0 pending, 0 signals, last session 2026-12-07, run status OK, SPY SMA50 not rising (entries blocked). So even after integration the Swing workspace will legitimately show an empty "no setups" state today; it must say why (SPY filter off) instead of looking broken.

## 4. APIs and components that need integration

### 4a. Existing backend that can be reused as-is

| Need | Existing endpoint | Gap |
|---|---|---|
| Active strategy + catalog | GET /api/strategies, GET /api/strategies/active | none (Flutter just needs a global provider) |
| PKJ-025 signals, pending orders, open positions, exit candidates, trade history, performance, exposure, run state | GET /api/strategies/PKJ-025/dashboard | closedTrades capped at 100 (136 exist); payload is 75 KB because it also carries recentOrders[100]; non-PKJ strategies return only a note |
| Run state / counts | GET /api/strategies/PKJ-025/evidence (550 B) | no candle-freshness number |
| Broker + readiness | /api/broker/status, /api/system/trading-readiness, /api/live-trader/runtime | not strategy-aware, fine as platform health |

### 4b. Missing backend endpoints (all additive, read-only GET, no schema change, no new tables)

| New endpoint | Returns | Built from (existing data) |
|---|---|---|
| GET /api/portfolio/positions?strategy=ALL or id&status=OPEN | Unified rows: strategyId, strategyName, timeframe, sourceId, symbol, side, quantity, entryPrice, mark, unrealizedPnl, unrealizedPct, openedAt, exitCandidate, exitOn, actionsAllowed | paper_execution_records via ActivePositionViewService (strategyId = INTRADAY_SIGNAL_ENGINE, actionsAllowed = true) + strategy_position (strategyId column, actionsAllowed = false) |
| GET /api/portfolio/pnl | combined {realized, unrealized, total, closedTrades, winRatePct, profitFactor} + byStrategy[] with the same fields + asOf | legacy: PaperPortfolioSnapshotService / analytics; PKJ: Pkj025DailyService performance (expose a public performance() method) |
| GET /api/strategies/health | per strategy: active, runState, lastEvaluatedSession vs expected last completed session (stale flag), benchmark/filter status, open vs max positions, pending entries/exits, candle freshness (symbols current / universe, stale count), execution gate (simulated-fills-only, broker gate decision), next scheduled run; plus platform block (backend up, broker status, DB ok) | StrategyRunState, Pkj025DailyService.lastCompletedSession(), DailyCandleRepository, BrokerOrderGate, BrokerController status |
| optional GET /api/strategies/{id}/dashboard?trades=all (or paging) | full trade history | existing closed positions query |
| optional GET /api/strategies/attribution?symbols=A,B | symbol -> [{strategyId, state SIGNAL / PENDING_ORDER / OPEN / EXIT_CANDIDATE, since}] | strategy_signal / order / position. Can be skipped by reusing the dashboard provider client-side. |

Position id caution: paper_execution_records ids and strategy_position ids are different id spaces. The unified row must carry strategyId + sourceId, and exit-market/exit-limit/exit-cancel (PositionController) must only be offered for legacy rows.

### 4c. Flutter components needed

| Component | Purpose |
|---|---|
| core/strategy/active_strategy_provider.dart (new) | single app-wide active strategy state; loads at start and on app resume, refreshed after select; Strategy screen writes to it |
| strategyDashboardProvider.family(strategyId) (new, reuses models/strategy_dashboard.dart) | shared PKJ-025 dashboard state for Swing, Scanner overlay and Strategy tab |
| widgets/strategy_dashboard_sections.dart (extract from strategy_screen.dart) | signal / order / position / exit / trade / performance cards reused by Strategy tab and Swing workspace (no copy-paste) |
| features/swing/swing_tab_host.dart (new) + features/swing/pkj025_workspace.dart (new) | host switches workspace vs legacy SwingScreen |
| services/api/portfolio_api.dart + models/portfolio_*.dart (new) | positions, pnl, health clients |
| widgets/strategy_badge.dart (new) | small strategy chip on rows |
| widgets/strategy_banner.dart (new) | "Intraday auto-entries paused: PKJ-025 active" on Intraday |

## 5. Smallest implementation plan

Principles: reuse backend; no strategy logic in Flutter (Flutter only renders what the backend returns); no new scanner or DB; strategy records stay in their own tables (new endpoints only read); no route/tab changes (still 7 tabs).

| Tab | Result when PKJ-025 active | Result when intraday active | Change |
|---|---|---|---|
| Swing | PKJ-025 workspace, daily 1D: header (timeframe, last session, run status, SPY filter state), signals, pending next-open orders, open positions, exit candidates, trade history, performance. A "Legacy swing scanner" toggle keeps BEST/LONGS/SHORTS/PORTFOLIO reachable. Empty states explain the reason. | Today's SwingScreen unchanged | SwingTabHost watches activeStrategyProvider |
| Intraday | Same screen + banner (entries paused, scanning continues) | Unchanged | banner only |
| Positions | All strategies, strategy chip on each row, filter chips All / Intraday / PKJ-025; legacy rows keep detail + exit actions, PKJ rows read-only detail | Same list (only intraday rows exist) | new portfolio positions provider |
| PnL | Header: Combined + one card per strategy; existing intraday P&L content stays below | same | new portfolio pnl provider |
| Monitor | New "Strategy and platform health" card: active strategy run state, staleness, filter, candle freshness, execution gate, broker; existing cards unchanged | same card shows intraday strategy as active | new health provider |
| Scanner | Unchanged discovery/ranking; each row shows strategy chips (signal / pending / open) from the dashboard provider | unchanged | read-only overlay in the screen, no change to the scanner controller or FastAPI |
| Strategy | Still the selector; now updates activeStrategyProvider so other tabs react without restart | same | small wiring |

### Files to touch

Flutter (pk-live-trader-mobile/lib):
- core/navigation/app_shell_tab.dart (swing -> SwingTabHost)
- screens/shell_screen.dart (swing/strategy tab policy: refresh strategy state)
- main.dart or backend_config hook (initial active-strategy load)
- features/strategy/strategy_screen.dart (use shared provider, extract sections)
- features/swing/swing_screen.dart (unchanged logic; wrapped by host)
- features/intraday/intraday_screen.dart (banner)
- features/positions/positions_screen.dart, position_detail_screen.dart (read-only variant)
- features/pnl/pnl_screen.dart
- features/monitor/monitor_screen.dart
- features/scanner/scanner_v2_screen.dart (chip overlay only)
- new: core/strategy/active_strategy_provider.dart, features/swing/swing_tab_host.dart, features/swing/pkj025_workspace.dart, services/api/portfolio_api.dart, models/portfolio_positions.dart, models/portfolio_pnl.dart, models/strategy_health.dart, widgets/strategy_badge.dart, widgets/strategy_banner.dart, widgets/strategy_dashboard_sections.dart

Backend (F:\pk-pkj025\src\main\java\com\tradingbot):
- new package portfolio: PortfolioController, PortfolioViewService, PortfolioDtos
- strategy/StrategyController.java (add /health, optional trades paging + attribution)
- strategy/pkj025/Pkj025DailyService.java (expose performance() and health inputs; no logic change)
- strategy/daily/StrategyPositionRepository.java, DailyCandleRepository (read queries only)
- No change to LiveTrader*, PaperExecution*, Swing*, scanner code.

### Tests

Backend (new, H2):
- PortfolioViewServiceTest: seeds paper_execution_records + strategy_position, checks unified rows, strategyId, filter, isolation, actionsAllowed
- PortfolioPnlTest: combined = sum of per-strategy dollars; equity not summed
- StrategyHealthTest: stale flag, filter state, candle freshness, missing candles
- PortfolioControllerTest (MockMvc) for the 3 endpoints, incl. unknown strategy -> 404/400
- Regression: existing StrategySelectionServiceTest, LiveTraderAutoExecutionHookStrategyGuardTest, DailyOrderRouterTest, Pkj025* tests, DailySwingControllerTest

Flutter (new):
- swing_tab_host_test: PKJ-025 active -> workspace; intraday active -> legacy SwingScreen; switch at runtime
- positions_filter_test, pnl_models_test, health_card_test, scanner_attribution_test, intraday_banner_test
- Regression: existing 10 test files (strategy_dashboard_test, scanner_v2_*, ui_quality_contract_test ...)

## 6. How tests are run

| Area | Command | Notes |
|---|---|---|
| Backend targeted | cd F:\pk-pkj025; C:\tools\apache-maven-3.9.9\bin\mvn.cmd test -Dtest=<Class> | mvn was not on PATH in the shell. Needs lib\TwsApi.jar (gitignored, already copied into the worktree). Tests use src/test/resources/application.properties: H2 in-memory (jdbc:h2:mem:pktrading, ddl create-drop), so they never touch the production DB. Do not set SPRING_CONFIG_IMPORT / SPRING_PROFILES_ACTIVE when running them. |
| Backend full | same without -Dtest | Last full run: 372 tests, 3 known failures in swing.daily.trend (pre-existing). Run only on H2 as above. |
| Flutter | cd /Users/pk/IdeaProjects/pk-pkj025-mobile/pk-live-trader-mobile; flutter test; flutter analyze | Flutter 3.44.0 (/opt/homebrew/bin/flutter). Last known: 80 passing. |
| Angular | ng build --configuration=evolution | no spec tests (0 *.spec.ts). Angular has its own /strategy page; not in scope unless asked. |

## 7. Deploy path and rollback

| Item | Detail |
|---|---|
| Build | F:\pk-pkj025\build-production.ps1 (builds jar + Angular) |
| Deployed jar | F:\pk-windows-production\target\pktradingIBKR-1.0.0-SNAPSHOT.jar (currently sha 0938C61A..., built from ab21755; 3a5c655 differs only in docs) |
| Start (safe) | powershell -ExecutionPolicy Bypass -File F:\pk-pkj025-evidence\run-sim.ps1 (IBKR ports 1/2/3/5/6, simulated-fills-only=true, MANUAL_ASSIST, auto-paper off, live off, SPRING_CONFIG_IMPORT -> existing local properties file, not opened). Serves Angular on :4300. |
| Restart needed? | Yes, for the new endpoints: stop PID 1576 on :8180, back up jar, copy new jar, run-sim.ps1. Selection is stored in strategy_selection, so PKJ-025 should stay active (evidence 06-evidence-after-restart.json). Needs PK's go-ahead in Phase B (t158u deploy authorisation covered the earlier commit; confirm for this one). |
| Rollback | F:\pk-pkj025-evidence\ROLLBACK.md: stop :8180, copy F:\pk-pkj025-evidence\backup-20261208-0757\pktradingIBKR-1.0.0-SNAPSHOT.jar over the target jar, robocopy backup frontend-dist back, verify sha 474938A1...6627 (original). Strategy tables are additive; do not drop. |
| Mobile | repo root has install-ios-release.sh and build-mobile-apk.sh; app default backend http://100.82.103.68:8180 (lib/core/config/app_config.dart). |
| Commits | Policy: commit + pull + push per task, each needs PK approval. Currently local only: backend 3a5c655, mobile 9bb6e90. |

## 8. Risks and findings to know

| # | Item |
|---|---|
| 1 | Today PKJ-025 has 0 open positions and 0 signals (SPY filter blocks entries since Oct 26), and the last run shows evaluatedSymbols = 0. The new workspace will mostly show history and an explicit "entries blocked by SPY filter" state. To verify the populated states, use widget tests with fixtures or the replay-enabled simulator in a separate approved step. |
| 2 | Trade history from the dashboard is capped at 100 of 136. |
| 3 | P&L bases differ (legacy paper account vs PKJ initial equity). Combined P&L should sum dollars only and label the bases. |
| 4 | Position id spaces differ; exit actions must stay legacy-only. |
| 5 | PositionDetailScreen takes a legacy PaperPosition; strategy rows need their own read-only detail. |
| 6 | Scanner V2 is a separate process; attribution must be a Flutter-side overlay. |
| 7 | Known earlier issues (CRWD split, 95 stale symbols, sizing bug) are separate from this task; the health endpoint will surface the stale count. |


# PHASE_B - implementation, tests, deploy, verification (2026-12-08, 08:20-08:50 ET)

No commits, pushes or merges. No IBKR connection, no orders. PKJ-025 left active.

## B1. Files changed

Backend F:\pk-pkj025 (feature/pkj025-daily-swing, uncommitted). All NEW files; zero existing files modified.
Shared-file touch list for the F:\pk-pkj025-fixes merge: NONE (Pkj025DailyService, StrategyController, repositories untouched).

| File (new) | Lines |
|---|---|
| src/main/java/com/tradingbot/portfolio/PortfolioController.java | 40 |
| src/main/java/com/tradingbot/portfolio/PortfolioDtos.java | 50 |
| src/main/java/com/tradingbot/portfolio/PortfolioViewService.java | 254 |
| src/main/java/com/tradingbot/strategy/StrategyHealthService.java | 118 |
| src/main/java/com/tradingbot/strategy/StrategyInsightsController.java | 59 |
| src/main/java/com/tradingbot/strategy/pkj025/Pkj025ReadModel.java | 215 (new class in the pkj025 package; reads the existing public lastCompletedSession(), package-private universe() and dashboard(); no edits to the service) |
| src/test/.../portfolio/PortfolioViewServiceTest.java | 146 |
| src/test/.../portfolio/PortfolioControllerTest.java | 61 |
| src/test/.../strategy/StrategyHealthServiceTest.java | 52 |
| src/test/.../strategy/pkj025/Pkj025ReadModelTest.java | 151 |

(The worktree also shows 49 pre-existing mode/CRLF-only "modified" files with 0 line changes; not touched by this work.)

Flutter /Users/pk/IdeaProjects/pk-pkj025-mobile (feature/pkj025-mobile, uncommitted): 9 modified files, +173 / -165; 13 new files.

| Modified | +/- | What |
|---|---|---|
| lib/core/navigation/app_shell_tab.dart | 4 | swing tab -> SwingTabHost |
| lib/screens/shell_screen.dart | 3 | tab change refreshes strategy data (throttled 15 s) |
| lib/features/strategy/strategy_screen.dart | 161 (mostly moved out) | sections moved to shared widget; switch refreshes all tabs |
| lib/features/swing/swing_screen.dart | 4 | loads when mounted on a visible Swing tab (legacy toggle) |
| lib/features/intraday/intraday_screen.dart | 2 | banner |
| lib/features/positions/positions_screen.dart | 144 | all strategies, badges, filter chips |
| lib/features/pnl/pnl_screen.dart | 13 | portfolio section on top; old section relabelled "LIVE P&L · INTRADAY" |
| lib/features/monitor/monitor_screen.dart | 5 | health panel on top |
| lib/features/scanner/scanner_v2_screen.dart | 2 | attribution chips on result rows |

New: core/strategy/strategy_providers.dart (82), models/portfolio.dart (346), services/api/portfolio_api.dart (47), features/swing/swing_tab_host.dart (59), features/swing/pkj025_workspace.dart (134), features/positions/strategy_position_detail_screen.dart (53), widgets/strategy_dashboard_sections.dart (169), strategy_health_panel.dart (101), portfolio_pnl_section.dart (72), strategy_attribution_chips.dart (34), strategy_badge.dart (26), strategy_banner.dart (36), test/strategy_tabs_integration_test.dart (285).

## B2. New endpoints (GET only)

| Endpoint | Live sample (trimmed) |
|---|---|
| /api/portfolio/positions?strategy=ALL\|INTRADAY_SIGNAL_ENGINE\|PKJ-025 (case-insensitive) | 200 `{filter:ALL, activeStrategyId:PKJ-025, strategies:[{INTRADAY_SIGNAL_ENGINE, open 0, active false},{PKJ-025, open 0, active true}], count:0, positions:[]}`; unknown strategy 400; status other than OPEN 400 |
| /api/portfolio/pnl | 200 combined `{realized 4718.60, unrealized 0.00, total 4718.60, open 0, closed 137, realizedIncludes [PKJ-025]}`; byStrategy: INTRADAY (realized $ n/a, +0.06R, 1 closed, unrealized $0) and PKJ-025 (realized $4,718.60, PF 1.14, 136 closed) |
| /api/strategies/health | 200 INTRADAY = PAUSED ("Auto-paper entries paused: PKJ-025 is the active strategy"); PKJ-025 = WARN: SPY entriesBlocked=true ("OK SPY SMA50 not rising (entries blocked) on 2026-12-07"), SPY candle 2026-12-07 current, candles 40/136 current, 96 stale (oldest latest 2026-05-29), run OK 2026-12-07 not stale, execution SIMULATOR; platform: simulatedFillsOnly=true, broker DISCONNECTED port 2 |
| /api/strategies/PKJ-025/trades?limit=all\|N&offset=M | 200 total 136, returned 136 (dashboard still caps at 100); limit=10&offset=130 -> 6; non-PKJ id -> 400 |

Attribution: done client-side from the existing dashboard (no new endpoint needed).

## B3. Tests

| Suite | Result |
|---|---|
| Backend new tests (13) | 13/13 pass |
| Backend full suite (H2 in-memory, no SPRING_CONFIG_IMPORT) | 385 run, only the 3 known swing.daily.trend failures (DailyTrendPersistenceServicePartialTest x2, DailyTrendComputationEngineBenchmarkTest). First run caught a missing @Autowired on Pkj025ReadModel (3 context-load errors); fixed and rerun clean. Log: F:\pk-pkj025-evidence\phaseB-full-test.log |
| flutter test | 91/91 pass (80 existing + 11 new) |
| flutter analyze | 2 infos, both pre-existing in untouched files; 0 new |
| Angular build (via build-production.ps1) | OK, same 9 pre-existing template warnings as the ab21755 build |
| Live JSON check (temporary test, deleted) | Real responses from :8180 parsed and rendered: dashboard, 136 trades, health, P&L, positions |

New Flutter tests: Swing host (PKJ-025 -> workspace, toggle -> legacy, intraday -> legacy without toggle, runtime switch), workspace populated fixtures (signals, 2 pending next-open orders, open positions, exit candidate, trade history, performance, daily timeframe), SPY-blocked empty states, Positions filter + badges, read-only PKJ detail (no exit buttons), P&L combined = sum, Monitor health (SPY block, 41/136, platform), Scanner chips, Intraday banner.

## B4. Deploy

| Item | Value |
|---|---|
| Backup | F:\pk-pkj025-evidence\backup-20261208-0837\pktradingIBKR-1.0.0-SNAPSHOT.jar (sha 0938C61A...C82A8C, verified) |
| New jar | D6223C0886511085997D382EEB55B31A1021DA227BB521363DF0136590CE1866 -> F:\pk-windows-production\target\pktradingIBKR-1.0.0-SNAPSHOT.jar |
| Stop / start | stopped PID 1576; started with run-sim.ps1 only; new PID 8384; startup recovery "Already evaluated through 2026-12-07"; 0 ERROR lines |
| Frontend | not redeployed (Angular code unchanged); :4300 serve (PID 2616) untouched |
| Rollback | stop :8180 PID 8384; copy backup-20261208-0837 jar over the target jar; verify 0938C61A...; run-sim.ps1. Older rollback (backup-20261208-0757) still valid. No DB change in Phase B. |

## B5. Verification

Legacy unchanged (before vs after deploy): /api/swing/longs 1 (CAR) = same; /api/swing/shorts 22 = same; /api/paper-execution/active [] = same; /api/mobile/dashboard keys same; /api/live-trader/runtime keys same; /api/positions/{id}/exit-market|exit-limit|exit-cancel still mapped (OPTIONS -> Allow POST, handlers not invoked).

| Tab | PKJ-025 active | Intraday active (switched 08:40:24, back 08:40:28 ET) |
|---|---|---|
| Strategy | selector + dashboard; switch refreshes other tabs | same |
| Swing | PKJ-025 workspace: 1D header, SPY filter "Blocking new entries" + explanation, signals/pending empty with reason, trade history 136, performance; toggle to legacy scanner | legacy BEST/LONGS/SHORTS/PORTFOLIO, no toggle (widget test; backend /api/swing unchanged) |
| Intraday | existing screen + "entries paused" banner | existing screen, no banner; health INTRADAY OK, entriesPaused false |
| Positions | chips All / Intraday (0) / PKJ-025 (0); PKJ rows read-only | same endpoint, activeStrategyId switches correctly |
| PnL | Combined $4,718.60 = INTRADAY ($ n/a) + PKJ-025 $4,718.60 | same totals, active flag flips |
| Monitor | PKJ-025 WARN: SPY block, 96/136 stale candles; Intraday PAUSED; platform sim-only, broker disconnected | Intraday OK; PKJ-025 shown not active |
| Scanner | discovery unchanged; chips appear when PKJ-025 has signal/pending/open on a symbol (none today) | same |

PKJ-025 evidence unchanged after the switches: signals 325, orders 272, pending 0, positions 136, open 0. Switch logged "cancelled 0 pending entries".

Safety: Java PID 8384 has no connection to any IB port (4001 belongs to IB Gateway PID 9820, untouched); its only outbound connections are Postgres 5432; broker status DISCONNECTED on blocked port 2; 0 order-submission log lines since start.

iPhone: release build with the repo script's settings (flutter build ios --release, same dart-defines), then installed in place with `xcrun devicectl device install app` on "Pk iPhone" (first attempt: connection reset; second: "App installed", bundle com.example.pkLiveTraderMobile). `flutter install` (inside install-ios-release.sh) was deliberately not used.

## B6. Needs PK's decision

1. Commit (backend new files; mobile changes) and push: approval needed.
2. Intraday realized P&L is stored only in R (no exit price), so combined realized $ = PKJ-025 only. Keep this, or add exit prices to paper records later?
3. 96 of 136 universe symbols lack the 2026-12-07 candle (reconciliation said 95; one more symbol fell behind). Universe choice is pending in the separate fixes task.
4. After the restart the runtime shows scanning off and execution mode OFF. I did not record these two values before the restart, so I cannot confirm whether they changed; I did not set them. Turn scanning on from the app if wanted.
