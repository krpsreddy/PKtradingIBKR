"""Independent PKJ-025 reference (Pine v5 semantics of PKR_PKJ001_Paper_Daily.pine, SPY SMA50 rising filter).

Generates a small deterministic, hand-made daily fixture (synthetic prices, no market data) and the expected
trade dates. The Java cross-check test (Pkj025ReferenceCrossCheckTest) must reproduce these dates exactly.
Run: python pkj025_reference.py   (writes fixture_*.csv and expected_trades.csv next to this file)
"""
import csv
import datetime as dt
import math
import os
import random

HERE = os.path.dirname(os.path.abspath(__file__))
RSI_LEN, RSI_LVL, TREND, EXIT_LEN, MAX_HOLD = 2, 15.0, 200, 5, 10
BENCH_LEN, BENCH_LB = 50, 10
N = 460


def weekdays(start, n):
    out, d = [], start
    while len(out) < n:
        if d.weekday() < 5:
            out.append(d)
        d += dt.timedelta(days=1)
    return out


def make_series(seed, drift, vol, dips=(), down=None):
    rnd = random.Random(seed)
    closes, opens, p = [], [], 100.0
    for i in range(N):
        r = drift + rnd.gauss(0.0, vol)
        if down and down[0] <= i < down[1]:
            r -= 0.004
        if i in dips:
            r -= 0.035
        o = round(p * (1.0 + rnd.gauss(0.0, 0.003)), 2)
        p = round(p * math.exp(r), 2)
        opens.append(o)
        closes.append(p)
    return opens, closes


def sma(src, length):
    out = [float("nan")] * len(src)
    for i in range(length - 1, len(src)):
        s = 0.0
        for j in range(i - length + 1, i + 1):
            s += src[j]
        out[i] = s / length
    return out


def rsi(src, length):
    n = len(src)
    out = [float("nan")] * n
    if n <= length:
        return out
    alpha = 1.0 / length
    up = down = 0.0
    for i in range(1, length + 1):
        ch = src[i] - src[i - 1]
        up += max(ch, 0.0)
        down += max(-ch, 0.0)
    up = up / length
    down = down / length

    def val(u, d):
        if d == 0.0:
            return 100.0
        if u == 0.0:
            return 0.0
        return 100.0 - 100.0 / (1.0 + u / d)

    out[length] = val(up, down)
    for i in range(length + 1, n):
        ch = src[i] - src[i - 1]
        up = alpha * max(ch, 0.0) + (1.0 - alpha) * up
        down = alpha * max(-ch, 0.0) + (1.0 - alpha) * down
        out[i] = val(up, down)
    return out


def simulate(dates, closes, spy_dates, spy_closes):
    s_tr, s_ex, r2 = sma(closes, TREND), sma(closes, EXIT_LEN), rsi(closes, RSI_LEN)
    b_sma = sma(spy_closes, BENCH_LEN)
    bidx = {d: j for j, d in enumerate(spy_dates)}
    trades = []
    in_pos = pend_in = pend_out = False
    e_sig = e_idx = x_sig = x_reason = None
    for i, d in enumerate(dates):
        if pend_out:
            trades.append((e_sig, dates[e_idx], x_sig, d, x_reason))
            in_pos = pend_out = False
        if pend_in:
            in_pos, pend_in, e_idx = True, False, i
        if in_pos:
            held = i - e_idx + 1
            if i >= EXIT_LEN - 1 and closes[i] > s_ex[i]:
                pend_out, x_sig, x_reason = True, d, "CLOSE_ABOVE_SMA5"
            elif held >= MAX_HOLD:
                pend_out, x_sig, x_reason = True, d, "MAX_HOLD"
        else:
            j = bidx.get(d)
            if j is None or j + 1 < BENCH_LEN + BENCH_LB or i + 1 < TREND:
                continue
            gate = b_sma[j] > b_sma[j - BENCH_LB]
            if gate and closes[i] > s_tr[i] and r2[i] < RSI_LVL:
                pend_in, e_sig = True, d
    if in_pos:
        trades.append((e_sig, dates[e_idx], x_sig if pend_out else None, None, x_reason if pend_out else "OPEN"))
    return trades


def write_bars(name, dates, opens, closes):
    with open(os.path.join(HERE, "fixture_%s.csv" % name), "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["date", "open", "high", "low", "close"])
        for d, o, c in zip(dates, opens, closes):
            w.writerow([d.isoformat(), "%.2f" % o, "%.2f" % max(o, c), "%.2f" % min(o, c), "%.2f" % c])


def main():
    dates = weekdays(dt.date(2025, 1, 2), N)
    so, sc = make_series(7, 0.0005, 0.008, down=(300, 345))
    write_bars("SPY", dates, so, sc)
    syms = {"AAA": (11, 0.0009, 0.014, (230, 231, 262, 290, 291, 330, 371, 372, 410, 440)),
            "BBB": (23, 0.0007, 0.018, (215, 250, 251, 280, 318, 360, 395, 396, 430)),
            "CCC": (37, 0.0011, 0.012, (240, 241, 275, 305, 350, 351, 385, 420, 445))}
    rows = []
    for name, (seed, drift, vol, dips) in syms.items():
        o, c = make_series(seed, drift, vol, dips=set(dips))
        write_bars(name, dates, o, c)
        for t in simulate(dates, c, dates, sc):
            rows.append([name] + [x.isoformat() if isinstance(x, dt.date) else (x or "") for x in t])
    with open(os.path.join(HERE, "expected_trades.csv"), "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["symbol", "entry_signal_date", "entry_date", "exit_signal_date", "exit_date", "exit_reason"])
        w.writerows(rows)
    print("trades:", len(rows), "by symbol:", {s: sum(1 for r in rows if r[0] == s) for s in syms})


if __name__ == "__main__":
    main()