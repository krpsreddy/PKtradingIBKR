package com.tradingbot.scanner.session;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Session VWAP from regular-hours bars of one session. Typical price is (H+L+C)/3. */
public final class SessionVwapCalculator {

    public static final String AVAILABLE = "AVAILABLE";
    public static final String VWAP_UNAVAILABLE = "VWAP_UNAVAILABLE";

    private SessionVwapCalculator() {
    }

    public static VwapResult calculate(List<ScannerBar> bars, LocalDate session) {
        if (session == null || bars == null || bars.isEmpty()) {
            return new VwapResult(null, VWAP_UNAVAILABLE, "NO_BARS");
        }
        double pv = 0;
        double volume = 0;
        boolean sawBar = false;
        boolean sawNullVolume = false;
        for (ScannerBar bar : bars) {
            if (bar.openTime() == null) {
                continue;
            }
            LocalDateTime open = bar.openTime();
            if (!open.toLocalDate().equals(session) || !UsEquityCalendar.isRegularHoursBar(session, open.toLocalTime())) {
                continue;
            }
            sawBar = true;
            if (bar.volume() == null) {
                sawNullVolume = true;
                continue;
            }
            if (bar.volume() <= 0) {
                continue;
            }
            double typical = (bar.high() + bar.low() + bar.close()) / 3.0;
            pv += typical * bar.volume();
            volume += bar.volume();
        }
        if (!sawBar) {
            return new VwapResult(null, VWAP_UNAVAILABLE, "NO_SESSION_BARS");
        }
        if (volume <= 0) {
            return new VwapResult(null, VWAP_UNAVAILABLE, sawNullVolume ? "VOLUME_MISSING" : "NO_VOLUME");
        }
        return new VwapResult(pv / volume, AVAILABLE, null);
    }

    public record VwapResult(Double vwap, String status, String reason) {
    }
}
