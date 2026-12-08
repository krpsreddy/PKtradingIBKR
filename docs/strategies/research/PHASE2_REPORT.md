# Phase 2 — PKJ-001 robustness, ATR stop, bear filters, new daily swing strategies, portfolio

## Declared before any test (2026-12-08 00:50 ET)
- **Data:** yfinance daily, 2000-01-03 → 2026-12-07, split-adjusted, not dividend-adjusted. SMA200 is warmed up from 2000.
- **Costs:** 0.04% commission per side plus slippage of max(0.02%, $0.02) per side. Signals on the daily close, fill at the next open. Long only. 10% of equity per trade.
- **Universes:**
  - Core + phase-1 extra (17): NVDA, TSLA, AVGO, NBIS, AAPL, SPY, QQQ, MSFT, AMZN, META, GOOGL, AMD, IWM, JPM, XOM, COST, NFLX.
  - **Holdout B (15, never used before):** UNH, HD, LLY, CAT, KO, PG, WMT, JNJ, CVX, BA, DIS, MRK, HON, PEP, ORCL.
    - JPM, XOM, MSFT, AMZN, GOOGL, META, AMD, NFLX, QQQ, IWM and COST from the example list overlap phase 1, so I replaced them.
    - XLF and XLE are used only in the breadth basket, not as test symbols.
- **Periods (by entry date):**
  - **Development:** 2021-12-08 → 2025-06-30, on the 17-symbol universe. All new filters and strategies are developed here only.
  - **Holdout A (untouched):** 2005-01-01 → 2021-12-07, on the 17-symbol universe (each symbol where history exists). Includes 2008, 2011, 2015–16, 2018 Q4 and 2020.
  - **Holdout B (untouched symbols):** the 15 new symbols, 2005-01-01 → 2026-12-07. Also reported as B-pre (before 2021-12-08).
  - **Validation (SEEN):** 2025-07-01 → 2026-12-07, 17 symbols, reported separately and labelled "seen".
- **Regime (prior day's SPY):**
  - bull: close > SMA200 and SMA200 rising (above its value 20 days earlier)
  - bear: close < SMA200 and SMA200 falling
  - sideways: otherwise
- **Volatility:** prior day's VIX close, in fixed buckets <15, 15–20, 20–30 and ≥30 (fixed thresholds, so no lookahead), plus SPY ATR% terciles over the full sample for reporting only.
- **Rule:** each holdout is evaluated once per finalist. Selection and tuning use development only.

## Bottom line
- **PKJ-001 holds up on untouched data.** Holdout A (2005–2021, 2729 trades): PF 1.47. Holdout B (15 new symbols, 3266 trades): PF 1.12, a weaker but positive edge on defensive and value names. Every one-at-a-time variant stays profitable on both holdouts.
- **No ATR stop helps.** Every stop from 2× to 5× lowers PF, and none of them cuts the worst losses, which come from overnight gaps.
- **Best bear filter: SPY SMA50 rising** (chosen on dev only). Holdout A PF 1.64 vs 1.47; holdout B 1.15 vs 1.12. It helps in slow bears (2008) but not in fast crashes (2018 Q4, 2020, 2022).
- **New strategies:** the RS rotation (N4) is the only useful complement: holdout B PF 1.23, correlation 0.41 with PKJ-001. It is regime-dependent and weak on the seen validation period (0.88–1.15). The other trend families pass the holdouts but overlap N4. IBS and capitulation strategies are rejected.
- **Portfolio:** PKJ-001-G plus N4 with at most 10 positions gives CAGR 7.9%, max DD 14.7% and Sharpe 1.10. PKJ-001-G alone: 4.8% / 8.2% / 0.90.

## Ranked table (robustness first; dev / holdouts / seen kept separate)
| Rank | ID | Strategy | Dev PF (n) | Holdout A PF (n) | Holdout B PF (n) | Seen val PF (n) | Status |
|---|---|---|---|---|---|---|---|
| 1 | PKJ-025 | PKJ-001 + SPY SMA50 rising filter | 1.64 (496) | 1.64 (2308)* | 1.15 (2702) | 2.39 (273) | Recommended for paper trading |
| 2 | PKJ-001 | Baseline RSI-2 | 1.55 (565) | 1.47 (2729)* | 1.12 (3266) | 1.95 (303) | Validated (Python + TradingView) |
| 3 | PKJ-026 | RS rotation, top 5 of 126-day return | 2.85 (138) | 3.08 (616)* | 1.23 (893) | 1.15 (54); 0.88 on the 32-symbol list | Passed screening; regime-dependent |
| 4 | PKJ-027 | Regime-aware 100-day breakout | 2.75 (140) | 1.88 (732)* | 1.18 (767) | 1.15 (75) | Passed; not selected (correlation 0.69 with N4) |
| 5 | PKJ-028 | EMA20 pullback in trend | 1.38 (258) | 1.65 (1325)* | 1.13 (1613) | 1.38 (134) | Passed (weak); not selected |
| 6 | PKJ-029 | Volatility squeeze breakout | 2.51 (106) | 1.57 (558)* | 1.21 (513) | 0.39 (37) | Watch (small sample) |
| – | PKJ-030 | IBS < 0.1 | 1.54 (706) | 1.42 (3117)* | 1.04 (3800) | 1.45 | Rejected (duplicates PKJ-001) |
| – | PKJ-031 | Capitulation volume reversal | 0.19–0.73 (≤18) | – | – | – | Rejected |

\* Holdout A uses the 17 symbols picked in 2026 (NVDA, TSLA, NFLX and others), so it has survivorship bias. That inflates trend and momentum results the most. Holdout B is the fairer test.

The figures above are for the 17-symbol universe (holdout B: 15 symbols). Each family's grid had only 4 settings, chosen on dev with the score 0.5·PF + 0.5·neighbour PF.

## PKJ-001 variants (one change at a time)
The full table is in the journal's PKJ-001 appendix and in results/pkj001_variants.csv.
- **RSI(2) threshold:** holdout A ranges from 1.39 (25) to 1.69 (5).
- **Trend filters:** SMA150, EMA200, SMA100, rising SMA200 and none all fall between 1.34 and 1.49 on A.
- **Exits:** SMA3 to SMA10 and RSI > 70 all fall between 1.45 and 1.56 on A.
- **Max hold:** 5, 7 and 15 days give 1.33–1.53 on A.
- **Regimes:** by the SPY SMA200 regime, bull is 1.40, sideways 1.10 and bear 1.26.
- **VIX:** the edge is weakest when VIX < 15 (1.18) and best when VIX ≥ 30 (1.74).
- **Sectors:** energy fails (0.96).
- **Gaps:** gap-down entries do best. The worst trade is −22% to −28% in every period.

## ATR stop comparison (PKJ-001, stop measured from the entry price)
| Stop | Dev PF | Holdout A PF / worst | Holdout B PF / worst | Seen val PF | Holdout A stops / cut recoveries / prevented >5-pt losses |
|---|---|---|---|---|---|
| none | 1.55 | 1.47 / −28.5% | 1.12 / −24.2% | 1.95 | – |
| 2× | 1.27 | 1.28 / −27.0% | 1.03 / −16.1% | 1.68 | 610 / 54 / 31 |
| 2.5× | 1.29 | 1.31 / −27.0% | 1.05 / −16.1% | 1.75 | 394 / 32 / 22 |
| 3× | 1.32 | 1.34 / −29.3% | 1.06 / −17.4% | 1.77 | 270 / 14 / 16 |
| 4× | 1.45 | 1.35 / −39.1% | 1.07 / −24.2% | 1.89 | 135 / 4 / 8 |
| 5× | 1.51 | 1.42 / −28.5% | 1.07 / −24.2% | 2.00 | 69 / 1 / 6 |

- Net return and max DD (in results/atr_stops.csv) are also worse with stops. For example, holdout A net is +249% with no stop and +194% with a 3× stop; max DD is 12.9% vs 15.4%.
- Why: overnight gaps go straight through the stops. Stopped trades often re-enter on a new signal and lose again. Many stopped trades would have closed as smaller losses at the SMA5 exit anyway.
- **Verdict:** no stop. Control risk with position size (10%) and the market filter. The stop stays as an optional Pine input, off by default.

## Bear-market protection
- **Method:** 8 candidate filters were tested on dev only. The rule was declared beforehand: keep at least 60% of trades, beat baseline PF, then rank by net return.
- **Picked:** SPY SMA50 rising and the PKJ-003 gate. Both were then checked once on the holdouts.

| Filter | Dev PF (n) | Holdout A PF (n) | Holdout B PF (n) | 2008 | 2011 | 2015–16 | 2018 Q4 | Feb–Apr 2020 | 2022 |
|---|---|---|---|---|---|---|---|---|---|
| none | 1.55 (565) | 1.47 (2729) | 1.12 (3266) | 0.41 | 0.50 | 1.46 | 0.47 | 0.42 | 0.86 |
| **SPY SMA50 rising** | 1.64 (496) | **1.64 (2308)** | 1.15 (2702) | 4.03 | 0.97 | 1.08 | 0.26 | 0.31 | 0.52 |
| PKJ-003 gate | 1.62 (502) | 1.67 (2409) | 1.15 (2824) | 1.35 | 0.63 | 1.23 | 0.26 | 0.38 | 0.53 |

- The bear-episode columns pool the 17 and holdout-B symbols.
- **Best: SPY SMA50 rising.** It was chosen without seeing any holdout. The PKJ-003 gate, earlier flagged as biased, now has independent support from holdout A (1.67), but the dev-chosen filter does as well.
- **Limitation:** both filters lag fast crashes (2018 Q4, 2020) and 2022.
- **Rejected on dev:** SPY > SMA200, SPY > SMA200 with SMA50 > SMA200, VIX < 30, breadth ≥ 40%, the stock's own 52-week drawdown limit, and not-bear (none improved dev PF).

## H1 (60m) vs daily: TradingView, validation period
| | Daily C | H1 60m |
|---|---|---|
| Trades (6 symbols) | 125 | 126 |
| PF | 2.40 | 2.59 |
| PF without NBIS (5 symbols, 103 trades each) | 1.82 | 2.00 |
| Entry | next daily open (9:30 ET) | 2nd 60m bar open (10:30 ET) |
| Exit | next open after close > SMA5 | same |
| Dev sample | from 2021 (TradingView); 2005+ in Python | from Jan 2024 only (5,000-bar cap) |

- Costs are identical: same commission and slippage per trade, and essentially the same trade count.
- The only difference is entering one hour later, which slightly improved PF here (it skips opening-auction noise), but the sample is small. NBIS supplies most of the validation profit in both.
- **Recommendation:** keep daily as the main version, because it is testable back to 2005. H1 is a valid execution alternative if you prefer a 10:30 ET entry.

## Portfolio view (2005–2026, 32 symbols, $100k, $10k per position)
| Portfolio | Max positions | CAGR | Max DD | Sharpe | Avg / max positions | Avg / max gross exposure |
|---|---|---|---|---|---|---|
| PKJ-001-G alone | none | 5.5% | 9.6% | 0.84 | 5.0 / 26 | 50% / 260% |
| PKJ-001-G alone | 10 | 4.8% | 8.2% | 0.90 | 4.1 / 15† | 41% / 150% |
| N4 RS alone | none (max 10 by design) | 6.7% | 16.3% | 0.95 | 4.7 / 10 | 47% / 100% |
| **PKJ-001-G + N4** | **10** | **7.9%** | **14.7%** | **1.10** | 7.4 / 14† | 74% / 140% |
| PKJ-001-G + N4 + N6 | 10 | 8.2% | 15.3% | 1.08 | – | – |
| All 4 | none | 11.4% | 25.4% | 0.97 | 24.9 / 57 | 249% / 570% |

† Counts above 10 come from same-day swaps (an exit and a new entry both filled at the open).

- **Correlation of daily P&L:** PKJ-001-G vs N4 0.41, vs N6 0.32, vs N2 0.42. The trend families correlate 0.69–0.75 with each other, so adding more than one trend family adds little.
- **Overlap:** 2035 of 5779 PKJ trades were in a symbol a trend strategy already held. Use one position per symbol in practice.
- **Sectors** (share of position-days): Tech 25%, Comm 14%, Staples 13%, Health 12%, ConsDisc 10%, Industrial 10%, Index 9%, Energy 5%, Financial 3%.
- **Capital:** at 10% per position with no cap, PKJ-001-G alone can need 2.6× capital on busy days (26 signals), so a position cap is required. With max 10 positions, 100% of capital covers it (no margin).

## Recommended paper-trading configuration
- **Strategy:** `PKR_PKJ001_Paper_Daily.pine` on daily Candles, long only.
- **Defaults:** RSI(2) < 15, close > SMA200, exit close > SMA5, max 10 bars, bear filter "SPY SMA50 rising", no stop. 10% of equity per position, at most 10 positions, one position per symbol.
- **Universe:** large-cap stocks and ETFs; skip energy.
- **Optional second sleeve:** `PKR_N4_RS_Rotation_Daily.pine`, small size, after it has been checked in TradingView.

## Honest negatives
- Holdout A is inflated for any long strategy: the 17 symbols are today's winners.
- Holdout B is the fair test, and PKJ-001's edge there is modest (PF 1.12–1.15, exp about +0.1% per trade after costs).
- Worst-trade risk of −25% to −28% from gaps cannot be stopped out. Position size is the only control.
- The bear filters lag fast crashes, and PKJ-001 loses in them (2018 Q4, Feb–Apr 2020, 2022).
- The trend and RS families depend on persistent trends and failed or were weak in the most recent period (Nov 2026 selloff).
- NBIS dominates the seen validation profit.
- No dividend adjustment in Python (TradingView ADJ handles splits; small effect for a 4–5 day hold).

## Files
- **Pine:** phase2/pine/PKR_PKJ001_Paper_Daily.pine, phase2/pine/PKR_N4_RS_Rotation_Daily.pine
- **Scripts:** phase2/p2lib.py, pkj.py, robust.py, stops.py, filters.py, families.py, fam_holdout.py, portfolio.py, portfolio2.py, p32.py, fetch_daily.py
- **Results:** phase2/results/*.csv
- **Journal:** /workspace/pk_strategy_journal/JOURNAL.md (PKJ-001 appendix, PKJ-025 to PKJ-033)

## TradingView confirmation of the phase-2 Pine files (daily Candles; both compiled unmodified; TV_RESULTS.md)
**Paper config `PKR_PKJ001_Paper_Daily.pine` (defaults: SPY SMA50 rising, no stop):**
- Validation (2025-07-01 onward): 115 trades over 6 symbols, pooled PF 3.05, 2.76 excluding NBIS.
  - Per symbol: SPY 2.69 (24), NVDA 4.02 (19), TSLA 2.94 (12), AVGO 1.95 (18), AAPL 2.61 (20), NBIS 3.35 (22).
  - These are identical to the phase-1 C-G TradingView rows.
- Development: SPY 37 trades PF 2.91; NVDA 36 PF 2.01; pooled SPY + NVDA 2.13; AAPL 32 PF 2.17.
- Status: Validated (Python holdouts + TradingView normal candles); recommended paper-trading config; not yet paper traded.
- Holdouts A and B were tested in Python only.

**N4 `PKR_N4_RS_Rotation_Daily.pine` (trades the chart symbol only, validation):**

| Symbol | SPY | NVDA | TSLA | AVGO | AAPL | NBIS |
|---|---|---|---|---|---|---|
| Trades | 0 | 5 | 4 | 3 | 2 | 7 |
| PF | – | 0.10 | 0 | 0.98 | 0.27 | 3.27 |

- Pooled PF 1.58, 0.37 excluding NBIS.
- A single-chart test can't reproduce the 32-symbol portfolio rotation, and the samples are too small to be evidence either way.
- Status: Passed screening (Python); TV single-chart check inconclusive; needs portfolio-level paper test.
