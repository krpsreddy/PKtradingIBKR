# PKJ-025 explicit universe proposal (GB-60) — investigation only

Nothing was hydrated or configured. Public yfinance daily data (split-adjusted, not dividend-adjusted), 2005-01..2026-12.
Same rules as the Java sim after the GB-60 fixes: entry close>SMA200 & RSI(2)<15 & SPY SMA50 > SMA50 10 sessions earlier,
exit close>SMA5 or 10 bars, next-open fills, 0.04% commission + $0.02/share slippage per side, 10% of equity per position
(entry-time equity), max 10 positions, one per symbol, candidates ranked by lowest RSI. Test window 2007-01-03..2026-12-04.
Script: /workspace/gb60/universe.py (box), data uni_ohlc.csv (public).

## Candidate universes (all rule-based; none chosen by backtest)
- **U0** current 41 DB-active symbols (what the sim trades today, by accident of hydration).
- **U1** S&P 100 current members ex-energy (XOM, CVX, COP removed; BK had no yfinance data) — 98 names.
- **U2** U1 sector-capped: max 6 names per GICS sector, ranked by median dollar volume 2010-2014 — 48 names.
- **U3** index + sector ETFs ex-XLE: SPY, QQQ, IWM, DIA, XLK, XLF, XLV, XLY, XLP, XLI, XLB, XLU, XLRE, XLC — 14 names.
- **U4** U1 + U3.

| Universe | Names | With data by 2010 | Median $vol 2025-26 (min name) | Median first date |
|---|---|---|---|---|
| U0 current 41 (DB-active) | 41 | 19 | $1,451M (min CAR $87M) | 2012-06-29 |
| U1 S&P100 ex-energy | 98 | 89 | $1,008M (min SPG $265M) | 2005-01-03 |
| U2 S&P100 ex-energy, sector-capped 6 | 48 | 46 | $1,178M (min SPG $265M) | 2005-01-03 |
| U3 index+sector ETFs ex-XLE | 14 | 12 | $1,525M (min XLRE $255M) | 2005-01-03 |
| U4 U1 + U3 | 112 | 101 | $1,042M (min XLRE $255M) | 2005-01-03 |

| Universe | Trades | PF | Win% | Exp $ | Total ret % | CAGR % | Max DD % | Avg hold bars | Skipped (cap) |
|---|---|---|---|---|---|---|---|---|---|
| U0 current 41 (DB-active) | 3616 | 1.22 | 62.0 | 36.4 | 131.6 | 4.31 | 36.4 | 3.8 | 1684 |
| U1 S&P100 ex-energy | 6263 | 1.13 | 61.9 | 15.6 | 97.6 | 3.48 | 17.7 | 3.9 | 19478 |
| U2 S&P100 ex-energy, sector-capped 6 | 5136 | 1.11 | 61.7 | 11.8 | 60.5 | 2.41 | 20.4 | 3.9 | 5150 |
| U3 index+sector ETFs ex-XLE | 2414 | 1.35 | 64.4 | 21.4 | 51.6 | 2.11 | 12.5 | 3.6 | 158 |
| U4 U1 + U3 | 6318 | 1.12 | 62.0 | 13.8 | 87.3 | 3.2 | 20.3 | 3.9 | 24565 |

Regime PF (trades) by signal-day regime:
| Universe | SPY>SMA200 | SPY<SMA200 | VIX<20 | VIX 20-30 | VIX>30 |
|---|---|---|---|---|---|
| U0 current 41 (DB-active) | 1.25 (3422) | 0.73 (194) | 1.13 (2704) | 1.58 (783) | 1.64 (129) |
| U1 S&P100 ex-energy | 1.13 (5871) | 1.19 (392) | 1.02 (4956) | 1.61 (1152) | 1.64 (155) |
| U2 S&P100 ex-energy, sector-capped 6 | 1.09 (4833) | 1.41 (303) | 0.98 (4023) | 1.64 (988) | 1.75 (125) |
| U3 index+sector ETFs ex-XLE | 1.32 (2341) | 2.58 (73) | 1.04 (1784) | 2.63 (556) | 2.42 (74) |
| U4 U1 + U3 | 1.12 (5922) | 1.16 (396) | 1.03 (5007) | 1.53 (1155) | 1.62 (156) |

PF by year (trades):
| Universe | 2007 | 2008 | 2009 | 2010 | 2011 | 2012 | 2013 | 2014 | 2015 | 2016 | 2017 | 2018 | 2019 | 2020 | 2021 | 2022 | 2023 | 2024 | 2025 | 2026 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| U0 current 41 (DB-active) | 0.71 (139) | 1.2 (20) | 0.88 (165) | 0.85 (135) | 0.58 (152) | 0.54 (123) | 1.21 (233) | 0.72 (249) | 0.86 (147) | 0.96 (147) | 1.63 (239) | 0.57 (117) | 0.91 (177) | 2.27 (198) | 1.38 (280) | 0.29 (63) | 1.29 (230) | 2.42 (326) | 1.26 (255) | 1.29 (221) |
| U1 S&P100 ex-energy | 0.69 (268) | 1.16 (81) | 1.09 (274) | 1.21 (309) | 1.04 (263) | 0.71 (291) | 1.47 (422) | 1.03 (406) | 0.82 (242) | 1.14 (296) | 1.72 (475) | 0.74 (250) | 1.1 (348) | 1.54 (304) | 1.54 (424) | 0.63 (135) | 0.98 (329) | 1.42 (481) | 1.14 (335) | 1.05 (330) |
| U2 S&P100 ex-energy, sector-capped 6 | 0.79 (228) | 1.11 (55) | 1.3 (223) | 1.04 (256) | 1.37 (217) | 0.83 (250) | 1.8 (353) | 1.03 (339) | 1.04 (201) | 1.21 (239) | 1.39 (382) | 0.54 (192) | 1.06 (288) | 1.26 (243) | 1.28 (376) | 0.44 (96) | 1.05 (263) | 1.31 (389) | 1.56 (281) | 0.9 (265) |
| U3 index+sector ETFs ex-XLE | 0.49 (107) | None (7) | 2.9 (100) | 1.58 (101) | 1.55 (95) | 0.58 (106) | 1.67 (156) | 1.79 (170) | 1.67 (118) | 1.3 (94) | 2.03 (169) | 0.32 (93) | 1.53 (142) | 1.88 (115) | 1.87 (194) | 0.5 (35) | 1.18 (120) | 1.48 (209) | 2.94 (134) | 1.25 (149) |
| U4 U1 + U3 | 0.68 (270) | 1.17 (84) | 1.09 (276) | 1.21 (311) | 1.05 (264) | 0.77 (292) | 1.41 (418) | 1.03 (406) | 0.79 (243) | 1.08 (296) | 1.67 (474) | 0.73 (254) | 1.1 (361) | 1.42 (305) | 1.46 (430) | 0.56 (136) | 0.92 (331) | 1.44 (482) | 1.37 (340) | 1.08 (345) |

Sub-periods (separate runs, fresh $100k):
| Universe | 2007-2014 PF/CAGR/DD | 2015-2021 PF/CAGR/DD | 2022-2026 PF/CAGR/DD |
|---|---|---|---|
| U0 current 41 (DB-active) | 0.81 / -4.18% / 30.9% (n=1207) | 1.29 / 5.82% / 16.5% (n=1312) | 1.39 / 17.88% / 21.1% (n=1095) |
| U1 S&P100 ex-energy | 1.06 / 1.24% / 13.8% (n=2304) | 1.26 / 6.47% / 15.2% (n=2347) | 1.07 / 2.42% / 19.2% (n=1605) |
| U2 S&P100 ex-energy, sector-capped 6 | 1.15 / 2.63% / 10.6% (n=1916) | 1.11 / 2.5% / 20.3% (n=1925) | 1.07 / 1.82% / 13.4% (n=1292) |
| U3 index+sector ETFs ex-XLE | 1.31 / 1.61% / 7.5% (n=842) | 1.36 / 2.33% / 12.5% (n=925) | 1.41 / 2.78% / 4.8% (n=647) |
| U4 U1 + U3 | 1.06 / 1.22% / 13.7% (n=2311) | 1.21 / 5.29% / 16.0% (n=2371) | 1.1 / 3.07% / 21.1% (n=1629) |

Daily-return correlation between universes:
- U0  vs U1 : 0.65
- U0  vs U2 : 0.58
- U0  vs U3 : 0.59
- U0  vs U4 : 0.65
- U1  vs U2 : 0.85
- U1  vs U3 : 0.67
- U1  vs U4 : 0.99
- U2  vs U3 : 0.74
- U2  vs U4 : 0.85
- U3  vs U4 : 0.67


## Reading the results
- **U0 (current 41)** has the highest return (CAGR 4.3%) but the worst drawdown (36.4%), and it lost money in 2007-2014 (PF 0.81). It is chosen with hindsight: names that are liquid and popular in 2025-26, half of them listed after 2012 (CRWV, NBIS, IREN, APLD, HOOD, RKLB…). It has the strongest survivorship and selection bias and suits RSI-2 dips poorly: many high-volatility momentum names, where the reconciliation showed most of the losses (INTC, APLD, IREN, RKLB, SMCI). **Not recommended.**
- **U1/U2/U4 (S&P 100 stocks)** have liquid, long histories (89 of 98 names have data by 2010), PF 1.11-1.13, CAGR 2.4-3.5%, DD 18-20%. The 10-slot cap is binding: about 19,500 setups were skipped in U1, so results depend on the RSI ranking. Profit comes from VIX 20-30+ regimes; PF is about 1.0 when VIX < 20. U4 is almost the same as U1 (correlation 0.99), because adding the ETFs changes little.
- **U3 (index + sector ETFs)** has the highest PF (1.35) and lowest drawdown (12.5%), and is the most stable across sub-periods (1.31 / 1.36 / 1.41). Its PF is ≥ 2.4 in high-VIX and SPY-below-200 regimes, and it has the least survivorship bias (sector SPDRs exist across the whole window; XLRE from 2015 and XLC from 2018 enter when listed). Weakness: few names, so capital is often idle and CAGR is only 2.1%. Fewer trades (2,414 over 20 years).
- All five lose in 2007, 2018 and 2022 (fast selloffs where the SMA50 filter was still on). No universe turns PKJ-025 into a high-return system at 10% sizing; the choice is about quality and robustness.

## Liquidity, coverage and corporate-action quality
- All five universes have 2025-26 median dollar volume above $1B/day; the thinnest names are CAR ($87M, U0), SPG ($265M) and XLRE ($255M). All are liquid enough for 10%-of-$100k orders.
- Corporate actions: ETFs have no splits in the window, so they carry the lowest data risk for the DB. The S&P 100 has several splits per year, and the DB just showed 3 unadjusted splits (CRWD, KLAC, MNST), so stock universes need the split scan run after every hydration.
- DB coverage today: of U3, only SPY and QQQ have current candles (IWM stops 2026-05-29). DIA and the 10 sector SPDRs are not in `daily_candle`, so 12 symbols would need hydration after approval. Of U1, 37 of 98 names are in the DB and only 16 have current candles (the rest stop 2026-05-29).

## Survivorship and other limits
- U1/U2 use **today's** S&P 100 members, so delisted or removed names (e.g. 2008 financials) are missing, which flatters 2007-2014. U0 is worse (hindsight popularity). U3 is nearly survivorship-free.
- yfinance data is not dividend-adjusted (same as a broker feed), and the VIX/SPY regimes are tagged on the signal day.
- No parameter or universe tuning was done on these results; nearby universes (U2 vs U1, U4 vs U1) behave alike, which is a good sign of no cherry-picking but also shows the stock edge is thin.

## Recommendation
**Validate U3 (index + sector ETFs ex-XLE, 14 symbols) independently first.** It has the best PF, the lowest drawdown and the most stable sub-periods, the least survivorship bias, no split risk, and it matches the classic RSI-2 evidence base (index ETFs). Its low capital use is a known cost; changing allocation is a rule change and out of scope.
- Secondary candidate if PK wants more trades and stock exposure: **U2 (S&P 100 ex-energy, sector-capped 6, 48 names)**. It has a lower PF (1.11) but the best 2007-2014 behaviour of the stock sets and a sector cap that limits tech concentration.
- Suggested independent validation: walk-forward by year on U3 (PF, DD and VIX buckets), TradingView spot checks on 3-4 ETFs, then a paper run. Hydrate only the selected 12 ETFs after PK approves, then set `strategy.pkj025.universe` explicitly.
