# PK Trading Research Register

> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).
> One row per research activity (study, test, audit), oldest first. Source codes: see `00_AUDIT_AND_GAPS.md`.
> "In journal" = recorded in WJ. Dates are folder/report dates (ET). CHAT ONLY = no file found.

## Register

| ID | Date | Activity | Main question | Result (as in source) | In journal | Source |
|---|---|---|---|---|---|---|
| RR-001 | 2026-11-29 | Strategy audit + Monday plan | Does the app's dip logic beat buy & hold? | Walk-forward app replica vs dips vs SPY/EW; 2y data, survivorship caveat. Results in `out\02_backtest.txt` (not summarised here) | No | `F:\pk-research\audit\README.md`, `F:\pk-research\audit\out\` |
| RR-002 | 2026-11-29/30 | Dip pattern discovery (594-pattern grid, PIT S&P 500, 2000-2026) | Any dip pattern with an edge? | "Verdict: paper trade only. Latest scan: NONE" | No | `F:\pk-research\patterns\README.md`, `F:\pk-research\patterns\out\` |
| RR-003 | 2026-11-30 | Overnight pattern discovery (986 configs, pre-registered gates, holdout 2022-07..2026-11) | Validated pattern? | 0 passed strict gates; 5 tier-2 finalists all FAIL holdout; "NO validated pattern"; intraday ORB rejected | No | `F:\pk-research\overnight\README.md`, `PROTOCOL.md` |
| RR-004 | 2026-11-30 | Scanner pattern library (13 retained; source docs label RS1-60d and RS2-10d "VALIDATED"; this KB: UNPROVEN) | Which patterns to scan | 13 retained, 2 "VALIDATED", 11 promising; no 1-5 day pattern survived costs | No | `F:\pk-research\scanner\LIBRARY.md`; `F:\pk-research\knowledge\02_scanners.md` |
| RR-005 | 2026-11-30 | AI scanner (76-name universe) | AI-stock picks with the same patterns | Info layer only; TT shadow-only | No | `F:\pk-research\ai_scanner\README.md`, `AI_STUDY.md`, `TT_SHADOW.md` |
| RR-006 | 2026-11-30 | AI LEAPS study v2 (64 patterns x 5 holds) | Option-idea gates | 0 validated, 5 promising, 59 rejected; no historical option-chain data | No | `F:\pk-research\ai_leaps\README.md`, `VALIDATION.md`; `F:\pk-research\knowledge\02_scanners.md` |
| RR-007 | 2026-11-30 | Investigations: AVGO/NBIS, TSLA/BE/GOOG/SNOW, SPY-gate study, growth filter, news/sector | Why no pick? Keep SPY gate? | No candidate beat placebo 95th pct; keep SPY 200-day gate; growth tags info-only | No | `F:\pk-research\knowledge\03_investigations.md`; `F:\pk-research\investigations\` |
| RR-008 | 2026-11-30/12-01 | Sector pulse + volume filter study | Sector momentum context | Info only | No | `F:\pk-research\sector_pulse\README.md`, `study\volume_filter_study.md` |
| RR-009 | 2026-12-01 | Scanner v2 (primary scanner) + catalyst scanner | Morning report, chasing rules, catalysts | v2 primary since 1 Dec; original scanner frozen backup; catalysts info-only | No | `F:\pk-research\scanner_v2\README.md`, `CHANGES.md`; `F:\pk-research\catalyst_scanner\README.md` |
| RR-010 | 2026-12-02 | Target validation (v2 T1/T2) + price-action score phases 1-4 | Do v2 targets / PA score rank outcomes? | Qualified 40d exp R 0.04 (T1 exit); PA score adds no information; "do not add" | No | `F:\pk-research\target_validation\results\20261202\report.md`; `price_action_integration\phase4_report.md` |
| RR-011 | 2026-12-03 | Universe comparison (Full vs S&P 500 vs S&P 100) | Narrow universe? | Keep full universe (option C); v2 picks vs random +0.009R (CI -0.015..+0.035) | No | `F:\pk-research\research\universe_compare_20261203\FINAL_RECOMMENDATION.md` |
| RR-012 | 2026-12-03 | Independent price-action research (WS2) | Any PA pattern edge? | 0 of 33 / 22 / 58 survived; RM3 swing-low stop slightly better, not significant | No | `F:\pk-research\research\price_action_20261203\PA_SUMMARY.md` |
| RR-013 | 2026-12-03 | Deep research, 5 workstreams | Selection, timing, exits, regime, drawdown | Change nothing in production; random entries earn ~90% of result; drawdown 53% at 10 positions; RM3 forward paper test suggested | No | `F:\pk-research\research\deep_research_20261203\FINAL_CONSOLIDATED_REPORT.md` |
| RR-014 | 2026-12-03 | Momentum and pattern discovery (7 agents, ~2,190 experiments) | Better scanner? | Keep existing scanner; no candidate beat it OOS; v2 selection adds -0.02..+0.02R | No | `F:\pk-research\research\momentum_discovery_20261203\00_coordination\FINAL_CONSOLIDATED_REPORT.md` |
| RR-015 | 2026-12-03 | Second opinion | - | No .md report found; NOT AVAILABLE | No | `F:\pk-research\research\second_opinion_20261203\` |
| RR-016 | 2026-12-05 | Java swing scanner correctness audit | Is the Java daily swing scanner correct? | Audit only (findings in file) | No | `F:\pk-research\knowledge\SWING_SCANNER_AUDIT_2026-12-05.md`, `SWING_SCANNER_PHASE1_2026-12-05.md` |
| RR-017 | 2026-12-07/08 | Overnight Pine research phase 1 (intraday + daily, yfinance) | Any intraday/daily edge? | Only daily RSI-2 pullback (C) passed; all intraday failed | Yes PKJ-001..024 | `docs/strategies/research/PHASE1_REPORT.md`; PR `overnight\REPORT.md`, `TV_RESULTS.md` |
| RR-018 | 2026-12-08 | Phase 2 (holdouts 2005-2026, new families) | Paper config + new families | PKJ-025 chosen; N1-N6 | Yes PKJ-025..033 | `docs/strategies/research/PHASE2_REPORT.md`; PR `overnight\phase2\` |
| RR-019 | 2026-12-08 | Phase 3 (complements to PKJ-025) | ETF/rotation sleeves | R1, T1, T2, R2 passed Python holdouts; O1/S1 watch | Yes PKJ-034..041 | PR `overnight\phase3\REPORT.md` |
| RR-020 | 2026-12-08 | Phase 4/5: R1 independent validation, R2 PIT rerun, R1 vs SPYT | Is R1/R2 real? | R1 edge = SPY filter; R2 fails PIT; SPY trend preferred | Yes PKJ-034/037/042 (uncommitted) | PR `phase4\r1_report.txt`, `r2_report.txt`; PR `phase5_r1_vs_spy\R1_VS_SPY200_REPORT.md` |
| RR-021 | 2026-12-08 | SPY200 TradingView reconciliation + paper setup | TV vs research | 17 trades both; CAGR 8.06% adj vs 7.09% price-only | Partly (PKJ-042) | PR `tradingview\SPY200_TV_RECONCILIATION.md`, `SPY200_PAPER_TRADING_SETUP.md` |
| RR-022 | 2026-12-08 | Stock-300 validation phases 1-3 + TV reconciliation (15 stocks) | Scanner vs PKJ-025 vs SPY Trend | None beat SPY on return; SPY Trend A 10-slot FAIL; 1/N more validation; PKJ-025 FAIL realistic | Via HO only (PKJ-043 setup) | `F:\pk-research\stock300_validation\PHASE1_REPORT.md`, `PHASE2_REPORT.md`, `PHASE3_REPORT.md`, `RECON_TV_RESULTS.md` |
| RR-023 | 2026-12-08 | Strategy discovery, 4 families on 300 stocks | Independent edge? | No candidate passed; MB2 promising | Yes PKJ-043..046 | `F:\pk-research\strategy_discovery\STRATEGY_DISCOVERY_REPORT.md`, `RULES_*.md` |
| RR-024 | 2026-12-08 | PIT S&P 100 validation (MB2, PKJ-025, SPY Trend A) | Survive PIT + IBKR costs? | All FAIL | Yes PKJ-047/048 | `F:\pk-research\mb2_validation\MB2_VALIDATION_REPORT.md`, `CRITERIA.md` |
| RR-025 | 2026-12-08 | PKJ-025 simulator reconciliation, split fixes, replay, U3 switch, ETF long run | Does the Java sim match research? | 138 trades / PF 1.22 reproduced; U3 81 trades PF 1.17 | Yes (PKJ-025 notes) | `F:\pk-pkj025-evidence\RECONCILIATION.md`, `FIXES_REPORT.md`, `ETF_VALIDATION.md`, `UNIVERSE_PROPOSAL.md`; HO C2-C3 |
| RR-026 | 2026-12-08 | Evidence-based discovery: top-10 trader/academic strategies | What do traders/papers report? | TOM, 12-1 momentum, reversal, low-vol, EAP top 5; rejected list | No | CV1 |
| RR-027 | 2026-12-08 | Stage 1 high-level screening (TOM, 12-1, reversal, low vol, EAP) | Which to test? | Reversal approved; EAP gate first; 12-1 deferred; TOM, low vol dropped | No | CHAT ONLY (t259u-t261u) |
| RR-028 | 2026-12-08 ~20:50-21:07 | Five-track parallel run (stopped) | - | Stopped; partial folders kept, results unreviewed | No | `F:\pk-research\earnings_premium\`, `turn_of_month\`, `momentum_12_1\`, `weekly_reversal\`, `low_volatility\` |
| RR-029 | 2026-12-08 21:07-21:11 | Weekly reversal 1y | Edge on PIT S&P 100? | V1 -11.65%, V2 -8.23% net; REJECTED | No (PROPOSED PKJ-049) | `F:\pk-research\stage2_weekly_reversal_1y\` |
| RR-030 | 2026-12-08 21:07-21:55 | EAP earnings-date gate | Dates known in advance? | 15/30; FAILED; BLOCKED | No (PROPOSED PKJ-050) | `F:\pk-research\stage2_earnings_premium_1y\` |
| RR-031 | 2026-12-08 | Swing-trader rules research (Shannon, Minervini, O'Neil, Weinstein, Kullamagi, Kell, Luk, Soreide) | Which rules can be scanner rules? | S1-S5 drafts | No | CV2 |
| RR-032 | 2026-12-08 21:17-21:27 | S1-S4 signal-frequency counts (2020-2026) | Enough signals? | S1 647, S2 483, S3 7, S4 1 | No (PKJ-054..057) | `F:\pk-research\stage2_swing_signal_counts\REPORT.md`, `RULES_FROZEN.txt` |
| RR-033 | 2026-12-08 ~21:34 | S1, S2 1-year backtests | Screen | S1 +6.73%, S2 -5.08% | No (PKJ-054/055) | `F:\pk-research\stage2_swing_s1s2_1y\` |
| RR-034 | 2026-12-08 ~21:45 | S1 3-year validation | Validate | +22.77% vs SPY +62.49%; REJECTED | No (PKJ-054) | `F:\pk-research\stage2_swing_s1_3y\REPORT_S1_3Y.md` |
| RR-035 | 2026-12-08 | New-edge discovery (15 types screened) | Genuinely different edges | Seasonality, overnight/daytime, insider clusters | No (PKJ-059..061) | CV3 |
| RR-036 | 2026-12-08 ~22:08 | Counting dry run for 3 new candidates | Signal counts | Paused for this audit; folder empty | No | `F:\pk-research\stage1_new_edges_signal_counts\` (empty) |
| RR-037 | 2026-12-08 ~23:40 | New-edge C1/C2/C3 counting-only v2 | Enough signals? | C1 84, C2 84 monthly cohorts; C3 59 S&P 100 events (too few), S&P 500 side check 266; data quality passed | Yes (WJ PKJ-059..061) | `F:\pk-research\stage1_new_edges_signal_counts_v2\REPORT.md` (RULES_FROZEN SHA256 A5044E6D...1B0474) |
| RR-038 | 2026-12-08 ~23:50 | C1 seasonality 1y | Early screen | net -3.88% vs SPY +9.52%, EW S&P 100 +13.61%; max DD -34.2%; PF 0.99; REJECTED | Yes (PKJ-059) | `F:\pk-research\stage2_seasonality_c1_1y\REPORT_C1_1Y.md` |
| RR-039 | 2026-12-08 ~23:55 | C2 overnight/daytime 1y | Early screen | net +13.94%, PF 1.36, max DD -15.3% | Yes (PKJ-060) | `F:\pk-research\stage2_overnight_c2_1y\REPORT_C2_1Y.md` |
| RR-040 | 2026-12-08 ~23:58 | C2 3y validation | Validate vs SPY and EW S&P 100 | net +30.09% (CAGR 9.16%) vs SPY +67.34%, EW +66.58%; beat EW 2 of 25 rolling 12m windows; REJECTED; no 5y test; batch closed | Yes (PKJ-060) | `F:\pk-research\stage2_overnight_c2_3y\REPORT_C2_3Y.md` |

## Data-quality checks on record

| Check | Result | Source |
|---|---|---|
| PIT S&P 100 membership | Wikipedia revision history; reliable from 2019-03-20, approximate before | HO R10; WJ PKJ-047 |
| PIT S&P 500 coverage | ~27% of historical member-slots have no price (2001 49% covered ... 2026 99%) | WJ PKJ-037 |
| Delisted S&P 100 names without Yahoo data | WBA, AGN, RTN (CELG 0 days missing) | `F:\pk-research\stage2_swing_signal_counts\REPORT.md` |
| ETF load into DB | 69,885 rows from yfinance tagged YF-GB61; DB vs yfinance 0.0000% | HO G2 |
| DB split fixes | CRWD 4:1, KLAC 10:1, MNST 2:1 (753 rows) | HO G2 |
| HON | Excluded; DB on old share basis | HO G2; `F:\pk-pkj025-evidence\HON_CHECK.md` |
| Earnings dates | Actual dates match 92%, BMO/AMC 99% (chat summary); advance knowledge 50% | `GATE_REPORT.md`; chat |
| Stale DB symbols | 96 of 136 symbols had no candle after 2026-05-29 | HO G2 |
