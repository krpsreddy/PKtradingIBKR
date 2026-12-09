# PK Trading Strategy Discovery Journal

Purpose: a permanent library of proven, promising and rejected trading ideas for PK Trading, with the rules, results and conditions under which each one works or fails, so we reuse what works and don't repeat what failed.

Rules for this journal:
- Log every strategy that passes screening or looks promising, even if it isn't developed right away.
- Don't discard a profitable strategy just because it does badly in a different market regime. Record the conditions where it works.
- Keep failed strategies too, with "Reason rejected" and "Don't repeat".
- No Pine source goes in here; list filenames only.
- Recorded date: all entries on this page were recorded 2026-12-08 (overnight research run).

---

## Index

| ID | Name | Category | Timeframe | Status | Validation PF | Trades | Date recorded |
|---|---|---|---|---|---|---|---|
| PKJ-001 | Daily RSI-2 Mean Reversion in an Uptrend (C) | Swing mean reversion | 1D | Validated (Python + TradingView normal candles, validation period); not yet paper traded | 2.29 (124) Python / 2.40 TradingView | 124 val / 162 dev | 2026-12-08 |
| PKJ-002 | C's setup executed on a 60m chart (H1) | Swing mean reversion (C variant) | 60m | Validated (Python + TradingView normal candles); not yet paper traded | 2.46 (124) Python / 2.59 (126) TradingView | 124 val / 96 dev | 2026-12-08 |
| PKJ-003 | C plus no-bear regime gate (C-G) | Swing mean reversion + regime filter (C variant) | 1D | Validated (Python + TradingView normal candles, validation period); not yet paper traded (flag: gate partly informed by validation) | 2.89 (114) Python / 3.05 TradingView | 114 val / 150 dev | 2026-12-08 |
| PKJ-004 | Gap ≥2% go/fade + first-30-min range break, 2R (E) | Intraday gap / opening-range | 60m | Discovered / near-miss | 1.08 (207) | 207 val / 184 dev | 2026-12-08 |
| PKJ-005 | GB-49 Quality Entry V1 / V2 / V2.1 | Pullback / early / continuation | 5m–30m | Rejected | n/a (TradingView PF 0.1–0.97) | – | 2026-12-08 |
| PKJ-006 | ORB 30m (OR high + RS vs SPY + above VWAP) | Opening-range breakout | 30m | Rejected | 0.53–0.99 | 138–226 per symbol | 2026-12-08 |
| PKJ-007 | PK Strat original (PK_Autonomous_Strategy_Planner.pine) | Early entry / continuation | 5m–1D | Rejected as executable; kept as reference | 0.60–1.04 on real Candles | 370–427 | 2026-12-08 |
| PKJ-008 | PK Strat EARLY on real OHLC (F01) | Early momentum | 5m–60m | Rejected | not run (dev 0.76) | 145 (60m) | 2026-12-08 |
| PKJ-009 | PK Strat CONFIRMED continuation (F02) | Trend continuation | 5m–60m | Rejected | not run (dev 0.58–0.64) | 67–112 | 2026-12-08 |
| PKJ-010 | Trend breakout EMA20>50 + ADX (F03) | Trend continuation | 5m–60m | Rejected | not run (dev 0.51–0.89) | 27–165 | 2026-12-08 |
| PKJ-011 | Pullback-reclaim v2 VWAP/EMA20 (F04) | Pullback continuation | 5m–60m | Rejected | not run (dev 0.42–0.93) | 70–170 | 2026-12-08 |
| PKJ-012 | VWAP reclaim after flush (F05/F05b) | VWAP reclaim | 5m–60m | Rejected | not run (dev 1.24, 5m) | 66 | 2026-12-08 |
| PKJ-013 | Volume-expansion breakout RVOL≥3 (F06/F06b) | Volume breakout | 5m / 60m | Rejected | 0.40 (5m), 0.62 (60m) | 43 / 14 | 2026-12-08 |
| PKJ-014 | Range mean reversion BB/RSI, low ADX (F07) | Mean reversion | 5m–60m | Rejected | not run (dev 0.61–0.77) | 60–344 | 2026-12-08 |
| PKJ-015 | Liquidity sweep / failed breakdown (F08) | Reversal | 5m–60m | Rejected | not run (dev 0.66–0.94) | 87–435 | 2026-12-08 |
| PKJ-016 | Previous-day / OR high breakout (F09) | Breakout | 5m–60m | Rejected | not run (dev 0.46–1.18) | 26–161 | 2026-12-08 |
| PKJ-017 | Supertrend + ADX intraday (F10) | Trend | 5m–60m | Rejected | not run (dev 0.66–1.09) | 21–258 | 2026-12-08 |
| PKJ-018 | Relative strength vs SPY leaders/laggards (F11) | Relative strength | 5m–60m | Rejected | not run (dev 0.65–0.91) | 144–589 | 2026-12-08 |
| PKJ-019 | Heikin Ashi signal, real fills, intraday (F12) | Heikin Ashi signal | 5m–60m | Rejected | not run (dev 0.59–0.94) | 92–201 | 2026-12-08 |
| PKJ-020 | Late-day intraday momentum (F13) | Time-of-day | 5m–60m | Rejected | not run (dev 0.47–0.75) | 63–436 | 2026-12-08 |
| PKJ-021 | Volume features OBV / buy-pressure (F14) | Volume intelligence | 5m–60m | Rejected | not run (dev 0.30–0.85) | 63–465 | 2026-12-08 |
| PKJ-022 | Supertrend swing (S1) | Trend swing | 60m / 1D | Rejected | 0.77 (60m), 0.48 (1D) | 222 / 19 | 2026-12-08 |
| PKJ-023 | Donchian breakout + SMA200 swing (S3) | Breakout swing | 60m / 1D | Rejected | 0.72 (60m), 0.56 (1D) | 158 / 43 | 2026-12-08 |
| PKJ-024 | Heikin Ashi signal swing, real fills (S4) | Heikin Ashi signal swing | 1D / 60m | Rejected | 0.99 (1D) | 169 | 2026-12-08 |
| PKJ-025 | PKJ-001 paper config: baseline + SPY SMA50 rising filter | Swing mean reversion + regime filter | 1D | Validated (Python holdouts + TradingView normal candles); recommended paper-trading config; not yet paper traded | A 1.64 (2308) / B 1.15 (2702) / seen 2.39 | dev 496 | 2026-12-08 |
| PKJ-026 | RS rotation, weekly top-5 by 126-day return above SMA50 (N4) | Momentum / relative strength | 1D | Passed screening (Python); TV single-chart check inconclusive; needs portfolio-level paper test | A 3.08 (616)* / B 1.23 (893) / seen 1.15 | dev 138 | 2026-12-08 |
| PKJ-027 | Regime-aware 100-day breakout, exit below EMA20 (N6) | Trend breakout + regime filter | 1D | Passed screening; not selected (correlated with PKJ-026; seen val weak) | A 1.88 (732)* / B 1.18 (767) / seen 1.15 | dev 140 | 2026-12-08 |
| PKJ-028 | Pullback to EMA20 in an established trend (N2) | Trend pullback | 1D | Passed screening (weak); not selected | A 1.65 (1325)* / B 1.13 (1613) / seen 1.38 | dev 258 | 2026-12-08 |
| PKJ-029 | Volatility squeeze then 7-day breakout (N3) | Volatility contraction/expansion | 1D | Discovered / watch (small sample; seen val 0.39) | A 1.57 (558)* / B 1.21 (513) / seen 0.39 | dev 106 | 2026-12-08 |
| PKJ-030 | IBS < 0.1 mean reversion above SMA200 (N1) | Mean reversion | 1D | Rejected | B 1.04 (3800) | dev 706 | 2026-12-08 |
| PKJ-031 | Capitulation volume spike + reclaim (N5) | Volume reversal | 1D | Rejected | dev only 0.19–0.73 | dev 1–18 | 2026-12-08 |
| PKJ-032 | PKJ-001 with an initial ATR stop (2–5×) | Risk overlay | 1D | Rejected as default (optional input only) | A 1.28–1.42 vs 1.47 | – | 2026-12-08 |
| PKJ-033 | Other bear filters for PKJ-001 (SPY>SMA200, SPY>SMA200 & SMA50>SMA200, VIX<30, breadth ≥40%, stock 52-week drawdown ≤30%, not-bear regime) | Regime filter | 1D | Rejected on dev (no PF gain or too many trades removed) | dev 1.46–1.55 vs 1.55 | – | 2026-12-08 |
| PKJ-042 | R1 sector rotation vs simple SPY 200-day trend (and with PKJ-025) | Trend/rotation sleeves for idle PKJ-025 capital | monthly | Research candidates; simple SPY trend preferred | FULL 2001-2026 CAGR R1 8.2 / SPYT 8.1 / SPY 8.7%; max DD 22.2 / 25.9 / 55.2% | 240 (R1) / 17 (SPYT) | 2026-12-08 |
| PKJ-043 | Momentum breakout: MB2 Donchian 100/50 and MB1 6-month-high + SPY filter | Trend / momentum breakout | 1D | MB2 PROMISING; MB1 EXPERIMENTAL | MB2 OOS 15.6% / max DD 32.4% / PF 2.34; MB1 OOS PF 1.56 | 258 (MB2) / 633 (MB1) | 2026-12-08 |
| PKJ-044 | Mean reversion: MR2 RSI(14) < 30 in uptrend and MR1 Bollinger lower band | Mean reversion | 1D | EXPERIMENTAL (both; duplicates PKJ-025) | MR2 OOS PF 1.69; MR1 OOS PF 1.30 | 632 (MR2) / 1,837 (MR1) | 2026-12-08 |
| PKJ-045 | Bearish / short: SH1 bear-market breakdown short and SH2 SPY trend short | Short side | 1D | REJECTED (both) | SH1 OOS PF 0.66; SH2 OOS PF 0.11 | 507 (SH1) / 15 (SH2) | 2026-12-08 |
| PKJ-046 | Volatility expansion: VE2 range-expansion breakout and VE1 Bollinger squeeze breakout | Volatility contraction / expansion breakout | 1D | EXPERIMENTAL (both) | VE2 OOS 10.9% / max DD 20.9% / PF 1.31 | 1,977 (VE2) | 2026-12-08 |
| PKJ-047 | MB2 Donchian 100/50 (PKJ-043) on the PIT S&P 100 | Momentum breakout validation | 1D | FAIL (C1, C2, C3, C4) | 5y CAGR 2.66% / max DD 25.8% / PF 1.14 vs SPY 11.17% | 136 (5y) / 83 (3y) | 2026-12-08 |
| PKJ-048 | PKJ-025 and SPY Trend A rerun under the same S&P 100 conditions | Rerun of existing strategies, rules unchanged | 1D | both FAIL | 5y CAGR PKJ-025 3.91% / SPY Trend A 8.43% vs SPY 11.17% | 1,905 (PKJ-025, 5y) | 2026-12-08 |
| PKJ-059 | C1 Same-calendar-month seasonality (PIT S&P 100, top 10, monthly) | Calendar / seasonality | 1D, monthly rebalance | REJECTED 2026-12-08 after 1-year screen; research batch closed | 1y net -3.88% vs SPY +9.52%, EW S&P 100 +13.61%; PF 0.99; max DD -34.2% | 120 position-cohorts (12 cohorts) | 2026-12-08 |
| PKJ-060 | C2 Overnight vs daytime clienteles (PIT S&P 100, top 10, monthly) | Overnight vs intraday returns | 1D, monthly rebalance | REJECTED 2026-12-08 after 3-year validation; no 5-year test; batch closed | 1y net +13.94% (PF 1.36); 3y net +30.09% (CAGR 9.16%) vs SPY +67.34%, EW +66.58%; beat EW in 2 of 25 rolling 12-month windows | 120 (1y) / 360 (3y) position-cohorts | 2026-12-08 |
| PKJ-061 | C3 Insider opportunistic cluster buys (SEC Form 4; S&P 100 primary, S&P 500 side check) | Insider information | 1D, event-driven | NOT TESTED: too few S&P 100 signals; batch closed | count only; no returns | 59 S&P 100 events / 266 S&P 500 side check (~7 years) | 2026-12-08 |

\* Holdout A uses the 17-symbol universe picked in 2026, which inflates trend and momentum results (survivorship). Holdout B is the fairer test.

Common test setup for PKJ-001 to PKJ-004 and PKJ-008 to PKJ-024 (Python engine, /workspace/overnight_research/scripts/engine.py):
- Data: yfinance, regular hours, US/Eastern. Intraday 5m/15m/30m = Sep 14 – Dec 7 2026 (60 days). 60m = Jan 2024 – Dec 2026. Daily = Dec 2021 – Dec 2026.
- Execution: signal on a closed bar, entry at the next bar's open. Gap-through stops fill at the open. If stop and target fall in the same bar, the stop wins. Intraday families are flat at the close.
- Costs: commission 0.04% per side plus slippage of max(0.02%, $0.02) per side, about 0.12% round trip.
- Sizing: 10% of equity per trade. Drawdowns are quoted at that size.
- Splits: intraday dev Sep 14 – Oct 31 2026 / validation Nov 2 – Dec 7 2026. 60m and daily dev before Jul 1 2025 / validation Jul 1 2025 – Dec 7 2026.

---

## PKJ-001 — Daily RSI-2 Mean Reversion in an Uptrend (research name: C)

1. **Strategy name and category:** Daily RSI-2 Mean Reversion in an Uptrend. Category: swing mean reversion (buy short, sharp dips inside a long-term uptrend). Long only.
2. **Exact entry and exit rules:**
   - Entry: on a daily close, if the close is above SMA(200) AND RSI(2) is below 15, buy at the next trading day's open.
   - Exit: on a daily close, if the close is above SMA(5), sell at the next open.
   - Alternative exit: after 10 bars in the trade, sell at the next open.
   - Stop: none by default. An optional stop at 3 × ATR(14) below the signal close tested about the same (validation PF 2.31).
3. **Indicators and parameters:** RSI length 2, entry level 15, trend SMA 200, exit SMA 5, max hold 10 daily bars, position 10% of equity.
4. **Development and validation periods:** development Dec 2021 – Jun 2025 (2022 bear, 2023–24 bull, Mar–Apr 2025 crash). Validation Jul 1 2025 – Dec 7 2026 (includes the Nov 2026 AI selloff). Chosen on dev only; validation looked at once.
5. **Results by symbol and timeframe** (daily chart; trades / PF / win %):

   | Symbol | Development | Validation |
   |---|---|---|
   | AAPL | 31 / 1.51 / 71% | 24 / 2.59 / 71% |
   | AVGO | 39 / 3.52 / 77% | 18 / 1.96 / 56% |
   | NVDA | 34 / 3.22 / 79% | 21 / 1.31 / 71% |
   | SPY | 37 / 2.58 / 70% | 26 / 1.56 / 73% |
   | TSLA | 21 / 1.10 / 62% | 14 / 2.22 / 64% |
   | NBIS | – (needs 200 bars) | 21 / 3.20 / 71% |
   | CBRS | – | – (under 200 daily bars, no signals) |

   Out-of-universe (11 symbols never used in selection: QQQ, MSFT, AMZN, META, GOOGL, AMD, IWM, JPM, XOM, COST, NFLX): development 334 trades PF 1.48 (9/11); validation 179 trades PF 1.63 (10/11). Validation PF by symbol, all 17: AMD 2.15, AMZN 2.02, COST 1.83, GOOGL 2.65, IWM 2.83, JPM 2.61, META 0.31, MSFT 1.08, NFLX 2.56, QQQ 1.15, XOM 1.06, plus the core table above.
6. **Profit factor, win rate, expectancy and drawdown:**

   | Universe | Split | Trades | PF | Win % | Avg win | Avg loss | Expectancy | Max DD (10% size) | Monte-Carlo 95% DD | Bootstrap P(PF>1) |
   |---|---|---|---|---|---|---|---|---|---|---|
   | core | development | 162 | 2.02 | 72.8 | +3.12% | −4.13% | +1.15% | 6.9% | 5.7% | 99.5% |
   | core | validation | 124 | 2.29 | 68.5 | +3.73% | −3.56% | +1.44% | 4.6% | 5.3% | 99.6% |
   | extra 11 | development | 334 | 1.48 | 63.8 | +2.14% | −2.54% | +0.44% | 4.2% | 5.1% | 99.4% |
   | extra 11 | validation | 179 | 1.63 | 65.9 | +2.04% | −2.41% | +0.52% | 2.2% | 4.0% | 97.9% |

   No drop from development to validation.
7. **Parameter robustness:** 16 settings (RSI level 5/10/15/20 × exit SMA 5/10 × stop none/3 ATR). All 16 profitable on validation; validation PF ranges from 1.78 to 6.71. Level 5 is highest (6.71) but has only 48 trades. The edge is broad, not one lucky point.
8. **Market conditions where it works and where it fails:**
   - Works: bull regime (17 symbols, all periods: 561 trades PF 1.93) and sideways regime (175 trades PF 2.50). Large-cap stocks and ETFs in a long-term uptrend.
   - Fails: bear regime, SPY below a falling SMA50 (63 trades PF 0.46; core bear PF 0.40 dev / 0.33 val). High volatility (8 trades PF 0.42).
   - Half-years: PF above 1 in 8 of 9 half-years. 2025H1 0.82 (crash), 2025H2 2.94, 2026H1 1.60, 2026H2 1.69.
   - **Weaknesses:**
     - Bear-market PF about 0.4.
     - Last 60 days (Sep 14 – Dec 7 2026) are negative: 40 trades, PF 0.62, 57.5% wins.
     - Needs regime awareness.
     - No default stop; the worst single trade was −25%.
     - Average loss is larger than average win (offset by about 70% winners).
     - Few trades per symbol: 14–39, about 5–8 a year.
     - Overnight gap risk; needs 200 daily bars.
   - Regime definitions: bull = prior-day SPY close above a rising SMA50; bear = below a falling SMA50; sideways = otherwise.
9. **Pine source filename and version:** `PKR_C_RSI2_Pullback_Daily.pine`, v1 (Pine v5; covers C, C-G gate input, and optional stop input). In /workspace/overnight_research/pine/. TradingView test plan: /workspace/overnight_research/tv_test_plan.md.
10. **Current status:** Validated (Python + TradingView normal candles, validation period); not yet paper traded.

**TradingView check on daily Candles (2026-12-08, results in /workspace/overnight_research/TV_RESULTS.md; script compiled unmodified):**

| Symbol | TV dev trades / PF | Python dev trades / PF | TV validation trades / PF / win % |
|---|---|---|---|
| SPY | 40 / 2.15 | 37 / 2.58 | 26 / 1.68 / 73% |
| NVDA | 39 / 1.92 | 34 / 3.22 | 21 / 1.28 / 71% |
| TSLA | 28 / 1.19 | 21 / 1.10 | 13 / 2.70 / 69% |
| AVGO | 46 / 2.64 | 39 / 3.52 | 18 / 1.95 / 56% |
| AAPL | 40 / 1.63 | 31 / 1.51 | 24 / 2.62 / 71% |
| NBIS | 2 / n/a | – | 23 / 3.35 / 74% |
| **Pooled** | **195 / 1.76** (5 symbols: 193 / 1.76) | **162 / 2.02** | **125 / 2.40 / 69.6%** |

- Validation: TV pooled PF 2.40 vs Python 2.29; every symbol profitable; trade counts match.
- Pooled TV PF is solved from each symbol's net P&L and PF: gross loss = net / (PF − 1), gross profit = PF × gross loss.
- Dev discrepancy cause: SMA200 warm-up. Python's daily data starts 2021-12-08, so its SMA200 exists only from 2022-09-23 and Python has no dev signals before then. TradingView's chart has years of earlier history, so its SMA200 is ready from the window start.
  - A check with 10 years of data to warm up the SMA200 reproduces TradingView's dev: 193 trades, PF 1.77.
  - The extra 30 trades, Dec 2021 – Sep 2022 (2022 bear market), had PF 1.07, which pulls the dev PF down.
  - This is a data-start difference, not a logic difference. Nothing was re-tuned.

**Phase 2 robustness appendix (2026-12-08; data 2000–2026, slippage on as-traded prices; baseline unchanged).**
Periods: dev 2021-12-08 → 2025-06-30 (17 symbols); holdout A 2005 → 2021-12-07 (same 17 symbols, untouched); holdout B = 15 never-used symbols (UNH, HD, LLY, CAT, KO, PG, WMT, JNJ, CVX, BA, DIS, MRK, HON, PEP, ORCL), 2005–2026; seen validation 2025-07 → 2026-12.
Caution: the 17-symbol universe was picked in 2026 (survivorship bias in holdout A); holdout B is the more neutral test.

Each variant changes one setting from the baseline:

| Variant | Dev PF (n) | Holdout A PF (n) | Holdout B PF (n) | Seen val PF |
|---|---|---|---|---|
| baseline | 1.55 (565) | 1.47 (2729) | 1.12 (3266) | 1.95 |
| rsi<5 | 1.41 (205) | 1.69 (989) | 1.35 (1193) | 3.27 |
| rsi<10 | 1.52 (397) | 1.47 (1923) | 1.18 (2300) | 2.26 |
| rsi<20 | 1.45 (697) | 1.47 (3410) | 1.07 (4092) | 1.62 |
| rsi<25 | 1.38 (823) | 1.39 (4035) | 1.06 (4837) | 1.49 |
| trend=sma150 | 1.59 (546) | 1.47 (2566) | 1.12 (3067) | 2.14 |
| trend=ema200 | 1.46 (575) | 1.49 (2776) | 1.09 (3293) | 2.06 |
| trend=sma100 | 1.67 (503) | 1.41 (2350) | 1.13 (2848) | 1.75 |
| trend=sma200up | 1.43 (522) | 1.49 (2553) | 1.15 (2996) | 1.77 |
| trend=none | 1.49 (977) | 1.34 (4093) | 1.14 (5451) | 1.55 |
| exit=sma3 | 1.61 (627) | 1.47 (3014) | 1.06 (3615) | 1.57 |
| exit=sma4 | 1.81 (596) | 1.46 (2833) | 1.11 (3402) | 1.57 |
| exit=sma7 | 1.57 (533) | 1.5 (2603) | 1.12 (3090) | 1.99 |
| exit=sma10 | 1.62 (520) | 1.45 (2553) | 1.14 (3035) | 1.97 |
| exit=rsi70 | 1.65 (528) | 1.56 (2577) | 1.13 (3058) | 2.07 |
| maxhold=5 | 1.47 (602) | 1.33 (2862) | 1.07 (3431) | 1.67 |
| maxhold=7 | 1.39 (573) | 1.45 (2767) | 1.1 (3331) | 1.85 |
| maxhold=15 | 1.45 (559) | 1.53 (2720) | 1.14 (3250) | 2.06 |

- Every variant stays above PF 1.3 on holdout A and above 1.0 on holdout B. Baseline holdout A: 2729 trades, PF 1.47, 65.2% wins, exp +0.47%. Holdout B: 3266 trades, PF 1.12, 62.7% wins, exp +0.10%.
- Regime (SPY SMA200 definition, all periods, 17 + B symbols): bull 5762 trades PF 1.40; sideways 651, PF 1.10; bear 450, PF 1.26. Under this definition bear is not the weak spot; the phase-1 bear weakness (SPY below a falling SMA50) is a shorter-term condition.
- VIX (prior day): <15 PF 1.18; 15–20 1.47; 20–30 1.34; ≥30 1.74 (295 trades). Works best when fear is elevated; weakest in very calm markets.
- Sector: Comm 1.84, Tech 1.45, ConsDisc 1.44, Index 1.36, Health 1.26, Financial 1.25, Staples 1.10, Industrial 1.06, Energy 0.96 (fails).
- Entry gap: big gap-down entries (< −1%) do best (PF 1.9–2.2); gap-up entries 1.14–1.30. Overnight gap risk is real: worst single trades −22% to −28% in every period.
- ATR stop from entry (2/2.5/3/4/5×): every stop lowered PF (holdout A 1.28/1.31/1.34/1.35/1.42 vs 1.47) and did not reduce the worst loss (gaps go through stops). At 3×: holdout A 270 stops, 14 cut trades that would have recovered to winners, 16 prevented losses more than 5 points worse. **Rejected as a default** (see PKJ-032).
- Bear filter: SPY SMA50 rising, chosen on dev, improves holdout A to PF 1.64 (2308 trades) and B to 1.15 (see PKJ-025).

**Variants:** PKJ-002 (H1) and PKJ-003 (C-G). They are variants of this one edge, not independent strategies.

---

## PKJ-002 — C's setup executed on a 60m chart (H1)

1. **Strategy name and category:** Daily RSI-2 setup traded on a 60m chart. Category: swing mean reversion, C variant. Long only.
2. **Exact entry and exit rules:**
   - Setup: the prior completed day had close > daily SMA200 AND daily RSI(2) < 15.
   - Entry: on the close of the first regular-hours 60m bar of the setup day, buy at the next bar's open (10:30 ET).
   - Exit: on the close of the last regular-hours bar of a day, if the close > SMA5 of daily closes, sell at the next open. Max hold 60 bars.
   - No stop, as in C.
3. **Indicators and parameters:** daily SMA 200, daily RSI 2 level 15, exit SMA5 (4 prior daily closes plus today's close), max 60 bars, 10% of equity.
4. **Development and validation periods:** development Jan 10 2024 – Jun 2025; validation Jul 1 2025 – Dec 7 2026.
5. **Results by symbol and timeframe** (60m; trades / PF):

   | Symbol | Development | Validation |
   |---|---|---|
   | AAPL | 19 / 1.36 | 24 / 3.23 |
   | AVGO | 23 / 3.51 | 18 / 1.83 |
   | NVDA | 18 / 1.77 | 21 / 1.70 |
   | SPY | 24 / 5.01 | 26 / 1.57 |
   | TSLA | 12 / 1.78 | 14 / 2.14 |
   | NBIS | – | 21 / 3.19 |

   On 15m/30m only the 60-day window exists: 14 trades, losing PF 0.28–0.50, which matches C's recent drawdown.
6. **Profit factor, win rate, expectancy and drawdown:** development 96 trades, PF 2.17, 72.9% wins, exp +1.36%. Validation 124 trades, PF 2.46, 68.5% wins, exp +1.66%, max DD 3.6%, 6/6 symbols profitable.
7. **Parameter robustness:** entering on a VWAP cross instead of the 10:30 open was no better (development 1.98, validation 2.34).
8. **Market conditions where it works and where it fails:** same as C. It failed in the most recent 60 days on 15m/30m data.
9. **Pine source filename and version:** `PKR_H1_RSI2_Setup_60m.pine`, v1 (Pine v5).
**TradingView check on 60m Candles, RTH (2026-12-08; script compiled unmodified; Basic plan 60m history starts about Jan 2 2024):**

| Symbol | Dev trades / PF / win % | Val trades / PF / win % |
|---|---|---|
| NVDA | 18 / 1.79 / 72% | 21 / 1.69 / 76% |
| TSLA | 12 / 1.79 / 67% | 14 / 1.94 / 57% |
| AVGO | 23 / 3.42 / 87% | 18 / 1.97 / 56% |
| AAPL | 19 / 1.40 / 63% | 24 / 3.28 / 75% |
| SPY | 24 / 5.47 / 79% | 26 / 1.69 / 73% |
| NBIS | 2 / n/m | 23 / 3.48 / 74% |
| **Pooled** | **96 / 2.19 / 75% (5 symbols)** | **126 / 2.59 / 69.8% (6 symbols); 103 / 2.00 without NBIS** |

- H1 vs daily (both TradingView, validation): 126 vs 125 trades, PF 2.59 vs 2.40; without NBIS, 2.00 vs 1.82. Same signals and exits; only the entry is later (10:30 ET 60m open instead of the 9:30 daily open). Costs per trade are identical (same commission and slippage, same trade count). NBIS supplies most of the validation profit in both.
- H1's development sample is short (2024–mid 2025 only, because of the 60m history cap), so the daily version stays the main research version.

10. **Current status:** Validated (Python + TradingView normal candles); not yet paper traded.

---

## PKJ-003 — C plus no-bear regime gate (C-G)

1. **Strategy name and category:** Daily RSI-2 pullback with a no-bear market gate. Category: swing mean reversion + regime filter, C variant. Long only.
2. **Exact entry and exit rules:** C's rules, but skip entries when SPY's close is below its SMA50 AND that SMA50 is lower than 10 days earlier. Exits unchanged.
3. **Indicators and parameters:** C's parameters plus SPY SMA50 and its 10-day slope.
4. **Development and validation periods:** same as C.
5. **Results by symbol and timeframe** (daily, validation, trades / PF): AAPL 2.51, AVGO 1.96, NBIS 3.20, NVDA 4.11, SPY 2.47, TSLA 2.39. Out-of-universe 11 symbols: development 309 trades PF 1.61 (9/11); validation 163 trades PF 1.89 (9/11).
6. **Profit factor, win rate, expectancy and drawdown:** core development 150 trades, PF 2.35, 74.7% wins. Core validation 114 trades, PF 2.89, 71.9% wins, exp +1.76%, max DD 2.8%, 6/6 symbols.
7. **Parameter robustness:** not grid-tested; inherits C's stable neighbourhood.
8. **Market conditions where it works and where it fails:** designed for bull and sideways markets; sits out bear regimes. Gate evidence was visible in development alone (core bear 12 trades PF 0.40; extra bear 25 trades PF 0.59).
   - **Flag:** the gate was partly informed by validation data, because it was added after seeing the full-sample regime table. Its validation number isn't fully clean.
**TradingView check on daily Candles (2026-12-08; gate ON):**

| Symbol | TV dev trades / PF | TV validation trades / PF / win % |
|---|---|---|
| SPY | 37 / 2.91 | 24 / 2.69 / 75% |
| NVDA | 36 / 1.79 | 19 / 4.02 / 79% |
| TSLA | 25 / 1.32 | 12 / 2.94 / 75% |
| AVGO | 39 / 2.11 | 18 / 1.95 / 56% |
| AAPL | 32 / 2.17 | 20 / 2.61 / 75% |
| NBIS | – | 22 / 3.35 / 77% |
| **Pooled** | **169 / 1.79** (Python dev 150 / 2.35) | **115 / 3.05** (Python val 114 / 2.89) |

- Validation confirms Python (TV 3.05 vs Python 2.89). The dev gap has the same SMA200 warm-up cause as PKJ-001.
- **Phase 2 untouched check:** holdout A (2005–2021) PF 1.67 (2409 trades) vs baseline 1.47; holdout B 1.15 vs 1.12. That is independent evidence for this gate, but the SPY SMA50 rising filter (PKJ-025), chosen on dev only, does as well (A 1.64) and is the recommended one.
9. **Pine source filename and version:** `PKR_C_RSI2_Pullback_Daily.pine`, v1, with input "No-bear gate (C-G)" ON.
10. **Current status:** Validated (Python + TradingView normal candles, validation period); not yet paper traded (flag: gate partly informed by validation).

---

## PKJ-004 — Gap ≥2% go/fade + first-30-min range break, 2R (E)

1. **Strategy name and category:** Gap and go / gap fade on a break of the first 30-minute range. Category: intraday gap / opening-range. Long and short.
2. **Exact entry and exit rules:**
   - Gap = today's open / prior close − 1.
   - Gap up ≥2% and close above the 30-min opening-range high → long (go). Gap up ≥2% and close below the opening-range low → short (fade). Mirror for gap down.
   - Window: after the opening range, before 12:00 ET. One trade a day.
   - Entry next bar open. Stop at the opposite side of the opening range, capped between 0.5 and 2.5 ATR. Target 2R. Flat at the close.
3. **Indicators and parameters:** gap 2%, opening range 30 min, target 2R, ATR 14.
4. **Development and validation periods:** 60m development Jan 2024 – Jun 2025; validation Jul 2025 – Dec 7 2026.
5. **Results by symbol and timeframe:** 60m validation 6/7 symbols profitable. Same idea on 15m: validation PF 0.66 (55 trades). 30m: validation PF 0.78 (51 trades).
6. **Profit factor, win rate, expectancy and drawdown:** 60m development 184 trades, PF 1.27, 51.6% wins, exp +0.20%, 6/6 symbols, max DD 2.3%. Validation 207 trades, PF 1.08, 50.7% wins, exp +0.07%, max DD 2.8%.
7. **Parameter robustness:** gap 1/2/3%, go/fade/both, exit EOD/trail/2R tested; best is gap 2% both with 2R.
8. **Market conditions where it works and where it fails:** small edge on 60m only; not enough after costs on shorter timeframes.
9. **Pine source filename and version:** none written.
10. **Current status:** Discovered / near-miss (below the PF ≥ 1.2 bar).

---

## Phase 2 entries (2026-12-08)
Common setup: daily data 2000–2026 (yfinance); next-open fills; 0.04% commission + max(0.02%, $0.02 as-traded) slippage per side; 10% of equity per trade. Dev 2021-12-08 → 2025-06-30; holdout A 2005 → 2021-12-07 (17 symbols); holdout B 15 new symbols 2005–2026; seen val 2025-07 → 2026-12. Scripts in /workspace/overnight_research/phase2/.

### PKJ-025 — PKJ-001 paper-trading configuration (baseline + SPY SMA50 rising filter)
1. **Name and category:** PKJ-001 with a market filter. Swing mean reversion + regime filter. Long only.
2. **Entry and exit rules:** PKJ-001 baseline (close > SMA200, RSI(2) < 15, buy next open; sell next open when close > SMA5 or after 10 bars). Entries only when SPY's SMA50 is above its value 10 trading days earlier, on the signal day. No stop by default.
3. **Indicators and parameters:** RSI 2 / 15, SMA 200, SMA 5, max hold 10, SPY SMA50 with a 10-day slope.
4. **Periods:** filter chosen on dev only, among 8 candidates; rule declared beforehand: keep ≥60% of trades, PF above baseline, rank by net return. Holdouts evaluated once.
5. **Results by symbol and timeframe:** daily. Core 5 (SPY, NVDA, AAPL, AVGO, TSLA): holdout A 698 trades PF 1.54 (AAPL 1.75, AVGO 1.80, NVDA 1.09, SPY 1.52, TSLA 1.97); dev 168 trades PF 1.90; seen val 94 trades PF 2.62.
6. **PF, win rate, expectancy, drawdown:** 17 symbols: dev 496 trades PF 1.64; holdout A 2308 trades PF 1.64; seen val 273 trades PF 2.39. Holdout B 2702 trades PF 1.15. Portfolio alone (32 symbols, $10k per position, max 10 positions, 2005–2026): CAGR 4.8%, max DD 8.2%, Sharpe 0.90.
7. **Parameter robustness:** the PKJ-003 gate (a related idea) gives holdout A 1.67, so the result doesn't hinge on the exact filter. Baseline variants are all robust (see the PKJ-001 appendix).
8. **Works / fails:** cuts slow bear markets (2008 PF 4.03 on 45 trades vs 0.41 on 120 without). Does NOT help in fast crashes (2018 Q4 0.26, 2020 Feb–Apr 0.31) or in 2022 (0.52 vs 0.86): the filter reacts too slowly. Weak on energy and defensive stocks.
**TradingView check on daily Candles, defaults (2026-12-08; compiled unmodified; source TV_RESULTS.md "Phase 2 paper config"):**

| Symbol | TV dev trades / PF / win % | TV val trades / PF / win % |
|---|---|---|
| SPY | 37 / 2.91 / 73% | 24 / 2.69 / 75% |
| NVDA | 36 / 2.01 / 75% | 19 / 4.02 / 79% |
| AAPL | 32 / 2.17 / 75% | 20 / 2.61 / 75% |
| TSLA | – | 12 / 2.94 / 75% |
| AVGO | – | 18 / 1.95 / 56% |
| NBIS | – | 22 / 3.35 / 77% |
| **Pooled** | **SPY + NVDA 2.13** | **115 trades / 3.05 (6 symbols); 2.76 excluding NBIS** |

- The validation rows are identical to the earlier phase-1 C-G TradingView rows: the PKJ-003 gate and the SMA50-rising filter removed the same trades in this window.

**Cost-model error and correction (2026-12-08, TradingView full history):**
- **Error:** v1 Pine used `slippage=2`, a fixed 2 ticks ($0.02) per side. Old split-adjusted prices are tiny (NVDA was under $1 before about 2016), so $0.02 was a huge percentage cost. Full-history NVDA 1D under v1 showed 243 trades, PF 0.071, −77.55%, max DD 80.41%, with margin calls. That result is invalid.
- **Affected results:** the earlier TradingView tests above ran only from 2021 onward, at higher prices, so they were affected much less. They were not re-run.
- **Correction:** this is the same issue as the Python fixed-$ slippage bug fixed in phase 1. Costs are now a percentage of price: `commission_type=strategy.commission.percent, commission_value=0.06, slippage=0`. That is 0.04% commission plus 0.02% slippage per side, matching the Python minimums. Keep this exact cost configuration.

**TradingView full-history check, corrected costs (v2, daily Candles, defaults, 10% of equity, $100k):**

| Symbol | Period | Trades | PF | Net | Max DD | Win % | Margin calls |
|---|---|---|---|---|---|---|---|
| NVDA | 1999-01-22 to 2026-12-07 | 243 | 1.291 | +$12,358 (+12.36%) | $7,484 (7.38%) | 56.79% (138/243) | none |
| SPY | full history to 2026-12-07 | 344 | 2.097 | +$13,153 (+13.15%) | $1,470 (1.35%) | 72.97% (251/344) | none |

- **Run details:** a single run each, on unsaved scripts. Low net returns reflect 10% sizing on a single symbol. Screenshot: phase2/tv_pkj025_setup_v2.png.
- **Other research scripts:** the other research Pine files (phase 1–3) still use `slippage=2`. They are intentionally unchanged for now and will be standardized to percent costs when research resumes.

9. **Pine source filename and version:** current `PKR_PKJ025_Daily_Swing.pine`, v2 (Pine v5; title "PKR PKJ-025 Daily Swing (RSI2 + SPY filter)"; corrected percent costs; sha256 025013a8fd9c113e33bf3dd0909e4923a5390ea0bca2d42a5bdf9ce07773f997). Earlier: `PKR_PKJ001_Paper_Daily.pine`, v1 (Pine v5, fixed 2-tick slippage). Default filter "SPY SMA50 rising"; options PKJ-003 or None; optional ATR stop from entry (default off). In /workspace/overnight_research/phase2/pine/.
10. **Current status:** Validated (Python holdouts + TradingView normal candles); recommended paper-trading config; not yet paper traded.

### PKJ-026 — RS rotation (N4)
1. **Name and category:** Weekly relative-strength rotation. Momentum / relative strength. Long only. Rationale: price momentum (stocks that led over 6 months tend to keep leading) is a different edge from short-term mean reversion.
2. **Entry and exit rules:** on the last trading day of each week, rank the universe by 126-day return. Buy next open if rank ≤ 5 and close > SMA50. Sell next open if rank > 10 at a weekly rebalance, or on any daily close below SMA50.
3. **Indicators and parameters:** 126-day rate of change, top 5 / drop at 10, SMA 50. Grid tested on dev: lookback 63/126 × top 3/5.
4. **Periods:** see the phase-2 common setup.
5. **Results by symbol and timeframe:** daily. Holdout A, 17 symbols: 616 trades PF 3.08, inflated by survivorship (NVDA, TSLA, AMD, NFLX). Holdout B: 893 trades PF 1.23, 9/15 symbols profitable. On the 32-symbol list: holdout A 738 trades PF 2.32; seen val 63 trades PF 0.88.
6. **PF, win rate, expectancy, drawdown:** dev 138 trades PF 2.85, 43.5% wins. Holdout B 31.9% wins, exp +0.48%, max DD 13.8% (10% sizing). Few large winners and many small losers.
7. **Parameter robustness:** dev PF 2.04–2.92 across all 4 settings.
8. **Works / fails:** works in persistent trends (2015–16 PF 2.96; 2020 rebound 9.8). Fails in sharp reversals: 2018 Q4 0.06, 2022 0.83, seen val (Nov 2026 AI selloff) 0.88. Daily P&L correlation with PKJ-025 is 0.41, so it is a genuine complement.
**TradingView check on daily Candles, chart symbol only, validation window (2026-12-08; compiled unmodified; source TV_RESULTS.md "Phase 2 N4"):**

| Symbol | Trades | Win % | PF |
|---|---|---|---|
| SPY | 0 | – | – |
| NVDA | 5 | 20 | 0.10 |
| TSLA | 4 | 0 | 0 |
| AVGO | 3 | 33 | 0.98 |
| AAPL | 2 | 50 | 0.27 |
| NBIS | 7 | 29 | 3.27 |
| **Pooled** | **21** | | **1.58; 0.37 excluding NBIS** |

- A single-chart TradingView test can't validate a portfolio rotation: it trades one symbol at a time, and the samples are 0–7 trades per symbol. This check is inconclusive either way.
- Python, 32-symbol list: holdout A 738 trades PF 2.32; seen val 63 trades PF 0.88. A portfolio-level paper test is needed.

9. **Pine source filename and version:** `PKR_N4_RS_Rotation_Daily.pine`, v1 (Pine v5; 32 request.security calls; rebalances on Friday close, which differs from Python only in holiday weeks).
10. **Current status:** Passed screening (Python); TV single-chart check inconclusive; needs portfolio-level paper test.

### PKJ-027 — Regime-aware trend breakout (N6)
1. **Name and category:** 100-day breakout in a healthy market. Trend breakout + regime filter.
2. **Entry and exit rules:** SPY > SMA200 and SPY SMA50 rising; stock close > prior 100-day high and > SMA200 → buy next open. Initial stop = signal close − 3 ATR. Exit when close < EMA20 (next open), max 60 bars.
3. **Indicators and parameters:** 100-day high, SMA 200, EMA 20, ATR 14; SPY SMA200 / SMA50.
4. **Periods:** phase-2 common setup.
5. **Results by symbol and timeframe:** core 5, holdout A: 229 trades PF 2.92 (SPY 1.04, TSLA 7.10); seen val 27 trades PF 0.27.
6. **PF, win rate, expectancy, drawdown:** dev 140 trades PF 2.75; holdout A 732 trades PF 1.88*; holdout B 767 trades PF 1.18, 38.7% wins, max DD 10.8%.
7. **Parameter robustness:** dev 2.49–2.75 across 4 settings.
8. **Works / fails:** works in steady bull trends. Fails in 2008 (0.00), 2018 Q4 (0.02), 2020 crash (0.02) and seen val. Correlation 0.69 with PKJ-026.
9. **Pine source filename and version:** none (not selected).
10. **Current status:** Passed screening; not selected (overlaps PKJ-026).

### PKJ-028 — Pullback to EMA20 in an established trend (N2)
1. **Name and category:** Trend pullback with reclaim.
2. **Entry and exit rules:** EMA20 > EMA50 > SMA200 and close > SMA200; low touches EMA20, close back above EMA20 and above the open → buy next open. Stop = signal low − 0.5 ATR. Exit when close < EMA50, max 40 bars.
3. **Indicators and parameters:** EMA 20/50, SMA 200, ATR 14 (grid: anchor EMA20/EMA50 × max hold 20/40).
4. **Periods:** phase-2 common setup.
5. **Results by symbol and timeframe:** holdout B 8/15 symbols profitable.
6. **PF, win rate, expectancy, drawdown:** dev 258 trades PF 1.38; holdout A 1325 trades PF 1.65*; holdout B 1613 trades PF 1.13, 26% wins; seen val 1.38.
7. **Parameter robustness:** dev 1.09–1.38.
8. **Works / fails:** bull trends only; fails 2008 (0.24), 2018 Q4 (0.10), 2020 (0.16). Correlation 0.75 with PKJ-026.
9. **Pine source filename and version:** none.
10. **Current status:** Passed screening (weak); not selected.

### PKJ-029 — Volatility squeeze then breakout (N3)
1. **Name and category:** Volatility contraction then expansion.
2. **Entry and exit rules:** 5-day average range < 0.6 × 50-day average ATR within the last 3 days, then close > prior 7-day high and > SMA50 → buy next open. Stop = prior 7-day low. Exit when close < EMA20, max 20 bars.
3. **Indicators and parameters:** range averages, ATR 14, SMA 50, EMA 20 (grid: NR7 vs squeeze × max hold 10/20).
4. **Periods:** phase-2 common setup.
5. **Results by symbol and timeframe:** holdout B 9/15 symbols profitable.
6. **PF, win rate, expectancy, drawdown:** dev 106 trades PF 2.51; holdout A 558 PF 1.57*; holdout B 513 PF 1.21, 39% wins; seen val 37 trades PF 0.39.
7. **Parameter robustness:** dev 1.38–2.51 (NR7 variant has more trades and lower PF).
8. **Works / fails:** small sample; failed the recent period.
9. **Pine source filename and version:** none.
10. **Current status:** Discovered / watch.

### PKJ-030 — IBS mean reversion (N1) — Rejected
1. **Name and category:** IBS < 0.1 above SMA200. Mean reversion.
2. **Rules:** buy next open when close > SMA200 and (close − low)/(high − low) < 0.1; exit next open when close > prior high, max 5 bars.
3. **Parameters:** IBS 0.1 / 0.2; exit IBS > 0.7 or close > prior high.
4. **Periods:** phase-2 common setup.
5. **Results:** holdout A 3117 trades PF 1.42*; holdout B 3800 PF 1.04 (11/15 symbols).
6. **Metrics:** dev 706 trades PF 1.54; seen val 1.45; worst trade −33%.
7. **Robustness:** dev 1.11–1.54.
8. **Conditions:** same market moments as PKJ-001, so it adds no diversification.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** near break-even on holdout B; duplicates PKJ-001.
- **Don't repeat:** second daily mean-reversion signals that fire on the same dips as PKJ-001.

### PKJ-031 — Capitulation volume reversal (N5) — Rejected
1. **Name and category:** Volume spike ≥2–3× the 50-day average with a down move ≥1.5 ATR, then close above the spike-day high within 3 days. Volume reversal.
2. **Rules:** buy next open; stop below the spike low; exit when close > SMA10, max 10 bars.
3. **Parameters:** volume multiple 2/3; optional SMA200 filter.
4. **Periods:** dev only.
5. **Results:** dev 1–18 trades, PF 0.19–0.73.
6. **Metrics:** losing, tiny sample.
7. **Robustness:** n/a.
8. **Conditions:** too rare on large caps.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** too few trades and losing on dev.
- **Don't repeat:** capitulation-spike reversals on mega caps without a much larger universe.

### PKJ-032 — PKJ-001 with an initial ATR stop — Rejected as default
1. **Name and category:** Stop at entry − k × ATR(14), k = 2/2.5/3/4/5. Risk overlay.
2. **Rules:** PKJ-001 plus the stop; gap-through fills at the open.
3. **Parameters:** k as above.
4. **Periods:** dev, holdout A, holdout B, seen val.
5. **Results (PF, no stop → 2/2.5/3/4/5×):** dev 1.55 → 1.27/1.29/1.32/1.45/1.51; holdout A 1.47 → 1.28/1.31/1.34/1.35/1.42; holdout B 1.12 → 1.03/1.05/1.06/1.07/1.07; seen val 1.95 → 1.68/1.75/1.77/1.89/2.00.
6. **Metrics:** worst loss not reduced (holdout A −27% to −39% with stops vs −28.5% without); max DD equal or worse. Stopped-out trades often re-enter on a new signal and lose again.
7. **Robustness:** consistent across all periods.
8. **Conditions:** losses come from overnight gaps, which stops cannot prevent.
9. **Pine:** optional input in `PKR_PKJ001_Paper_Daily.pine` (default 0 = off).
10. **Status:** Rejected as default.
- **Reason rejected:** lowers PF everywhere without cutting catastrophic losses.
- **Don't repeat:** tight ATR stops on short-term mean reversion; control risk through position size instead.

### PKJ-033 — Other bear filters for PKJ-001 — Rejected on dev
1. **Name and category:** Regime filters. Dev results (trades kept / PF; baseline 565 / 1.55): SPY > SMA200 88% / 1.47; SPY > SMA200 & SMA50 > SMA200 84% / 1.46; VIX < 30 99% / 1.53; breadth ≥40% of 9 sector ETFs above SMA50 73% / 1.55; stock 52-week drawdown > −30% 98% / 1.51; not-bear (SPY SMA200 regime) 94% / 1.53.
2–9. Same PKJ-001 rules plus the filter; dev only; no Pine.
10. **Status:** Rejected on dev.
- **Reason rejected:** no PF improvement on dev.
- **Don't repeat:** VIX caps or long-term SPY SMA200 filters for this strategy; it does fine in high VIX.

---

## Phase 3 entries (2026-12-08): complements to PKJ-025
Common to all entries:
- **Periods:** dev 2021-12-08→2025-06-30 (tuned); holdout A 2005→2021-12-07 on U17 or the ETF set (checked once); holdout B on 15 new stocks (INTC, CSCO, QCOM, TXN, MCD, NKE, SBUX, LOW, GS, BAC, AMGN, ABT, MMM, UPS, T), or a new ETF set where noted, 2005–2026 (checked once); "seen" = 2025-07 onward.
- **Costs and fills:** phase-2 costs, next-open fills, 10% per position. PF is trade-level.
- **Portfolio:** "Portfolio" = PKJ-025 plus the sleeve, 2005–2026; corr = monthly P&L correlation with PKJ-025. PKJ-025 alone: CAGR 5.0%, MDD 7.6%, Sharpe 0.98.
- **Files:** scripts and results in /workspace/overnight_research/phase3/ (fam3.py, port3.py, results/), report in phase3/REPORT.md.

### PKJ-034 — R1 Sector ETF rotation (monthly, SPY filter) — Passed holdouts (Python); not yet TV/paper tested
1. **Name and category:** R1, sector momentum rotation (portfolio).
2. **Entry and exit rules:** on the last trading day of the month, rank the 9 SPDR sector ETFs by 63-day return. Hold the top 2 while SPY > SMA200, otherwise cash. Trades fill at the next open.
3. **Indicators and parameters:** lookback 63 days, top 2. Grid {63, 126, 252} × {2, 3}.
4. **Periods:** see common.
5. **By symbol and timeframe:** daily. A 7/9 sectors profitable; B (B3 stocks) 11/15.
6. **PF, win %, expectancy, drawdown:**
   - dev 1.98 (30 trades)
   - A 1.92 (170 trades), win 59%, expectancy +1.5%/trade
   - B 1.51 (224 trades)
   - seen 2.88
7. **Parameter robustness:** dev neighbours 1.25–1.69 (neighbourhood 1.40). All 6 cells have PF > 1. Sub-periods: A 2005–12 2.08, 2013–21 1.82; B 1.87 / 1.32.
8. **Conditions:** monthly corr 0.37 with PKJ-025. Portfolio CAGR 5.6%, MDD 8.0%, Sharpe 0.98.
9. **Pine:** phase3/pine/PKR_R1_Sector_Rotation.pine. A single chart is partial; run all 9 sectors and sum.
10. **Status:** Passed holdouts (Python). Strongest ETF candidate; small dev sample. Not yet TV/paper tested.


#### Update 2026-12-08 (phase 4 independent validation). Added during knowledge-base reconciliation, 8 December 2026.
*Method note:* research-only, machine-specific. Scripts/outputs: F:\pk-pine-research\phase4\ (lib4.py, r1.py, r1b.py, r2.py, r1_report.txt, r2_report.txt, nasdaq_alt.csv).
- Reused: F:\pk-research\overnight\panel.npz (Yahoo adjusted OHLCV incl. delisted names, PIT S&P 500 membership matrix) + o_lib. phase2 p2lib.py is not on this laptop, so the portfolio sim was re-implemented (lib4.run); baseline reproduces phase 3 (A PF 2.00 vs 1.92 reported).
- No lookahead: signal at close of last trading day, fill at next open; membership as of signal day. No IBKR, no PKJ-025/universe/intraday changes.
- Sim: full capital in N equal slots (not the 10%-per-position portfolio view of phase 3), per-side cost 0.06% (ETFs) / 0.08–0.17% tiered (stocks).

##### Baseline by period (0.06%/side)
| Period | PF | CAGR | MDD | trades | win | expectancy |
|---|---|---|---|---|---|---|
| **2001–2004 untouched** (never used for R1) | 5.10 | 8.5% | 7.2% | 18 | 78% | +3.84% |
| A 2005–2021-12 | 2.00 | 8.5% | 22.2% | 176 | 61% | +1.77% |
| dev 2021-12–2025-06 | 2.02 | 7.0% | 14.2% | 31 | 39% | +1.85% |
| seen 2025-07– | 1.50 | 6.9% | 15.1% | 15 | 33% | +1.31% |
| FULL 2001– | 1.96 | 8.2% | 22.2% | 240 | 58% | +1.90% |
Benchmarks FULL: SPY buy&hold 8.8% / MDD 55.2%; EW 9 sectors 9.5% / 52.5%. 2001–2004: SPY 0.0% / MDD 42.0%.
##### Sensitivity (FULL 2001–, 30 cells: lookback 21/42/63/126/252d × top 1/2/3 × SMA 150/200)
- PF>1 in 30/30 cells (min 1.28, median 1.90, max 2.87). Untouched 2001–2004: PF>1 in 28/30 (the 2 failures are 21d and 42d lookback, top-1, SMA150, PF 0.99 and 0.94; small n 14–19).
- Lookbacks 2m (42d) is the weakest (PF 1.28–1.92); 3m/6m/12m all 1.67–2.87. Top-2 vs top-3 similar; top-1 noisier. SMA150 vs 200: similar PF, SMA150 has higher MDD in 2001–04.
- Full grid is in r1_report.txt section 2.
##### Rebalance day (signal on nth trading day, n=1..21 + last)
FULL PF 1.60–2.19, CAGR 5.5–9.0%, MDD 20.4–37.4%. Timing luck matters: the "last day" choice has the second-lowest MDD (22.2%) of the 12 offsets tested (median ~28%). The untouched-period PF swings 1.29–5.10.
##### Costs (per side)
0% PF 2.06 / CAGR 8.8% · 0.06% 1.96 / 8.2% · 0.10% 1.90 / 7.8% · 0.20% 1.75 / 6.9% · 0.30% 1.62 / 5.9% · 0.50% 1.39 / 4.0% (MDD 21→30%). ~9 round trips/year. Survives 0.5%/side.
##### Walk-forward (annual re-pick of best 5y Sharpe among 30 cells, OOS 2006–2026)
OOS: PF 1.87 (n 191), CAGR 7.6%, MDD 25.8%, Sharpe 0.56 vs fixed 63/2/200: 8.3% / 22.2% / 0.62. Picking parameters adds nothing; the fixed cell is as good as the walk-forward choice.
##### Alternate data (Nasdaq.com historical API, price-only, 2017-11→2026-11)
Daily returns within 0.3 pt of Yahoo on 98.7% of ETF-days (1 pt: 99.9%). Same monthly top-2 set in 103/109 months, same SPY-filter decision 108/109. Nasdaq PF 2.05 / CAGR 9.5% / MDD 21.3% vs Yahoo PF 1.89 / 8.8% / 21.1%. Data source is not the driver. (Stooq was blocked by a bot check; not circumvented.)
##### Decomposition (important)
| Period | R1 CAGR / MDD | SPY>SMA200 timing only | EW 9 sectors + same filter |
|---|---|---|---|
| 2001–2004 | 8.5% / 7.2% | 6.4% / 7.5% | 7.9% / 6.1% |
| 2005–2021 | 8.5% / 22.2% | 9.9% / 22.9% | 9.7% / 23.9% |
| dev | 7.0% / 14.2% | 2.6% / 25.9% | 1.8% / 20.1% |
| seen | 6.9% / 15.1% | 5.8% / 11.5% | 12.0% / 7.2% |
| FULL | 8.2% / 22.2% | 8.1% / 25.9% | 8.4% / 23.9% |
##### Verdict R1
Robust and not data/parameter/cost-fragile (positive in the untouched 2001–04 holdout, 30/30 grid cells, walk-forward, an alternate source). But the edge is the SPY>SMA200 filter, not the sector pick: FULL CAGR 8.2% vs 8.1% SPY-timing-only vs 8.4% equal-weight sectors with the filter. It beats SPY buy&hold only on drawdown (22% vs 55%), not on CAGR. Status: Passed independent validation as a defensive trend-filter sleeve; NOT shown to have rotation alpha. Pine/TV and paper tests still pending.
Caveats: trade counts are small in sub-periods (dev 31, seen 15); MDD of 22% is at full capital in 2 slots (phase-3 10% sizing gives a smaller portfolio effect).

### PKJ-035 — T2 Dual momentum (SPY/QQQ/IWM/EFA → IEF) — Passed holdouts (Python); not yet TV/paper tested
1. **Name and category:** T2, relative + absolute momentum (Antonacci style).
2. **Entry and exit rules:** month-end, rank SPY/QQQ/IWM/EFA by 126-day return. Hold the top 2 whose return beats SHY's. If none beats SHY, hold IEF.
3. **Indicators and parameters:** lookback 126, top 2. Grid {126, 252} × {1, 2}; cells with 252 had too few dev trades.
4. **Periods:** see common. B = the same rule on the 9 sector ETFs with an IEF fallback.
5. **By symbol and timeframe:** daily. A 5/5 symbols profitable; B 6/10.
6. **PF, win %, expectancy, drawdown:**
   - dev 1.81 (16 trades)
   - A 2.68 (80 trades), win 59%
   - B 1.54 (177 trades)
   - seen 1.73
7. **Parameter robustness:** dev cells 1.01–6.35 (neighbourhood 2.0). Sub-periods: A 1.84 / 3.83; B 1.41 / 1.65.
8. **Conditions:** corr 0.40. Portfolio CAGR 5.6%, MDD 7.5% (no increase), Sharpe 0.94. It moves to bonds in bears, though 2022 hurt the bond fallback.
9. **Pine:** phase3/pine/PKR_T2_Dual_Momentum.pine. A single chart is partial; run SPY, QQQ, IWM, EFA and IEF and sum.
10. **Status:** Passed holdouts (Python). Very small dev sample (16 trades). Not yet TV/paper tested.


#### Update 2026-12-08 (phase 4 independent validation). Added during knowledge-base reconciliation, 8 December 2026.
Experimental. Not re-tested (16 dev trades, tiny sample). Keep as experimental; no work this round.

### PKJ-036 — T1 Time-series momentum, 6-month (per ETF) — Passed holdouts (Python); not yet TV/paper tested
1. **Name and category:** T1, trend following (TSMOM).
2. **Entry and exit rules:** month-end. Hold each of SPY/QQQ/IWM/EFA/TLT/GLD while its 126-day return > 0; exit at month-end when it turns ≤ 0.
3. **Indicators and parameters:** lookback 126. Grid {126, 252}; 252 had too few dev trades (8).
4. **Periods:** see common. B = TSMOM on the B3 stocks.
5. **By symbol and timeframe:** daily. A 6/6 profitable; B 12/15.
6. **PF, win %, expectancy, drawdown:**
   - dev 3.69 (24 trades)
   - A 3.88 (88 trades)
   - B 1.83 (355 trades), worst trade −37.5%, B MDD 25.9% at 10% sizing
   - seen 4.60
7. **Parameter robustness:** 252 cell 2.58. Sub-periods: A 5.02 / 3.16; B 2.22 / 1.56.
8. **Conditions:** corr 0.40. Portfolio CAGR 6.3%, MDD 11.1%, Sharpe 0.97; it raises drawdown because exposure averages 3.9 positions.
9. **Pine:** phase3/pine/PKR_T1_TSMOM_Monthly.pine. A single chart is meaningful (per-asset rule).
10. **Status:** Passed holdouts (Python). The low trade count makes PF noisy; a long-hold profile. Not yet TV/paper tested.

### PKJ-037 — R2 Monthly stock RS rotation with SPY filter (PKJ-026 variant) — Passed (Python), with a caveat
1. **Name and category:** R2, cross-sectional momentum (portfolio).
2. **Entry and exit rules:** month-end, top 5 of U17 by 126-day return, held while SPY > SMA200, otherwise cash.
3. **Indicators and parameters:** lookback 126, top 5. Grid {126, 252} × {3, 5}.
4. **Periods:** see common. B = rotation within B3.
5. **By symbol and timeframe:** daily. A 16/16; B 9/15.
6. **PF, win %, expectancy, drawdown:**
   - dev 3.25 (58 trades)
   - A 7.07 (inflated: U17 was picked in 2026)
   - B 1.64 (333 trades), worst −32%
   - seen 1.23
7. **Parameter robustness:** dev cells 2.32–3.81. Sub-periods: B 2.24 / 1.30.
8. **Conditions:** corr 0.42. Portfolio CAGR 9.6%, MDD 14.7%, Sharpe 1.12 (highest), with double the drawdown.
9. **Pine:** phase3/pine/PKR_R2_Stock_RS_Rotation_Monthly.pine. Not meaningful on a single chart.
10. **Status:** Passed, with a survivorship caveat. Overlaps PKJ-026 (same idea, monthly + filter); treat it as a PKJ-026 variant, not a new edge.


#### Update 2026-12-08 (phase 4 independent validation). Added during knowledge-base reconciliation, 8 December 2026.
Data: point-in-time S&P 500 membership (sp500_ticker_start_end.csv, 1,262 membership episodes) + Yahoo prices for 703 ever-members, of which 203 are delisted/removed names WITH prices. Delisted names are exited at their last close.
##### Coverage gap (index members on the signal day with a price)
2001 49% · 2005 55% · 2010 66% · 2016 78% · 2019 86% · 2022 93% · 2026 99%. Averages: 2001–09 55%, 2010–17 72%, 2018–26 91%, full 73%. About 27% of historical index member-slots have NO price data (mostly bankruptcies/acquisitions) and no free source was found for them (Yahoo has none; Stooq blocked). Index membership for them is known; only prices are missing.
##### Survivor-only vs point-in-time
| Universe | Period | PF | CAGR | MDD | trades |
|---|---|---|---|---|---|
| Survivors only (today's 500) | FULL 2001– | 2.52 | 42.7% | 50.6% | 564 |
| **Point-in-time (priced members)** | FULL 2001– | **1.50** | **11.4%** | **52.6%** | 614 |
| PIT | 2001–2009 | 1.88 | 13.1% | 33.5% | 138 |
| PIT | 2010–2017 | 1.62 | 11.6% | 51.2% | 227 |
| PIT | 2018–2026 (91% coverage, cleanest) | 1.42 | 9.6% | 52.6% | 249 |
| SPY buy&hold | 2001–09 / 2010–17 / 2018–26 | | 0.2% / 13.6% / 13.5% | 55.2 / 18.6 / 33.7% | |
| SPY>SMA200 timing only | FULL | | 8.1% | 25.9% | |
Survivorship alone inflated CAGR from 11.4% to 42.7% and PF from 1.50 to 2.52. Original R2 numbers (phase 3: holdout A PF 7.07 on U17, B 1.64, portfolio CAGR 9.6% MDD 14.7% at 10% sizing) are not reproducible on the PIT universe; U17 list was not re-created.
Grid FULL PF PIT vs survivors: 126/3 1.65 vs 3.06; 126/5 1.50 vs 2.52; 252/3 1.54 vs 3.06; 252/5 1.41 vs 2.92; 63/5 1.68 vs 3.13. PIT without SPY filter: PF 1.97, CAGR 12.3%, MDD 72.3%. 19% of PIT trades are in names no longer in the index.
##### Bound for the 27% missing-price members (stress, not a measurement)
If a missing member, when it would be held, returns a flat 0% a month: FULL CAGR 9.0%; −3% a month: 1.3%; −6% a month: −5.8%. If missing names behaved like included ones: 11.4%. The true figure is unknown. Bias is in the direction of overstating (momentum picks of failing/acquired names are absent).
##### Verdict R2
Fail as a standalone sleeve. Survivor bias explains most of the earlier result. On the PIT universe PF is 1.4–1.9 but CAGR (11.4% full; 11.6% and 9.6% in 2010+) is below SPY buy&hold in 2010+ (13.6%, 13.5%), with a 50%+ drawdown, and the residual bias is still upward. The 2001–09 gain is mostly the SPY filter (timing-only 7.9%). Do not add to the app. Keep only as a PKJ-026 comparison reference.
Recommended next: (1) R1: run the 9 sectors in TradingView, then paper-trade as a trend-filter sleeve; test replacing the sector pick with SPY/ETF holding to confirm simplicity. (2) R2: stop; only revisit with a vendor-grade delisted price source (e.g. Norgate/CRSP). (3) T2 stays experimental.

### PKJ-038 — O1 Weekly cross-sectional reversal (buy the 3 biggest 1-week losers above SMA200, hold 10 days) — Watch
1. **Name and category:** O1, short-term reversal.
2. **Entry and exit rules:** on the week's last bar, rank U17 symbols above SMA200 by 5-day return. Buy the bottom 3 and exit after 10 days.
3. **Indicators and parameters:** grid bottom {3, 5} × hold {5, 10}.
4. **Periods:** see common.
5. **By symbol and timeframe:** daily. A 14/16; B 11/15.
6. **PF, win %, expectancy, drawdown:**
   - dev 1.42 (326 trades)
   - A 1.53 (1618 trades)
   - B 1.10 (2039 trades; exactly at the bar), worst −35%
   - seen 1.67
7. **Parameter robustness:** dev cells 1.24–1.42 (stable). Sub-periods: B 1.14 / 1.07.
8. **Conditions:** corr 0.43 (overlaps PKJ-025's dip-buying). Portfolio CAGR 7.7%, MDD 15.7%.
9. **Pine:** none (marginal).
10. **Status:** Watch. Holdout B is at the bar and it overlaps PKJ-025.

### PKJ-039 — S1 Turn of the month (SPY/QQQ/IWM) — Watch
1. **Name and category:** S1, calendar anomaly.
2. **Entry and exit rules:** enter at the next open after the first close on or after the 24th. Exit at the next open after trading day 3 of the new month.
3. **Indicators and parameters:** grid day {24, 27} × exit day {3, 5}.
4. **Periods:** see common. B = the rule on the B3 stocks.
5. **By symbol and timeframe:** daily. A 3/3; B 14/15.
6. **PF, win %, expectancy, drawdown:**
   - dev 1.17
   - A 1.33 (609 trades)
   - B 1.11 (3945 trades)
   - seen 1.94
7. **Parameter robustness:** dev neighbours about 1.05 (a flat, thin edge).
8. **Conditions:** corr 0.22 (lowest of the long sleeves). Portfolio CAGR 5.4%, MDD 7.2% (a small MDD reduction).
9. **Pine:** none.
10. **Status:** Watch. Thin edge, but low correlation; a cheap diversifier candidate if costs stay low.

### PKJ-040 — H2 Bear-regime short bounce-fade — Rejected
1. **Name and category:** H2, short side.
2. **Entry and exit rules:** SPY < falling SMA200, stock < SMA200, RSI(2) > 90 → short at the next open. Exit when close < SMA5 or after 10 days.
3. **Indicators and parameters:** grid RSI {80, 90} × exit {SMA5, 5-day}.
4. **Periods:** see common.
5. **By symbol and timeframe:** daily. A 12/16; B 10/15.
6. **PF, win %, expectancy, drawdown:**
   - dev 1.23 (134 trades)
   - A 1.43
   - B 1.45
   - worst trade −37%/−40% (squeezes)
7. **Parameter robustness:** the dev neighbourhood is 0.80–0.95 (unstable). After 2013: A 0.98, B 1.01.
8. **Conditions:** corr ~0. Almost all profit comes from 2008.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** a 2008-only edge with an unstable neighbourhood and squeeze risk.
- **Don't repeat:** RSI-2 short fades of bear rallies on large caps.

### PKJ-041 — Phase 3 failures: M1, P1, P2, P3, V1, H1 — Rejected
1. **Name and category:** M1 weekly-uptrend pullback reclaim; P1 inside/NR4 volume dry-up breakout; P2 outside-reversal day on volume; P3 3 down closes then an up close on volume; V1 VIX spike (VIX > 1.2–1.3 × SMA10) buy SPY/QQQ; H1 SPY < SMA200 → hold IEF/TLT.
2–5. Rules as named; grids in phase3/REPORT.md; daily.
6. **Picked-cell PF (dev / A / B):**

   | Family | dev | A | B |
   |---|---|---|---|
   | M1 | 1.33 | 1.12 | 0.85 |
   | P1 | 1.14 | 1.27 | 0.95 |
   | P2 | 1.19 | 0.90 | 0.84 |
   | P3 | 0.82 | 1.08 | 0.96 |
   | V1 | 0.70 | 1.49 | 1.35 |
   | H1 | 0.46 | 1.73 | — |

7–8. M1 and P1 fail on new symbols. V1 and H1 fail dev (2022: bonds fell with stocks; VIX spikes kept spiking).
9. **Pine:** none.
10. **Status:** Rejected.
- **Don't repeat:** price-pattern swing entries (inside/NR4, outside reversal, 3-down) on large caps after costs; a bond hedge as a bear sleeve without checking 2022-type inflation regimes. The 60m multi-timeframe trigger was not tested (no 60m history before 2024).


### PKJ-042 — R1 sector rotation vs simple SPY 200-day trend (and with PKJ-025) — Research candidates; SPY trend preferred
1. **Name and category:** comparison of R1 (PKJ-034) with "SPYT" (hold SPY while SPY > SMA200, else cash). Trend/rotation sleeves for idle PKJ-025 capital. Long only.
2. **Exact rules:** both: signal at the close of the last trading day of the month; SPY close > SMA200 else cash; fill at the next open; exits at the next open. R1: rank the 9 SPDR sectors (XLB XLE XLF XLI XLK XLP XLU XLV XLY) by 63-trading-day return (journal PKJ-034 "3-month"), hold the top 2 equal weight (continuing names not rebalanced). SPYT: 100% SPY. No added filters, no tuning.
3. **Data, costs, sizing:** Yahoo daily adjusted (splits + dividends), panel F:\pk-research\overnight\panel.npz; 0.06% per side; $1 start, full capital, no leverage. Benchmark: SPY buy&hold. Sim: F:\pk-pine-research\phase5_r1_vs_spy\ (lib5.py, phase5.py).
4. **Periods:** untouched 2001-01 to 2004-12 (never used for R1); A 2005 to 2021-12-07 (A1 2005-12, A2 2013-21); dev 2021-12-08 to 2025-06-30; seen 2025-07 to 2026-11-27; FULL 2001-2026.
5. **Results FULL 2001-2026 (R1 / SPYT / SPY buy&hold):** CAGR 8.2 / 8.1 / 8.7%; max DD 22.2 / 25.9 / 55.2%; Sharpe 0.64 / 0.71 / 0.53; Sortino 0.90 / 0.98 / 0.76; Calmar 0.37 / 0.31 / 0.16; vol 13.9 / 11.9 / 19.1%; invested 75% / 75% / 100%; trades 240 / 17 / 1; PF 1.96 / 5.02 (not comparable); win 58 / 65%; turnover 974% vs 163% a year; cost drag 0.59 vs 0.08 pts of CAGR a year.
6. **Per period (R1 / SPYT CAGR, max DD, Sharpe):** untouched 2001-04: 8.5/7.2/0.90 vs 6.4/7.5/0.80 (B&H -0.6, DD 42.0). A: 8.5/22.2/0.63 vs 9.9/22.9/0.82. A1 2005-12: 8.2/18.3/0.60 vs 8.0/17.3/0.68. A2 2013-21: 8.9/22.2/0.66 vs 11.6/22.9/0.95. dev: 7.0/14.2/0.58 vs 2.6/25.9/0.27. seen: 6.9/15.1/0.49 vs 5.8/11.5/0.48. R1 wins CAGR in 4 of 5 non-overlapping windows and Sharpe in 3 of 5, but loses the longest (A2) clearly.
7. **Does top-2 beat SPY while both are in the market?** Paired monthly difference (R1 - SPYT, in-market months): FULL +0.05%/month (+0.6%/yr), t 0.25, 95% bootstrap CI [-0.33, +0.44]; untouched +0.38% (t 0.68, n 21); A -0.10% (t -0.50, n 166); dev +0.49% (t 0.95, n 31); seen +0.29% (t 0.20, n 16). No window significant. R1 changes at least one sector in 74% of in-market months (25% none, 54% one, 20% both); average holding 1.9 months.
8. **Regimes** (SPY trailing 252-day return at the prior close: bull > +10%, bear < -10%, sideways between; labels lag): FULL annualised bull R1 8.8 / SPYT 8.3 / B&H 8.4%; sideways 7.3 / 8.2 / 7.4%; bear 7.8 / 7.0 / 13.6% (both ~13% invested, B&H earns post-crash rebounds). Both follow the same SPY filter, so they track each other.
9. **Sensitivity (reported, not tuned):** 18 R1 cells (lookback 42/63/126d x top 1/2/3 x SMA 150/200) vs SPYT at the same SMA. FULL: R1 beats SPYT on CAGR in 2/18, Sharpe 0/18, lower MDD 7/18; untouched 2001-04: 11/18, 8/18, 6/18; dev: 12/18, 12/18, 16/18; seen: 14/18, 12/18, 6/18. Rebalance-day offsets (6): R1 beats SPYT on Sharpe 0/6, on CAGR 4/6. Costs 0.3%/side: CAGR 5.9% vs 7.7%.
10. **Portfolio with PKJ-025** (reconstructed from the PKJ-025 rules on the 14-ETF universe; reproduces the app's Jun-Dec 2026 count of 81 trades, PF 1.23 vs 1.17; 10% of equity per position, max 10; one cash pool, no leverage). A = PKJ-025 alone; B = PKJ-025 (max 5 / 50%) + SPYT at 50%; C = PKJ-025 (max 5 / 50%) + R1 at 50% (2 x 25%). FULL: A CAGR 2.85% / MDD 10.8% / Sharpe 0.55 / 17% invested; **B 5.85% / 16.2% / 0.70 / 52%; C 5.81% / 15.9% / 0.66 / 50%**. Dev: B 2.7% / 15.6% / 0.35; C 5.0% / 8.5% / 0.59. Correlation with PKJ-025 (monthly): SPYT 0.51, R1 0.39; R1 vs SPYT sleeve 0.70; diversification ratio B 1.15, C 1.13. Most of the gain over A is putting idle capital to work, not low correlation. Sleeve sizes 25% / 50% / 75%: B 4.42 / 5.85 / 6.97%, C 4.34 / 5.81 / 7.00%.
11. **Bias and limitations:** PKJ-025 is a reconstruction (tie-break and bar counting assumed); 50% sleeve and 5-position cap are my choice; flat 0.06% costs; SPYT has only 17 trades; sub-period R1 samples are small (dev 31, seen 15 trades, untouched 18); 2005-2026 was seen in phases 3-4; no survivorship issue (SPY + 9 original sectors only); Yahoo adjusted data (alt-source check covers R1 holdings 2017-26 only); XLRE/XLC join PKJ-025's universe in 2015/2018; not TradingView/paper tested.
12. **Status and recommendation:** **Simple SPY trend preferred; R1's sector rotation adds insufficient value** (same CAGR, higher vol, lower long-run Sharpe, 6x the turnover, portfolio C no better than B over the full history). Both stay research candidates: SPY trend as the default sleeve for idle PKJ-025 capital (halves drawdown vs buy&hold, but trails it on CAGR), R1 research-only. Neither is paper-traded or integrated. Full report: F:\pk-pine-research\phase5_r1_vs_spy\R1_VS_SPY200_REPORT.md.

---

## Rejected strategies

Each rejected entry uses the same 10 fields, plus "Reason rejected" and "Don't repeat".

### PKJ-005 — GB-49 Quality Entry V1 / V2 / V2.1
1. **Name and category:** GB-49 Quality Entry V1, V2, V2.1. Pullback / early / continuation.
2. **Entry and exit rules:** pullback, early-entry and continuation detectors with gates (VWAP, RVOL, structure scores). Master scripts on PK's laptop: F:\pk-pine-research\new_strategy\ (V1, V2, V2_1).
3. **Indicators and parameters:** see the GB-49 audit notes (/workspace/tv_audit/QES_RESULTS.md, QES2_BATCH1.md, QES21_BATCH2.md).
4. **Periods:** TradingView tests, 2026.
5. **By symbol and timeframe:** 5m–30m, PF 0.1–0.97.
6. **PF, win %, expectancy, drawdown:** PF 0.1–0.97, losing overall.
7. **Parameter robustness:** V2.1 filters on 30m blocked nearly every trade.
8. **Conditions:** pullback losers stopped at about −1.1R with MFE of only 0.3–0.8R. 10:30–12:00 ET was the worst window.
9. **Pine:** GB-49 V1 / V2 / V2_1 masters (laptop F:\pk-pine-research\new_strategy\).
10. **Status:** Rejected.
- **Reason rejected:** lost money on every version; over-filtered versions produced almost no trades.
- **Don't repeat:** plain intraday pullback-continuation entries; piling on filters until trades vanish; relying on the 10:30–12:00 ET window.

### PKJ-006 — ORB 30m
1. **Name and category:** Opening-range breakout: first 30-min high + relative strength vs SPY + above VWAP, wide stop, hold to close. Category: opening-range breakout.
2. **Entry and exit rules:** long on break of first-30-min high with RS vs SPY and above VWAP; wide stop; exit at close.
3. **Indicators and parameters:** 30-min opening range, RS vs SPY, VWAP.
4. **Periods:** Jan 2025 – Dec 2026.
5. **By symbol and timeframe** (30m): NVDA PF 0.53 (138 trades), TSLA 0.99 (151), SPY 0.54 (226).
6. **PF, win %, expectancy, drawdown:** PF 0.53–0.99, losing.
7. **Parameter robustness:** tighter stops never helped.
8. **Conditions:** early dips of −0.25R or worse recovered only 13–41% of the time.
9. **Pine:** ORB master (laptop F:\pk-pine-research\new_strategy\).
10. **Status:** Rejected.
- **Reason rejected:** PF below 1 on all three symbols.
- **Don't repeat:** ORB 30m + RS + VWAP with wide stop and hold-to-close; tightening stops to fix it.

### PKJ-007 — PK Strat (original)
1. **Name and category:** PK Strat. Early entry / continuation.
2. **Entry and exit rules:** EARLY ENTRY (VWAP reclaim or opening-range break with strong close, RVOL) and CONFIRMED ENTRY (persistence above VWAP). Partial exits, stop + target or trail.
3. **Indicators and parameters:** RVOL 20, EMA 9/20, ATR 14, persistence 8 bars, early window 45 min, early 6% / confirmed 10% sizing.
4. **Periods:** Mar 2 – Dec 7 2026 (TradingView).
5. **By symbol and timeframe** (real Candles vs Heikin Ashi): TSLA 15m PF 1.04 (393 trades) vs 6.38 (289); AVGO 15m 0.86 (427) vs 3.52 (310); CBRS 5m 0.60 (370) vs 2.38 (257).
6. **PF, win %, expectancy, drawdown:** real Candles PF 0.60–1.04; HA-inflated PF 2.4–6.4.
7. **Parameter robustness:** same script and inputs in both chart types; only the chart type changed.
8. **Conditions:** the high PF exists only on synthetic Heikin Ashi fills.
9. **Pine:** `PK_Autonomous_Strategy_Planner.pine` (PK's original, unchanged).
10. **Status:** Rejected as executable; kept as a reference.
- **Reason rejected:** profits came from Heikin Ashi fills at synthetic prices. It also passes a percent as qty, so it buys 6 or 10 shares.
- **Don't repeat:** accepting non-standard-chart (HA) backtests as proof; passing a percent value to qty.

### PKJ-008 — PK Strat EARLY on real OHLC (F01)
1. **Name and category:** PK Strat EARLY reproduced with real fills. Early momentum.
2. **Entry and exit rules:** VWAP reclaim or 30-min OR break, bar range ≥0.8 ATR, close in top 40%, ≤1 ATR above VWAP, time-of-day RVOL ≥1.5, 09:35–11:00 ET, first per day. Stop at signal-bar low or 1.5 ATR; target 1.5/2/3R or ATR trail; flat at close.
3. **Indicators and parameters:** VWAP, ATR 14, OR 30, RVOL.
4. **Periods:** intraday dev Sep 14 – Oct 31 2026 / val Nov 2 – Dec 7 2026; 60m dev before Jul 2025.
5. **By symbol and timeframe:** best dev PF 1.79–1.88 (15m/30m) but only 9–13 trades; 5m 1.39 (18 trades); 60m 0.76 (145 trades, 1/6 symbols).
6. **PF, win %, expectancy, drawdown:** too few trades on 5m–30m to judge; 60m losing.
7. **Parameter robustness:** dev PF of the family median 0.62–1.42.
8. **Conditions:** no stable edge with real fills.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** too few trades on short intraday data; losing on 60m.
- **Don't repeat:** re-running PK Strat early-entry logic on real candles without a new idea.

### PKJ-009 — PK Strat CONFIRMED continuation (F02)
1. **Name and category:** CONFIRMED continuation. Trend continuation.
2. **Entry and exit rules:** 5–8 bars above VWAP, EMA9 > EMA20, close > EMA9, RVOL ≥1–1.5, break of prior 5-bar high, 10:00–15:30. Stop 1.5 ATR; 2R or trail.
3. **Indicators and parameters:** VWAP, EMA 9/20, RVOL.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 2.30 on 15m (7 trades), 0.53 on 30m, 0.64 on 5m (67), 0.58 on 60m (112).
6. **PF, win %, expectancy, drawdown:** losing where there are enough trades.
7. **Parameter robustness:** weak across all settings.
8. **Conditions:** continuation entries bought late moves.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** PF below 0.65 on samples above 60 trades.
- **Don't repeat:** persistence-above-VWAP continuation entries.

### PKJ-010 — Trend breakout EMA20>50 + ADX (F03)
1. **Name and category:** Trend continuation breakout. Trend continuation.
2. **Entry and exit rules:** EMA20 > EMA50, ADX > 20–25, +DI > −DI, close > prior N-bar high (10/20), close > VWAP, 10:00–15:30. Stop 2 ATR, chandelier trail 2–3 ATR.
3. **Indicators and parameters:** EMA 20/50, DMI/ADX 14, VWAP, ATR 14.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.51 (5m, 132), 0.62 (15m, 32), 0.89 (30m, 27), 0.76 (60m, 165).
6. **PF, win %, expectancy, drawdown:** win 27–50%, negative expectancy.
7. **Parameter robustness:** family median PF 0.48–0.69.
8. **Conditions:** none where it worked.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** PF below 0.9 everywhere.
- **Don't repeat:** EMA-stack + ADX breakout on intraday bars.

### PKJ-011 — Pullback-reclaim v2 (F04)
1. **Name and category:** Pullback to VWAP/EMA20 then reclaim of the prior high. Pullback continuation.
2. **Entry and exit rules:** EMA9 > EMA20 and EMA20 rising, close > day open, low touched the anchor (VWAP or EMA20) within 3 bars, close back above it and above the prior bar's high, close in upper half, 10:00–15:00 (option excluding 10:30–12:00). Stop under the recent 3-bar low; target 2–3R.
3. **Indicators and parameters:** EMA 9/20, VWAP, ATR 14.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.75 (5m, 170), 0.70 (15m, 70), 0.42 (30m, 80), 0.93 (60m, 134).
6. **PF, win %, expectancy, drawdown:** win 33–40%, negative expectancy.
7. **Parameter robustness:** excluding 10:30–12:00 did not fix it.
8. **Conditions:** confirms GB-49: pullback losers don't go far enough in our favour.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** losing on all timeframes.
- **Don't repeat:** intraday pullback-reclaim continuation (third failure of this idea).

### PKJ-012 — VWAP reclaim after flush (F05/F05b)
1. **Name and category:** VWAP reclaim after a flush below VWAP; short mirror. VWAP reclaim.
2. **Entry and exit rules:** price was ≥1–2 ATR below VWAP earlier that day, then close crosses back above VWAP with bar RVOL ≥1–1.5, 09:45–14:30, first per day. Stop at day low; 2–3R or ATR trail.
3. **Indicators and parameters:** VWAP, ATR 14, RVOL.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** best dev PF 1.24 (5m, 66, 3/7 symbols), 1.12 (15m, 50), few trades on 30m/60m.
6. **PF, win %, expectancy, drawdown:** 5m win 38%, exp +0.13%, avg R negative.
7. **Parameter robustness:** dev neighbourhood PF about 1.0; family median 0.77.
8. **Conditions:** spotty, few symbols.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** weak neighbourhood; few symbols profitable; not validated.
- **Don't repeat:** VWAP reclaim entries without a higher-timeframe context.

### PKJ-013 — Volume-expansion breakout RVOL≥3 (F06/F06b)
1. **Name and category:** Breakout on unusual volume. Volume-expansion breakout.
2. **Entry and exit rules:** close > prior 12/24-bar high, bar RVOL ≥2–3, close in top 30% of bar, bar range ≥ ATR, 09:45–15:00; short mirror. Optional SPY-VWAP gate. Stop at signal-bar low; 2–3R or trail.
3. **Indicators and parameters:** time-of-day RVOL (same time slot, 10 prior days), ATR 14.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 1.64 (5m, 60, 5/7), 2.28 (60m, 33, 6/6); 15m/30m almost no trades.
6. **PF, win %, expectancy, drawdown:** validation PF 0.40 (5m, 43 trades, 23% wins, 0/7), 0.62 (60m, 14 trades).
7. **Parameter robustness:** good on dev, collapsed on validation.
8. **Conditions:** dev window did not represent the validation window.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** failed validation.
- **Don't repeat:** RVOL-spike breakout as a stand-alone intraday signal on 60-day data.

### PKJ-014 — Range mean reversion BB/RSI (F07)
1. **Name and category:** Bollinger/RSI mean reversion in low-ADX ranges. Mean reversion.
2. **Entry and exit rules:** ADX < 20–25; long when close < lower BB(20,2) and RSI(14) < 30, or RSI(2) < 5 below mid-band; 10:00–15:00; short mirror. Exit at middle band; stop 2 ATR; max 12 bars.
3. **Indicators and parameters:** BB 20/2, RSI 14 or 2, ADX 14.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.70 (5m, 320), 0.61 (15m, 104), 0.77 (30m, 60), 0.74 (60m, 344).
6. **PF, win %, expectancy, drawdown:** win about 41–50%; gross 5m PF 1.3 before costs, eaten by costs.
7. **Parameter robustness:** all weak.
8. **Conditions:** small pre-cost edge only on 5m.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** costs remove the small edge.
- **Don't repeat:** intraday BB/RSI reversion with tiny targets on 5m.

### PKJ-015 — Liquidity sweep / failed breakdown (F08)
1. **Name and category:** Sweep of a prior low then close back above it; mirror for highs. Reversal.
2. **Entry and exit rules:** low < level (prior-day low, 20-bar swing low, or 30-min OR low) and close > level with close in upper half, 09:45–15:00, first per day. Stop under the sweep low; target 2–3R.
3. **Indicators and parameters:** prior-day high/low, 20-bar swing, OR 30.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.76 (5m, 210), 0.66 (15m, 147), 0.86 (30m, 87), 0.94 (60m, 435).
6. **PF, win %, expectancy, drawdown:** win 30–41%, negative avg R.
7. **Parameter robustness:** all weak.
8. **Conditions:** none favourable.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** PF below 1 on all timeframes.
- **Don't repeat:** simple sweep-reversal definitions.

### PKJ-016 — Previous-day / OR high breakout (F09)
1. **Name and category:** Breakout of prior-day high or 30-min OR high. Breakout.
2. **Entry and exit rules:** close crosses above the level with close > VWAP and cumulative RVOL ≥1.2, 10:00–15:00, first per day. Stop 1–1.5 ATR; trail or 2R.
3. **Indicators and parameters:** prior-day high, OR 30, VWAP, RVOL.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.46 (5m, 27), 0.82 (15m, 26), 1.18 (30m, 26), 0.99 (60m, 161).
6. **PF, win %, expectancy, drawdown:** around break-even at best.
7. **Parameter robustness:** family median PF 0.09–0.89.
8. **Conditions:** none favourable.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** PF about 1 or below with small samples.
- **Don't repeat:** plain level breakouts on intraday bars.

### PKJ-017 — Supertrend + ADX intraday (F10)
1. **Name and category:** Supertrend flip with ADX filter, flat at close. Trend.
2. **Entry and exit rules:** long when Supertrend (10, 2–3) flips up and ADX > 15–25 and +DI > −DI, 09:45–15:30; short mirror. Stop at Supertrend line; exit on opposite flip.
3. **Indicators and parameters:** Supertrend 10, mult 2/3, ADX 14.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.66 (5m, 258), 0.88 (15m, 76), 1.44 (30m, 21), 1.09 (60m, 176).
6. **PF, win %, expectancy, drawdown:** mostly losing.
7. **Parameter robustness:** family median PF 0.47–0.98.
8. **Conditions:** gross 60m PF 1.8 best case; costs and drawdowns large.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** no consistent dev edge.
- **Don't repeat:** intraday Supertrend flips.

### PKJ-018 — Relative strength vs SPY (F11)
1. **Name and category:** RS leaders (and laggards short). Relative strength.
2. **Entry and exit rules:** stock's move from the day open minus SPY's ≥0.5–1%, close > VWAP, close > prior 3-bar high, 10:00–15:00; optional gate SPY above VWAP; short mirror. Stop 1.5 ATR; trail or close.
3. **Indicators and parameters:** SPY intraday, VWAP, ATR 14.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.82 (5m, 203), 0.77 (15m, 144), 0.65 (30m, 147), 0.91 (60m, 589).
6. **PF, win %, expectancy, drawdown:** 0/6 symbols profitable on 15m/30m.
7. **Parameter robustness:** all weak.
8. **Conditions:** none favourable.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** PF below 1 on all timeframes.
- **Don't repeat:** intraday RS-vs-SPY entries as the main signal (also failed in ORB 30m).

### PKJ-019 — Heikin Ashi signal, real fills, intraday (F12)
1. **Name and category:** HA colour flip used as a signal only, fills at real OHLC. Heikin Ashi signal.
2. **Entry and exit rules:** HA green after 1–2 HA red bars, HA open at low (no lower wick), 09:45–15:30; optional VWAP or EMA50 filter; short mirror. Stop under recent 3-bar low; exit on first HA red.
3. **Indicators and parameters:** HA candles (computed, not used for fills), VWAP, EMA 50.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.61 (5m, 169), 0.59 (15m, 92), 0.94 (30m, 111), 0.74 (60m, 201).
6. **PF, win %, expectancy, drawdown:** win 24–35%.
7. **Parameter robustness:** all weak.
8. **Conditions:** confirms GB-50: the HA edge is an artifact of HA fill prices.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** no edge with real fills.
- **Don't repeat:** HA-based entries on intraday charts.

### PKJ-020 — Late-day intraday momentum (F13)
1. **Name and category:** Buy late-day strength in the direction of the day. Time-of-day.
2. **Entry and exit rules:** at 14:30/15:00/15:30 ET, if the day move ≥0.5–1% and close > VWAP, long; short mirror. Stop 2 ATR; exit at close.
3. **Indicators and parameters:** VWAP, time of day.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.50 (5m, 63), 0.47 (15m, 136), 0.53 (30m, 132), 0.75 (60m, 436).
6. **PF, win %, expectancy, drawdown:** 0/7 symbols profitable on 5m–30m.
7. **Parameter robustness:** all weak.
8. **Conditions:** none favourable.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** PF below 0.8 everywhere.
- **Don't repeat:** late-day momentum continuation to the close.

### PKJ-021 — Volume features OBV / buy-pressure (F14)
1. **Name and category:** OBV leading price; buy/sell pressure proxy. Volume intelligence.
2. **Entry and exit rules:** OBV at an N-bar high while price is not, close > EMA20 and VWAP, close > prior high; or intraday buy-pressure ≥ threshold with break of prior 3-bar high; 10:00–15:00. Stop 1.5 ATR; trail or 2R.
3. **Indicators and parameters:** OBV, close-location-weighted volume, EMA 20, VWAP.
4. **Periods:** see common setup.
5. **By symbol and timeframe:** dev PF 0.75 (5m, 63), 0.50 (15m, 80), 0.30 (30m, 80), 0.85 (60m, 465).
6. **PF, win %, expectancy, drawdown:** 0/7 symbols profitable on 15m/30m.
7. **Parameter robustness:** all weak.
8. **Conditions:** none favourable.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** PF far below 1.
- **Don't repeat:** OBV-lead and pressure-proxy entries as used here.

### PKJ-022 — Supertrend swing (S1)
1. **Name and category:** Supertrend flip, held across days. Trend swing.
2. **Entry and exit rules:** long on Supertrend (10/14, 2–3) flip up with ADX > 15–25; optional SPY-above-SMA200 gate; exit on flip down; stop at Supertrend line.
3. **Indicators and parameters:** Supertrend, ADX 14, SPY SMA200.
4. **Periods:** dev before Jul 2025 / val Jul 2025 – Dec 2026.
5. **By symbol and timeframe:** 60m dev 165 trades PF 1.60; 1D dev 51 trades PF 4.26.
6. **PF, win %, expectancy, drawdown:** validation 60m 222 trades PF 0.77 (1/7 symbols), 1D 19 trades PF 0.48.
7. **Parameter robustness:** strong on dev, failed on validation.
8. **Conditions:** dev was a mega-cap bull run that flatters long-only trend systems.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** failed validation.
- **Don't repeat:** judging long-only trend-following on a bull-dominated dev period.

### PKJ-023 — Donchian breakout + SMA200 swing (S3)
1. **Name and category:** N-bar high breakout above SMA200, ATR trail. Breakout swing.
2. **Entry and exit rules:** long when close > prior 20/55-bar high and close > SMA200; stop 2.5 ATR; 3–4 ATR trail; exit on close below the N/2-bar low.
3. **Indicators and parameters:** Donchian 20/55, SMA 200, ATR 14.
4. **Periods:** dev before Jul 2025 / val Jul 2025 – Dec 2026.
5. **By symbol and timeframe:** 60m dev 122 trades PF 2.19 (6/6); 1D dev 58 trades PF 3.37.
6. **PF, win %, expectancy, drawdown:** validation 60m 158 trades PF 0.72 (2/7), max DD 10%; 1D 43 trades PF 0.56.
7. **Parameter robustness:** good neighbourhood on dev only.
8. **Conditions:** failed in the validation period (Nov 2026 AI selloff).
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** failed validation.
- **Don't repeat:** same as S1: dev-period beta flattery.

### PKJ-024 — Heikin Ashi signal swing, real fills (S4)
1. **Name and category:** HA colour change as swing signal, real fills. Heikin Ashi signal swing.
2. **Entry and exit rules:** long on HA green after 1–3 HA red bars with close > EMA50/SMA200; exit on HA red (or two red); stop under recent 3-bar low.
3. **Indicators and parameters:** HA, EMA 50, SMA 200.
4. **Periods:** dev before Jul 2025 / val Jul 2025 – Dec 2026.
5. **By symbol and timeframe:** 1D dev 238 trades PF 1.75 (4/5); 60m dev 439 trades PF 1.15.
6. **PF, win %, expectancy, drawdown:** 1D validation 169 trades PF 0.99, 36.7% wins, max DD 10.4%.
7. **Parameter robustness:** declined out of sample.
8. **Conditions:** HA signal gave no edge with real fills on daily either.
9. **Pine:** none.
10. **Status:** Rejected.
- **Reason rejected:** break-even on validation, 2/6 symbols profitable.
- **Don't repeat:** HA colour-change swing entries.

### PKJ-025 simulator reconciliation and fixes (2026-12-08)

**Reconciliation (PF 1.14 explained).** The app simulator's 136 trades were rebuilt independently from the same candles and matched exactly ($4,718.60). PF 1.14 is real for that symbol mix and period, not a bug.

| Reason the simulator PF is below TradingView | Impact |
|---|---|
| Different symbols and dates | Main reason. The 5 TradingView symbols made PF 2.09 in the simulator; the other 30 made 0.99 (INTC, APLD, IREN, QCOM, RKLB biggest losers; June and October lost money). |
| Unadjusted splits | CRWD (4:1), KLAC (10:1), MNST (2:1) pre-split rows were never back-adjusted, so those names barely traded. |
| Stale data | 95-96 of 136 symbols have no candles after 2026-05-29 and were silently skipped. |
| Costs | Small: PF 1.144 with simulator costs vs 1.138 with Pine costs. |
| Same-morning sizing look-ahead | Minor: 17 trades off by 1-2 shares ($38). |

**SPY filter.** Data, config and code verified. SPY SMA50 has been below its value 10 sessions earlier on every session since 2026-10-26, so entries are correctly blocked (last pass 2026-10-23; 12-07 SMA50 752.89 vs 760.18).

**Fixes (branch fix/pkj025-reconciliation, merged into feature/pkj025-daily-swing).**
- Split fixes in `daily_candle` (753 rows, backed up, scripted rollback): CRWD 4:1, KLAC 10:1, MNST 2:1. Split scan after fix: no unadjusted splits; HON (about 0.9535x vs reference, suspected spin-off adjustment) and CBRS (1 day) left unchanged pending verification.
- Result after the split fixes: **138 trades, $7,373.34, PF 1.221**, matching the independent reference exactly (+4 CRWD trades; AMD 08-25 and ASTS 06-08 drop out).
- Sizing fix: `fillBuy` sizes from entry-time information only (qty = floor(10% equity / fill price)); no same-morning close look-ahead.
- Benchmark logging: per-session SPY filter status (`strategy_benchmark_session`) and eligible setups blocked by the filter (`strategy_blocked_setup`); read-only `GET /api/strategies/PKJ-025/benchmark-history` and `/blocked-setups`. 131 session rows (102 pass / 29 fail), 83 blocked setups.
- Unchanged: SPY SMA50-rising filter, entry/exit rules, costs (0.04% + $0.02/share), 10 positions, 10% sizing.

**Universe proposal (summary).** Rule-based candidate universes were compared without picking by backtest. The current 41-symbol universe (U0) is hindsight-selected, had the worst drawdown (36.4%) and lost money in 2007-2014 (PF 0.81). **U3, 14 index and sector ETFs excluding XLE** (SPY, QQQ, IWM, DIA, XLK, XLF, XLV, XLY, XLP, XLI, XLB, XLU, XLRE, XLC), had PF 1.35, max drawdown 12.5% and stable sub-periods (1.31 / 1.36 / 1.41), and is nearly survivorship-free. PK adopted U3 for independent validation and paper trading (decision t168u); the sector-capped S&P 100 is the backup. **Pending:** 12 ETFs being hydrated and the full backtest re-run; U3 is not enabled until validation results are reported. HON excluded until its adjustment is verified.

**Status:** Validated research config; simulator reconciled; universe validation pending.

### PKJ-025 simulator replay and U3 universe switch (2026-12-08)

**Approved by PK 2026-12-08 12:27 ET.** Simulator only; no IBKR connection, no orders. Code is unchanged; only the universe config changed.

| Run (simulator, 2026-06-01..2026-12-07, 132 sessions) | Trades | PF | Realized P&L | Note |
|---|---|---|---|---|
| Before (pre split fix) | 136 | 1.14 | $4,718.60 | kept as snapshot `pkj025_snap_136_presplitfix` |
| Original universe, as of the reference data (IWM inert) | **138** | **1.22** | **$7,373.34** | equals the independent reference exactly (0 trade differences); snapshot `pkj025_snap_138_orig` |
| Original universe with today's data | 141 | 1.20 | $6,598.17 | IWM now has candles (ETF load), adding 8 IWM trades that take slots; snapshot `pkj025_snap_141_orig_currentdata` |
| **U3, 14 ETFs, XLE excluded (now active)** | **81** | **1.17** | **$744.22** | max closed-trade drawdown 2.39%; equals the independent engine (81/81, $744.20, PF 1.169) |

- **Idempotence:** repeating the same replay is rejected ("must start after the last evaluated session"). A full reset and re-run gave identical row checksums. No duplicate signal or order keys, and no duplicate positions.
- **Compared with the GB-61 U3 backtest (2007-2026: 2,413 trades, PF 1.35, max DD 12.5%; 2026 alone: 149 trades, PF 1.25):** the simulator window is only Jun-Dec 2026, and SPY's SMA50 has been falling since 2026-10-26, which blocks entries. A low PF over 5 months is within range; this is not a new validation.
- **ETF data:** 69,885 rows tagged YF-GB61 were kept as-is. Checks all pass: metadata intact, no duplicates, no missing sessions, split-date continuity and IBKR/YF seams consistent, no bad OHLC rows.
- **Config:** `strategy.pkj025.universe` changed from empty (auto: all symbols with at least 210 candles, minus 40 energy names) to SPY, QQQ, IWM, DIA, XLK, XLF, XLV, XLY, XLP, XLI, XLB, XLU, XLRE, XLC. It is set in the simulator start script `run-sim.ps1`. The SPY SMA50-rising filter, entry/exit rules, 10% sizing, 10 positions and costs are unchanged.
- **Status:** U3 is live in the simulator (paper only). Next: walk-forward and paper observation; no new research.

---

## Changelog

| Date | Change |
|---|---|
| 2026-12-08 | Journal created. Logged PKJ-001 (C, Daily RSI-2 Mean Reversion in an Uptrend) as the first passed candidate; PKJ-002 (H1) and PKJ-003 (C-G) as variants; PKJ-004 (gap strategy) as near-miss; PKJ-005 to PKJ-024 as rejected, including GB-49, ORB 30m and PK Strat. |
| 2026-12-08 | TradingView check on daily Candles added to PKJ-001 and PKJ-003. PKJ-001 status → Validated (Python + TradingView normal candles, validation period); not yet paper traded. PKJ-003 same, flag kept. PKJ-002 (H1) still TradingView pending. |
| 2026-12-08 | Phase 2: PKJ-002 → Validated (Python + TV 60m candles), TV table and H1 vs daily comparison added. PKJ-001 robustness appendix (variants, regimes, VIX, sectors, gaps, ATR stops, holdouts A/B). PKJ-003 holdout A result added. New PKJ-025 (recommended paper config), PKJ-026 to PKJ-029 (new families), PKJ-030 to PKJ-033 (rejected). |
| 2026-12-08 | TradingView checks (phase 2 Pine) added. PKJ-025 → Validated (Python holdouts + TradingView normal candles); recommended paper-trading config; not yet paper traded. PKJ-026 → Passed screening (Python); TV single-chart check inconclusive; needs portfolio-level paper test. |
| 2026-12-08 | Phase 3: added PKJ-034 to PKJ-041 (complements to PKJ-025). R1, T2, T1 and R2 passed Python holdouts; O1 and S1 watch; H2 and M1/P1/P2/P3/V1/H1 rejected. PKJ-001/002/025 unchanged. |
| 2026-12-08 | PKJ-025: recorded the fixed 2-tick slippage error in Pine v1 (invalid full-history NVDA PF 0.071) and its correction to percent costs (0.06% per side, slippage 0) in `PKR_PKJ025_Daily_Swing.pine` v2. Added corrected TradingView full-history results: NVDA 243 trades PF 1.291; SPY 344 trades PF 2.097. Other research Pine files left unchanged for now. Status unchanged. |
| 2026-12-08 | PKJ-025: simulator reconciliation (PF 1.14 explained), CRWD/KLAC/MNST split fixes (138 trades, PF 1.221), entry-time sizing fix, benchmark session and blocked-setup logging, universe proposal (U3 ETFs adopted for validation, pending). |
| 2026-12-08 | PKJ-025: simulator replay reproduced 138 trades / PF 1.22 / $7,373.34 (original universe, reference data); switched the simulator to U3 (14 ETFs ex-XLE): 81 trades, PF 1.17, $744.22 for Jun-Dec 2026; snapshots kept. |
| 2026-12-08 | Phase 4/5 (laptop research, uncommitted): PKJ-034 R1 independent validation (untouched 2001-04, sensitivity, walk-forward, alt data, decomposition); PKJ-035 T2 kept experimental; PKJ-037 R2 survivorship-free rerun (point-in-time S&P 500: PF 1.50 / CAGR 11.4% vs survivor-only 2.52 / 42.7%) = fail as standalone; new PKJ-042 R1 vs SPY 200-day trend (+ portfolio with PKJ-025): SPY trend preferred, R1 stays research candidate. Report: F:\pk-pine-research\phase5_r1_vs_spy\R1_VS_SPY200_REPORT.md. |

---

## Strategy discovery phase (2026-12-08): four independent families on the 300-stock universe

Research only (laptop, uncommitted). No production, scanner, Pine or app changes; no orders. Common setup for PKJ-043 to PKJ-046:
- **Data:** existing Yahoo daily files (`F:\pk-research\data_long\px`), 1D only, 300-stock universe (`stock300_validation\universe.csv`).
- **Checks:** the same 300 masked to S&P 500 membership dates, and a point-in-time S&P 500 universe (647 ever-members with data, 208 later removed; 482 removed names have no data).
- **Execution and costs:** signal at the close, fill at the next open. Base 0.06%/side; stress 0.10%/side + 0.05% slippage. Shorts pay borrow 0.5%/yr (stress 1.5%/yr, an assumption) and dividends.
- **Portfolio:** $100k, max 10 x 10%.
- **Periods:** DEV 2001-2010 / VAL 2011-2015 / OOS 2016-2026-11-27.
- **Process:** rules pre-registered and frozen in `RULES_<family>.md` before VAL/OOS; OOS run once.
- **Multiple testing:** 32 DEV cells, 8 VAL runs, 8 OOS runs.
- **Classification criteria (pre-registered):** PASS = stress OOS PF >= 1.3, VAL & OOS CAGR > 0, >= 60% of stocks profitable, max DD < SPY's (33.7% OOS), |corr| < 0.5 to PKJ-025 and SPY200 A.
- **Benchmarks OOS (base), CAGR / max DD:** SPY TR 14.3% / 33.7%; EW300 16.4% / 39.1%; PKJ-025 11.3% / 24.4%; SPY200 A 8.5% / 15.1%.
- **Files:** `F:\pk-research\strategy_discovery\` (report `STRATEGY_DISCOVERY_REPORT.md`).

### PKJ-043 — Momentum breakout: MB2 Donchian 100/50 (PROMISING) and MB1 6-month-high + SPY filter (EXPERIMENTAL)
1. **Name and category:** trend / momentum breakout, long only.
2. **Exact rules:**
   - **MB2:** close > highest high of the prior 100 days AND close > SMA200 → buy next open. Exit when close < lowest low of the prior 50 days (next open); max hold 252. Rank: highest 126-day return.
   - **MB1:** close > highest close of the prior 126 days AND close > SMA200 AND SPY adjclose > SPY SMA200. Exit when close < SMA50; max 252. Same rank.
3. **Grid (DEV):**
   - MB2: N {55, 100} x exit {20-day low, N/2-day low}.
   - MB1: lookback {126, 252} x exit {SMA50, 20-day low}.
   - Picked by plateau of pooled PF.
4. **Periods:** see common setup.
5. **Results, CAGR / max DD / PF:**

   | Rule | DEV | VAL | OOS | OOS stress |
   |---|---|---|---|---|
   | MB2 | 16.1% / 34.9% / 1.96 | 11.4% / 24.8% / 2.45 | 15.6% / 32.4% / 2.34 (258 trades, win 48%, exposure 97%, Sharpe 0.78) | 15.1% / PF 2.28 |
   | MB1 | 12.0% / 30.2% / 1.64 | 12.1% / 20.5% / 1.68 | 14.4% / 31.7% / 1.56 (633 trades) | 13.2% / PF 1.50 |

6. **Stocks, sectors, correlations:**
   - % of stocks profitable OOS: MB2 74%, MB1 57%. All 11 sectors have PF > 1 for MB2.
   - OOS correlation, MB2: SPY 0.55, PKJ-025 0.48, SPY200 A 0.69.
   - OOS correlation, MB1: SPY 0.47, PKJ-025 0.43, SPY200 A 0.63.
7. **Robustness:**
   - MB2's DEV pick is an outlier: the other 3 cells made 0.6-1.3% CAGR with 51-57% DD.
   - Point-in-time S&P universe, MB2: DEV 2.7%, OOS 18.5%.
   - Random-pick Monte Carlo median OOS: MB2 12.3%, MB1 9.5%. The ranked result is at the 97th and 100th percentile, so the 126-day ranking carries much of the edge.
   - The top 10 trades are 84% of MB2's OOS profit (VSAT $96k).
8. **Regimes (OOS annualised, bull / sideways / bear):** MB2 17.1 / 5.1 / 13.8%; MB1 18.0 / 10.2 / −5.6%; SPY 13.0 / −12.8 / 52.8%. Bear labels lag rebounds.
9. **Pine:** none.
10. **Status:**
    - **MB2 PROMISING.** It missed only the independence criterion (corr 0.69 with SPY200 A).
    - **MB1 EXPERIMENTAL.**
    - Next step: walk-forward and survivorship-complete data before any paper test; it is a long-equity trend sleeve, not a new independent edge.

### PKJ-044 — Mean reversion: MR2 RSI(14) < 30 in uptrend and MR1 Bollinger lower band (both EXPERIMENTAL)
1. **Name and category:** mean reversion, long only, slower than PKJ-025, with no SPY gate.
2. **Exact rules:**
   - **MR2:** RSI14 < 30 AND close > SMA200 → buy next open. Exit when RSI14 > 50 or after 30 bars. Rank: lowest RSI14.
   - **MR1:** close < SMA20 − 2·stdev20 AND close > SMA200. Exit when close > SMA20 or after 20 bars. Rank: lowest %B.
3. **Grid (DEV):**
   - MR2: threshold {30, 35} x max hold {20, 30}.
   - MR1: k {2.0, 2.5} x max hold {10, 20}.
4. **Periods:** see common setup.
5. **Results, CAGR / max DD / PF:**

   | Rule | DEV | VAL | OOS | OOS stress |
   |---|---|---|---|---|
   | MR2 | 8.4% / 16.0% / 1.75 | 7.0% / 10.9% / 1.74 | 8.0% / 37.2% / 1.69 (632 trades, win 72%, exposure 40%) | 6.9% / PF 1.58 |
   | MR1 | 8.3% / 41.5% / 1.19 | 11.4% / 15.9% / 1.41 | 11.3% / 35.6% / 1.30 (1,837 trades) | 7.9% / PF 1.21 |

6. **Stocks, sectors, correlations:**
   - % of stocks profitable OOS: MR2 68%, MR1 66%.
   - Sectors with PF < 1: MR2 Real Estate; MR1 Utilities and Financials.
   - OOS correlation, MR2: SPY 0.67, PKJ-025 0.31, SPY200 A 0.57.
   - OOS correlation, MR1: SPY 0.72, PKJ-025 0.54, SPY200 A 0.74.
7. **Independence from PKJ-025:** 88% (MR2) and 81% (MR1) of entries fall inside an open PKJ-025 trade on the same stock. These are the same dip events held longer.
8. **Robustness and regimes:**
   - Point-in-time universes cut OOS CAGR to 2.4-7.1% (MR2) and 6.1-6.8% (MR1).
   - The ranked result is at about the 43rd percentile of random picks, so ranking doesn't matter.
   - OOS bull / sideways / bear: MR2 6.1 / −10.7 / 41.6%.
9. **Pine:** none.
10. **Status:** **EXPERIMENTAL.**
    - MR2 missed max DD and independence; MR1 also missed stress PF.
    - Don't pursue as a separate strategy; it duplicates PKJ-025.

### PKJ-045 — Bearish / short: SH1 bear-market breakdown short and SH2 SPY trend short (both REJECTED)
1. **Name and category:** short side.
2. **Exact rules:**
   - **SH1:** SPY adjclose < SPY SMA200 AND stock close < SMA200 AND close < lowest close of the prior 20 days AND close ≥ $5 → short next open. Cover when close > SMA20 OR SPY > SMA200, or after 20 bars. Rank: weakest 126-day return.
   - **SH2:** SPY 100% short when SPY adjclose < SMA200 AND SMA200 is below its value 20 bars ago, and not above SMA50. Cover when SPY adjclose > SMA50.
   - Both pay borrow 0.5%/yr (assumption) and dividends.
3. **Grid (DEV):**
   - SH1: breakdown {20, 50} x max hold {20, 40}.
   - SH2: trigger {below, below & falling} x cover {above SMA200, above SMA50}. SH2 had fewer than 100 trades in every cell.
4. **Periods:** see common setup.
5. **Results, CAGR / max DD / PF:**

   | Rule | DEV | VAL | OOS | OOS stress |
   |---|---|---|---|---|
   | SH1 | −16.3% / 83.3% / 0.71 | −6.8% / 41.1% / 0.50 | −6.1% / 56.1% / 0.66 (507 trades) | PF 0.62 |
   | SH2 | +2.6% / 24.1% / 1.66 | −1.6% / 16.1% / 0.22 | −4.4% / 44.0% / 0.11 (15 trades) | PF 0.09 |

6. **Stocks and correlations:**
   - SH1: 19% of stocks profitable OOS; 10 of 11 sectors have PF < 1.
   - OOS correlation, SH1: SPY −0.59, PKJ-025 −0.09, SPY200 A −0.32. These are the only low-correlation candidates.
7. **Robustness:** the point-in-time universe also loses (SH1 OOS −5.4%, DEV −17.6%). The worst OOS calendar years are 2022 (−20%) and 2019 (−18%); losses concentrate in bear-market rallies and V-shaped recoveries.
8. **Regimes:** SH1 gains only on OOS sideways-labelled days (+25% annualised). Bear-labelled days lose heavily (−52% OOS, −27% DEV), because the labels lag the rebounds.
9. **Pine:** none.
10. **Status:** **REJECTED.**
    - **Reason rejected:** negative in VAL and OOS after costs.
    - **Don't repeat:** trend-breakdown stock shorts and SPY-below-200 shorts on daily bars. This is consistent with PKJ-040.
    - **Data gaps:** no borrow or locate data, and 482 delisted names are missing. The missing names would help shorts, but the losses are too large to be explained by that.

### PKJ-046 — Volatility expansion: VE2 range-expansion breakout and VE1 Bollinger squeeze breakout (both EXPERIMENTAL)
1. **Name and category:** volatility contraction / expansion breakout, long only.
2. **Exact rules:**
   - **VE2:** true range ≥ 2.0 x ATR20 (Wilder, as of yesterday) AND close in the top 25% of the day's range AND close > highest close of the prior 20 days AND close > SMA200 → buy next open. Exit after 10 bars. Rank: largest TR/ATR.
   - **VE1:** bandwidth (4·stdev20/SMA20) in the lowest 10% of its trailing 126 days on any of the prior 5 days, then close > upper Bollinger band (20, 2) AND close > SMA200. Exit after 20 bars. Rank: tightest squeeze.
3. **Grid (DEV):**
   - VE2: k {1.5, 2.0} x exit {close < SMA10 / 30 bars, fixed 10}.
   - VE1: q {0.10, 0.20} x exit {close < SMA20 / 40 bars, fixed 20}.
   - No VIX data was available, so the measures are price-only.
4. **Periods:** see common setup.
5. **Results, CAGR / max DD / PF:**

   | Rule | DEV | VAL | OOS | OOS stress |
   |---|---|---|---|---|
   | VE2 | 3.2% / 45.2% / 1.09 | 8.0% / 19.0% / 1.29 | 10.9% / 20.9% / 1.31 (1,977 trades, win 55%, exposure 72%, Sharpe 0.82) | 7.3% / PF 1.21 |
   | VE1 | −0.7% / 46.7% / 0.98 | 11.5% / 11.7% / 1.49 | 7.4% / 33.5% / 1.19 | 5.2% / PF 1.13 |

6. **Stocks, sectors, correlations:**
   - % of stocks profitable OOS: VE2 54%, VE1 67%.
   - VE2 has 5 of 11 sectors with PF < 1.
   - OOS correlation, VE2: SPY 0.53, PKJ-025 0.36, SPY200 A 0.66.
   - OOS correlation, VE1: SPY 0.60, PKJ-025 0.49, SPY200 A 0.76.
7. **Robustness and regimes:**
   - Point-in-time universes, VE2: DEV 0.8-2.2%, OOS 7.6-8.4%.
   - The ranked result is at the 69th percentile of random picks.
   - OOS bull / sideways / bear, VE2: 12.2 / −11.5 / 20.8%.
8. **Works / fails:** VE2 has the lowest drawdown of the long books, but the DEV edge is weak and the result is cost sensitive. This is consistent with PKJ-029 and P1.
9. **Pine:** none.
10. **Status:** **EXPERIMENTAL.** Both missed stress PF and independence; VE2 also missed the share of profitable stocks. VE2 could be watched as a short-horizon diversifier only if real costs are ≤ 0.06%/side.

**Phase conclusion (PKJ-043 to PKJ-046):** no candidate passed. No genuinely independent, repeatable edge was found: the long families are mostly the same equity / trend exposure as SPY200 A, mean reversion duplicates PKJ-025, and the low-correlation shorts lose money. MB2 is the only PROMISING candidate.

---

## S&P 100 validation phase (2026-12-08): MB2 vs PKJ-025 vs SPY Trend A

Research only (laptop, uncommitted). Common setup for PKJ-047 and PKJ-048:
- **Universe:** point-in-time S&P 100, reconstructed from the Wikipedia revision history (`research\universe_compare_20261203\agent1_universe\membership_sp100.csv`). It is high reliability from 2019-03-20 and approximate before that.
- **Windows:** 5y = 2021-11-29 to 2026-11-27; 3y = 2023-11-28 to 2026-11-27. Daily bars only.
- **Portfolio and execution:** $100k, max 10 positions x 10%; signal at the close, fill at the next open.
- **Costs:** base = IBKR Tiered + pass-through + SEC/TAF + 5 bp; STRESS = 3x commissions + 15 bp.
- **Criteria** pre-registered in `F:\pk-research\mb2_validation\CRITERIA.md`.
- **Report:** `F:\pk-research\mb2_validation\MB2_VALIDATION_REPORT.md`. No rule changes.

### PKJ-047 — MB2 Donchian 100/50 (PKJ-043) on the PIT S&P 100 — FAIL
1. **Name and category:** momentum breakout validation, long only.
2. **Exact rules (frozen, unchanged):** close > highest high of the prior 100 days AND close > SMA200 → buy next open. Exit when close < lowest low of the prior 50 days (next open); max hold 252. Rank: highest 126-day return. No SPY filter.
3. **Results, CAGR / max DD / PF / win / trades:**

   | Run | 5y | 3y |
   |---|---|---|
   | MB2, ranked | 2.66% / 25.8% / 1.14 / 35% / 136 | −0.42% / 29.5% / 0.98 / 41% / 83 |
   | MB2, random-pick median (200 seeds) | 4.36% | 2.52% |
   | SPY total return | 11.17% / 24.5% | 18.46% / 18.8% |
   | RSP (equal-weight S&P 500) | 8.70% | 16.08% |
   | EW PIT S&P 100 | 11.88% | 18.16% |

4. **Costs (5y):** stress PF 1.11; one-day delay PF 1.20; break-even +0.50%/side. 3y is already negative at base.
5. **Concentration:** the top 10 trades are 437% of 5y net P&L. Without them: −12.0%/yr, PF 0.53. Re-running without those 10 symbols gives −2.41%.
6. **Ex-VSAT (300-stock universe; VSAT is not an S&P 100 member):**

   | Window | With VSAT | Ex-VSAT |
   |---|---|---|
   | 5y | 17.38% | 15.75% |
   | 3y | 25.98% | 24.48% |
   | 2016-2026 | 15.58% | 14.99% |

7. **Walk-forward:**
   - PIT S&P 100, 2009-2026: 10.19% CAGR; 83% of calendar years and 87% of rolling 12-month windows positive; beat SPY in only 28% of years and 33% of windows.
   - PIT S&P 500, 2001-2026: 8.99% CAGR, DD 43.5%.
8. **Secondary checks (not used for the verdict):**
   - PIT S&P 500: 5y 20.35%, 3y 34.75% (stress PF 2.25 and 2.47). The top 10 trades are 121% of 5y P&L (STX, PLTR, WDC, MU, LRCX…), and random picks give 7.2%.
   - Survivorship: current-member S&P 100 gives 17.0% vs PIT 2.7% (5y).
   - No 252-bar cap (diagnostic): 5y 3.20%, 3y 1.48%.
9. **Pine:** none.
10. **Status:** **FAIL** on C1, C2, C3 and C4.
    - **Recommendation:** move on to the next strategy family. Do not re-optimize MB2.
    - **Don't repeat:** 100/50 Donchian breakouts on large-cap universes; the edge is a few momentum outliers.

### PKJ-048 — PKJ-025 and SPY Trend A rerun under the same S&P 100 conditions — both FAIL
1. **Name and category:** rerun of the existing strategies, rules unchanged.
   - PKJ-025 = phase-2 engine. Rank: lowest RSI(2).
   - SPY Trend A = stock adjclose > its own SMA200 on the last trading day of the month, next-open fill. Neutral random selection (200 seeds, median); highest adjclose/SMA200 shown as a reference.
2. **PKJ-025 results:**
   - 5y: 3.91% / DD 22.1% / PF 1.09 / win 62% / 1,905 trades. 3y: 9.68% / 14.6% / 1.17.
   - 5y: 2x commissions + 10 bp gives −0.39%; STRESS gives −4.56% (PF 0.90); one-day delay gives PF 0.96; break-even +0.05%/side.
   - Top 10 = 65% of 5y P&L (ex-top-10 1.43%, PF 1.03).
   - Walk-forward, PIT S&P 100 2009-2026: 6.73%, 72% of years positive.
   - The book holds fewer than 10 positions on 57% of days and is empty on 23%.
   - **FAIL** (C1, C2, C4, C6). This confirms PKJ-025's cost fragility seen in phase 2.
3. **SPY Trend A results:**
   - 5y: 8.43% / DD 23.8% / PF 1.92. 3y: 15.14% / 20.6% / 2.93.
   - 5y stress PF 1.69; break-even +1.9%/side.
   - Walk-forward, PIT S&P 100: 17.5% CAGR but DD 43.8%; 89% of years and 91% of rolling 12-month windows positive.
   - It trails SPY in 5y and 3y.
   - Top 10 trades > 100% of P&L: ex-top-10 CAGR is negative in the ranked run (−15.8%) and in 98% of 50 random runs (median −7.3%). Highest-ratio ranking raises 5y CAGR to 12.1% but DD to 43.8%.
   - **FAIL** under C4 (pre-registered), passing all other criteria.
4. **Survivorship (5y, current members vs PIT S&P 100):** PKJ-025 10.6% vs 3.9%; SPY Trend A 27.2% vs 12.1%.
5. **Status:**
   - None of the three strategies has a repeatable edge on the PIT S&P 100 over the last 5 and 3 years after realistic IBKR costs.
   - SPY Trend A is the most robust to costs and the most consistent, but it is a market-beta trend sleeve whose gains are concentrated in a few holdings, not an edge over SPY.

## New-edge research batch (2026-12-08, late evening): C1 seasonality, C2 overnight/daytime, C3 insider clusters - CLOSED

Research only. Rules frozen before counting (`F:\pk-research\stage1_new_edges_signal_counts_v2\RULES_FROZEN.txt`, SHA256 A5044E6D...1B0474). Counting only first, then staged tests with owner approval. No production, scanner or app changes; nothing approved for live trading.

### PKJ-059 — C1 Same-calendar-month seasonality — REJECTED 2026-12-08 after 1-year screen

1. **Name and category:** same-calendar-month seasonality, long only, PIT S&P 100.
2. **Exact rules (frozen):** on the last trading day of month M-1, score = average excess return (stock minus equal-weight signal-date PIT members) in calendar month M over the previous 5 years (all 5 needed); buy top 10; hold month M; no stop; no regime filter. Tests used next-trading-day-open execution (owner-required; differs from the frozen close entry - execution assumption only).
3. **Signal count:** 84 monthly cohorts (signals at month-ends 2019-12-31 .. 2026-11-30); 130 positions in the last 12 months. Data quality passed.
4. **1-year test** (12 target months Dec 2025 - Nov 2026; $10,000, 10 equal-weight; costs 0.05% + 0.10% per side):
   - C1 net **-3.88%** (gross -0.88%) vs SPY **+9.52%** and EW PIT S&P 100 **+13.61%**.
   - Max drawdown -34.2%. Profit factor 0.99. Win rate 49.2%. 120 position-cohorts.
5. **Status:** **REJECTED** 2026-12-08 by Purushotham after the 1-year screen (net -3.88% vs SPY +9.52%). No tuning or variations; no further test.
6. **Source:** `F:\pk-research\stage1_new_edges_signal_counts_v2\REPORT.md`; `F:\pk-research\stage2_seasonality_c1_1y\REPORT_C1_1Y.md`.

### PKJ-060 — C2 Overnight vs daytime clienteles — REJECTED 2026-12-08 after 3-year validation

1. **Name and category:** overnight vs daytime clienteles (gap-up then intraday fade), long only, PIT S&P 100.
2. **Exact rules (frozen):** score = number of the 21 sessions ending at the month-end d with overnight > 0 (open / prior close) and intraday < 0 (close / open); tie-break = larger mean overnight; buy top 10 at the month-end; exit next month-end. Tests used next-trading-day-open execution.
3. **Signal count:** 84 monthly cohorts. Yahoo opens checked against Nasdaq.com historical: reliable enough for C2.
4. **1-year test** (Dec 2025 - Nov 2026): net **+13.94%**, profit factor 1.36, max drawdown -15.3%. Beat SPY (+9.52%) and roughly matched EW S&P 100 (+13.61%). Heavily concentrated in a few trades (NOW, TXN).
5. **3-year validation** (36 target months Dec 2023 - Nov 2026):
   - C2 net **+30.09%** (CAGR 9.16%) vs SPY **+67.34%** and EW S&P 100 **+66.58%**.
   - Yearly blocks vs EW: -6.6, -20.1, +0.5 points.
   - Beat EW in only 2 of 25 rolling 12-month windows; monthly correlation with EW 0.78.
   - Without its top 5 trades: +6.2% over 3 years.
   - No 5-year test run.
6. **Status:** **REJECTED** 2026-12-08 by Purushotham after the 3-year validation. It made money but did not beat holding the market. No tuning, no production integration, no live trading.
7. **Source:** `F:\pk-research\stage2_overnight_c2_1y\REPORT_C2_1Y.md`; `F:\pk-research\stage2_overnight_c2_3y\REPORT_C2_3Y.md`.

### PKJ-061 — C3 Insider opportunistic cluster buys — NOT TESTED (too few signals)

1. **Name and category:** insider opportunistic cluster buys from SEC Form 4. S&P 100 PIT primary; S&P 500 PIT side check.
2. **Exact rules (frozen):** non-derivative code P purchases by an officer or director, no 10b5-1 flag, >= $100k per filing, opportunistic (not routine); cluster = >= 2 distinct opportunistic buyers within 14 calendar days; entry = first regular open after acceptance of the completing filing; hold 20 sessions, 8% stop (not evaluated).
3. **Signal count:** **59** S&P 100 events (~8.5/year; 12 in the last year); S&P 500 side check **266** (~38/year). SEC Form 4 data adequate for counting.
4. **Backtests:** none. Too few S&P 100 signals to test.
5. **Status:** **NOT TESTED** (too few signals). Research batch C1/C2/C3 closed.
6. **Source:** `F:\pk-research\stage1_new_edges_signal_counts_v2\REPORT.md`.

**Batch status:** CLOSED 2026-12-08. C1 rejected, C2 rejected, C3 not tested.
**Lesson:** a strategy making money is not an edge unless it beats holding the market (SPY and equal-weight S&P 100) after costs and realistic execution. No rescue by tuning. Next focus: a genuinely independent stock-selection edge. Nothing approved for live trading.
