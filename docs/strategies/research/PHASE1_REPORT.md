# PK Trading — overnight Pine strategy research (Dec 7–8, 2026)

## Bottom line
- **No intraday (5m/15m/30m, flat-at-close) strategy passed.** All 15+ intraday families lost money after costs on held-out data, or had too few trades to judge.
- **One edge passed every check: a daily RSI(2) pullback in an uptrend (candidate C).** It is a swing strategy, holding about 4–5 days.
  - It passed on validation data it was never tuned on, on all 6 tradable symbols.
  - It also passed on 11 extra symbols that were never used for selection.
  - Every nearby parameter setting is profitable on validation.
- H1 is the same signal executed on a 60m chart, and C-G is C with a bear-market filter. They are variants of one edge, not independent strategies.
- PK Strat's ideas (early VWAP/OR entries, continuation) do not make money on real candles after costs (F01/F02 below). This matches the GB-50 finding: its profits came from Heikin Ashi fills.

## Method
- **Data:** yfinance (free), regular hours, US/Eastern.
  - 5m/15m/30m: 2026-09-14 → 2026-12-07 (60 days, the free maximum)
  - 60m: 2024-01-10 → 2026-12-07 (NBIS from 2024-12, CBRS from 2026-05)
  - Daily: 2021-12 → 2026-12
  - Symbols: NVDA, TSLA, AVGO, CBRS, NBIS, AAPL, SPY, with QQQ/SPY as benchmarks
  - Out-of-universe daily check: QQQ, MSFT, AMZN, META, GOOGL, AMD, IWM, JPM, XOM, COST, NFLX
  - PK's IBKR/production data on the box was deliberately not used.
- **Engine** (`scripts/engine.py`, numba):
  - The signal is computed on a closed bar and the entry fills at the next bar's open.
  - Stops and targets are fixed at signal time. A gap through a stop fills at the open. If stop and target fall in the same bar, the stop wins.
  - The ATR trail updates on the close. Signal exits fill at the next open. Intraday families go flat at the session's last close.
  - Higher-timeframe and daily inputs use only completed bars.
  - Sanity tests passed: exact match to a manual open→close calculation, random entries lose by roughly the costs, and a deliberately cheating signal gives PF 173 gross.
- **Costs:** commission 0.04% per side plus slippage of max(0.02%, $0.02) per side, about 0.12% round trip. That is harsher than TradingView's 2 ticks.
  - The cost is the main killer of 5m strategies: it is close to SPY's 5m bar range.
- **Sizing:** metrics use 10% of equity per trade, compounding, the same as the Pine percent_of_equity 10. Max DD is quoted at that size.
- **Splits (declared before testing):**
  - Intraday: dev 2026-09-14 → 10-31, validation 11-02 → 12-07.
  - 60m and daily: dev before 2025-07-01 (includes 2022 bear, 2023–24 bull, Mar–Apr 2025 crash), validation 2025-07-01 → 2026-12-07 (includes the Nov 2026 AI selloff).
- **Selection:**
  - Each family had a small, pre-declared grid.
  - The pick per family/timeframe was the best dev score of 0.5·PF + 0.5·(neighbour-average PF), with at least 60 dev trades for intraday and 100 for 60m/daily.
  - Finalists were frozen, then validated once (`scripts/evaluate.py`).
  - Robustness checks: bootstrap P(PF>1), Monte-Carlo 95% drawdown, parameter neighbourhood, out-of-universe symbols, regime table, and half-year walk-forward.
- **Regimes** use the prior day's SPY:
  - bull: close above a rising SMA50
  - bear: close below a falling SMA50
  - sideways: otherwise
  - high volatility: 20-day volatility above 25%

## Every family tried (full rows in PROGRESS.md)
| # | Family | Best dev PF (tf) | Validation | Verdict |
|---|---|---|---|---|
| F01 | PK Strat EARLY on real OHLC (VWAP reclaim / OR30 break, RVOL, close strength) | 0.76 on 60m (n145); 5m–30m too few trades (9–18) | – | discard |
| F02 | PK Strat CONFIRMED continuation (8 bars above VWAP, EMA9>20, RVOL) | 0.58–0.64 | – | discard |
| F03 | Trend breakout (EMA20>50, ADX, N-bar high) | 0.51–0.89 | – | discard |
| F04 | Pullback-reclaim v2 (VWAP/EMA20 touch, prior-high reclaim) | 0.42–0.93 | – | discard (same failure as GB-49) |
| F05/F05b | VWAP reclaim after flush (±short mirror) | 1.24 on 5m (n66) | not run, weak dev neighbourhood | discard |
| F06/F06b | Volume-expansion breakout (RVOL≥3, N-bar break, strong close) | 1.64 on 5m (n60); 2.28 on 60m (n33) | **0.40 (5m), 0.62 (60m)** | FAIL |
| F07 | Mean reversion in ranges (BB/RSI, ADX low) | 0.61–0.77 (gross 1.3 on 5m, eaten by costs) | – | discard |
| F08 | Liquidity sweep / failed breakdown (PDL, swing, OR) | 0.66–0.94 | – | discard |
| F09 | PDH / OR-high breakout | 0.46–1.18 (n26) | – | discard |
| F10 | Supertrend + ADX intraday | 0.66–1.09 | – | discard |
| F11 | Relative strength vs SPY leaders/laggards | 0.65–0.91 | – | discard |
| F12 | Heikin Ashi as signal only, real fills | 0.59–0.94 | – | discard |
| F13 | Late-day intraday momentum | 0.47–0.75 | – | discard |
| F14 | Volume features (OBV lead, buy-pressure) | 0.30–0.85 | – | discard |
| F15/F15b | Gap ≥2% go/fade on OR30 break, 2R | 1.27 on 60m (n184, 6/6) | **1.08 (n207, 6/7)**; 15m 0.66, 30m 0.78 | near-miss |
| S1 | Supertrend swing (60m/daily) | 1.60 (60m), 4.26 (1d) | 0.77, 0.48 | FAIL (dev was a beta bull run) |
| S3 | Donchian breakout + SMA200 swing | 2.19 (60m), 3.37 (1d) | 0.72, 0.56 | FAIL |
| S4 | HA-signal swing, real fills | 1.75 (1d) | 0.99 | FAIL |
| **S2** | **RSI(2) pullback above SMA200, exit close>SMA5 (daily)** | **2.02 (n162, 5/5)** | **2.29 (n124, 6/6)** | **PASS → C** |
| H1 | S2 setup executed on a 60m chart | 2.17 (n96) | 2.46 (n124) | PASS (variant of C) |
| Gate | Regime gate: skip when SPY is below a falling SMA50 | – | see C-G | PASS, flagged |

The market-regime and RS gates were tested inside F06b (SPY above or below VWAP) and F11. They did not rescue any intraday family.

## Finalists

### C — RSI(2) pullback in an uptrend (daily, long only) — `pine/PKR_C_RSI2_Pullback_Daily.pine`
- **Idea:** buy a short, sharp dip inside a long-term uptrend, and sell into the first bounce.
- **Entry:** at the daily close, if close > SMA(200) and RSI(2) < 15, buy at the next day's open.
- **Exit:** at the daily close, if close > SMA(5), or after 10 bars in the trade, sell at the next open. There is no stop by default.
  - A 3×ATR(14) stop variant tested about the same: val PF 2.31.
- **Settings:** RSI 2, level 15, SMA 200, exit SMA 5, max hold 10, 10% of equity per trade.

| Universe | Split | Trades | PF | Win % | Avg win | Avg loss | Exp/trade | Avg R* | Max DD (10% size) | MC 95% DD | Symbols + | Bootstrap P(PF>1) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| core | dev | 162 | 2.02 | 72.8 | +3.12% | −4.13% | +1.15% | 0.40 | 6.9% | 5.7% | 5/5 | 99.5% |
| core | **val** | **124** | **2.29** | 68.5 | +3.73% | −3.56% | **+1.44%** | 0.29 | 4.6% | 5.3% | **6/6** | 99.6% |
| extra 11 | dev | 334 | 1.48 | 63.8 | +2.14% | −2.54% | +0.44% | 0.17 | 4.2% | 5.1% | 9/11 | 99.4% |
| extra 11 | **val** | **179** | **1.63** | 65.9 | +2.04% | −2.41% | +0.52% | 0.20 | 2.2% | 4.0% | **10/11** | 97.9% |

\*R uses a 1×ATR nominal risk because there is no stop.

**Per symbol** (trades / PF):

| | AAPL | AVGO | NVDA | SPY | TSLA | NBIS |
|---|---|---|---|---|---|---|
| dev | 31 / 1.51 | 39 / 3.52 | 34 / 3.22 | 37 / 2.58 | 21 / 1.10 | – |
| val | 24 / 2.59 | 18 / 1.96 | 21 / 1.31 | 26 / 1.56 | 14 / 2.22 | 21 / 3.20 |

CBRS has fewer than 200 daily bars, so it gets no signals.

**By regime** (core, trades / PF):

| | bull | sideways | bear |
|---|---|---|---|
| dev | 112 / 1.85 | 38 / 6.74 | 12 / 0.40 |
| val | 88 / 2.51 | 26 / 8.28 | 10 / 0.33 |

**17 symbols, all periods:**
- By regime: bull 561 / 1.93, sideways 175 / 2.50, bear 63 / 0.46, high volatility 8 / 0.42.
- By half-year: PF above 1 in 8 of 9 halves (2025H1 0.82: the Mar–Apr 2025 crash). 2025H2 2.94, 2026H1 1.60, 2026H2 1.69.
- Last 60 days (Sep 14 – Dec 7, 2026): 40 trades, PF 0.62. It is currently in a drawdown, during the AI selloff.

**Parameter neighbourhood** (validation PF, core):
- RSI level 5 → 6.71 (n48), 10 → 2.75, 15 → 2.29, 20 → 1.85.
- Exit SMA10 and the 3-ATR stop variants range from 1.78 to 6.71.
- All 16 settings are above 1. The edge is broad, not a lucky point.

**Strengths:**
- Simple, with a long research history behind the idea.
- No drop from dev to validation.
- Works across tech, index, financial and energy names.
- About 70% winners.

**Weaknesses:**
- Avg loss is bigger than avg win.
- No stop by default; the worst single trade was −25%.
- Loses in bear regimes.
- Only 14–39 trades per symbol, about 5–8 trades a year per symbol.
- Daily swing, not intraday.

**Where it works:** large-cap stocks and ETFs in an uptrend, daily chart.

**Limitations:**
- Needs 200 daily bars, so no CBRS and NBIS only from 2025-08.
- Overnight gap risk.
- 10% sizing keeps drawdowns small; at full size, drawdowns are roughly 5–10× larger.

### C-G — C plus a no-bear gate (same Pine file, input "No-bear gate" ON)
- Skips entries when SPY is below a falling SMA50 on the signal day.
- Results:
  - core dev: 150 trades, PF 2.35, 74.7% wins
  - core **val: 114 trades, PF 2.89**, 71.9% wins, max DD 2.8%, 6/6 symbols
  - extra 11, val: 163 trades, PF 1.89, 9/11 symbols
- **Honesty flag:** I added the gate after seeing the full-sample regime table, which included validation data. Dev alone shows the same bear-regime loss (core 12 trades PF 0.40, extra 25 trades PF 0.59), so the gate isn't fitted to validation. Still, its validation number isn't fully clean.

### H1 — C's setup traded on a 60m chart — `pine/PKR_H1_RSI2_Setup_60m.pine`
- **Setup:** the prior completed day has close > SMA200 and RSI(2) < 15.
- **Entry:** at the close of the first 60m bar, so it fills at the 10:30 ET open.
- **Exit:** at the last bar of the day, if close > SMA5 of daily closes (fills at the next morning's open). Max hold 60 bars.
- **Results:** dev (2024-01 → 2025-06) 96 trades, PF 2.17, 73% wins; **val 124 trades, PF 2.46**, 69% wins, max DD 3.6%, 6/6 symbols.
- Entering on a VWAP cross instead of the 10:30 open was no better (val 2.34).
- On 15m/30m, only the last 60 days of data exist: 14 trades, a loss, which matches C's recent drawdown.
- It is not independent of C; it is the same edge with a different entry time.

### Near-miss — E: gap ≥2% go/fade on an OR30 break, 2R target, flat at close (60m)
- dev: 184 trades, PF 1.27, 6/6 symbols. val: 207 trades, **PF 1.08**, 6/7 symbols, exp +0.07%.
- It fails the PF ≥ 1.2 bar and failed on 15m/30m (0.66/0.78). No Pine was written.

## Robustness-ranked comparison
| Rank | Candidate | TF | Dev PF | Val PF | Val trades | Val win % | Val exp | Val max DD (10%) | Symbols + (val) | Out-of-universe val | Clean selection? |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | C RSI2 pullback | 1D | 2.02 | 2.29 | 124 | 68.5 | +1.44% | 4.6% | 6/6 | PF 1.63, 10/11 | yes |
| 2 | H1 (C on 60m) | 60m | 2.17 | 2.46 | 124 | 68.5 | +1.66% | 3.6% | 6/6 | – | yes (same edge) |
| 3 | C-G (C + no-bear gate) | 1D | 2.35 | 2.89 | 114 | 71.9 | +1.76% | 2.8% | 6/6 | PF 1.89, 9/11 | partly (flag) |
| – | E gap go/fade (near-miss) | 60m | 1.27 | 1.08 | 207 | 50.7 | +0.07% | 2.8% | 6/7 | – | yes, fails PF bar |
| – | Best intraday (F06 RVOL breakout 5m) | 5m | 1.64 | 0.40 | 43 | 23.3 | −0.59% | 3.1% | 0/7 | – | FAIL |

C-G has the highest validation PF but ranks 3rd, because its gate was chosen after seeing data that included the validation period.

## Honest notes
- **Intraday:** none of the families met the criteria. The 60-day free intraday window is short, and in it NVDA, NBIS and CBRS fell 40–58%. Even so, the families showed no pre-cost edge large enough to beat 0.12% round-trip costs.
- **Trend-following swing:** looked excellent on 2022–mid-2025 dev data, then failed on validation. A dev period dominated by a mega-cap bull run flatters any long-only trend system.
- **Results in TradingView will differ slightly.** TV uses 2-tick slippage (cheaper) and a different data vendor; see tv_test_plan.md.
- Heikin Ashi was tested only as a signal source with real fills (F12, S4). Neither held up.

## Files
- `scripts/` — engine.py, strategies.py, strategies2.py, runner.py, analyze_dev.py, evaluate.py, robust_c.py, wf_c.py, gate_c.py, final_c.py, run_h1.py, sanity.py, fetch.py
- `results/` — trades_*.parquet, dev_best*.csv, finalists_*.csv, final_c.csv
- `pine/` — PKR_C_RSI2_Pullback_Daily.pine (C, C-G and the optional stop), PKR_H1_RSI2_Setup_60m.pine
- `tv_test_plan.md`, `PROGRESS.md`, `HANDOFF.md`

## Final: robustness ranking, TradingView confirmation, next steps (updated 2026-12-08 ~00:40 ET)

### TradingView confirmation (daily Candles, RTH; see TV_RESULTS.md; script compiled unmodified)
Pooled TV PF is solved from each symbol's net P&L and PF (GL = net / (PF − 1), GP = PF × GL).

| Variant | Split | TV pooled PF | TV trades | Python pooled PF | Python trades |
|---|---|---|---|---|---|
| C | validation | **2.40** | 125 | 2.29 | 124 |
| C | development | 1.76 | 195 (193 excl. NBIS's 2) | 2.02 | 162 |
| C-G | validation | **3.05** | 115 | 2.89 | 114 |
| C-G | development | 1.79 | 169 | 2.35 | 150 |

- Validation, every symbol profitable in TV: C — SPY 1.68 (26), NVDA 1.28 (21), TSLA 2.70 (13), AVGO 1.95 (18), AAPL 2.62 (24), NBIS 3.35 (23); win 69.6%.
- Validation C-G: SPY 2.69, NVDA 4.02, TSLA 2.94, AVGO 1.95, AAPL 2.61, NBIS 3.35.
- **Why dev differs:** SMA200 warm-up. Python's daily data begins 2021-12-08, so its SMA200 exists only from 2022-09-23. TradingView's chart has years of earlier history, so its SMA200 is ready at the dev window start.
  - A check with 10 years of data to warm up the SMA200 reproduces TV dev: 193 trades, PF 1.77.
  - The 30 extra trades from Dec 2021 – Sep 2022 (2022 bear) had PF 1.07, which lowers dev PF on SPY/NVDA/AVGO.
  - It is a data-start difference, not a logic difference. Nothing was re-tuned.
  - Seen another way: the 2022 bear trades are weak, which supports the bear-regime awareness.

### Final robustness-ranked candidates
| Rank | Candidate | TF | Python dev PF | Python val PF | TV val PF | Val trades (TV) | Val win % | Val max DD (10%) | Symbols + (val) | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | C — Daily RSI-2 mean reversion in uptrend | 1D | 2.02 | 2.29 | 2.40 | 124 / 125 | 68.5 / 69.6 | 4.6% | 6/6 (and 10/11 extra) | Validated (Python + TV Candles); not paper traded |
| 2 | C-G — C + no-bear gate | 1D | 2.35 | 2.89 | 3.05 | 114 / 115 | 71.9 | 2.8% | 6/6 (9/11 extra) | Validated (Python + TV Candles); gate partly informed by validation; not paper traded |
| 3 | H1 — C setup on 60m chart | 60m | 2.17 | 2.46 | not tested | 124 | 68.5 | 3.6% | 6/6 | Passed screening; TV pending |
| – | E — gap ≥2% go/fade + OR30 break, 2R | 60m | 1.27 | 1.08 | – | 207 | 50.7 | 2.8% | 6/7 | Near-miss |
| – | All intraday (5m–30m) families | 5m–30m | ≤1.64 | ≤0.40 best checked | – | – | – | – | – | Rejected |

C is ranked above C-G because C-G's gate was partly informed by validation data. C-G is the better choice for live use, since it adds regime awareness.

### Recommended next steps
1. Paper trade C-G on daily (long only, 10% of equity per trade, normal Candles).
2. Add a 3×ATR stop as an option (already an input in the C Pine file; Python val PF 2.31 with it).
3. Run H1 on TradingView later.
4. Use regime awareness: avoid bear markets (SPY below a falling 50-day average). C is currently in a drawdown (last 60 days PF 0.62).
