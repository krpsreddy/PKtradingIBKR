package com.tradingbot.intelligence.dto;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class MarketRegimeDto {
    /** Regime label used when a required benchmark (SPY or QQQ) is missing or stale. */
    public static final String MARKET_DATA_UNAVAILABLE = "MARKET_DATA_UNAVAILABLE";
    public static final String DATA_OK = "OK";

    String regime;
    String spyTrend;
    String qqqTrend;
    boolean riskOn;
    boolean choppy;
    String summary;
    /** OK or MARKET_DATA_UNAVAILABLE. */
    @Builder.Default
    String dataStatus = DATA_OK;
    /** One entry per missing/stale benchmark, e.g. "QQQ: no 5-min bars". Empty when OK. */
    @Builder.Default
    List<String> unavailableBenchmarks = List.of();
    /**
     * Trading date shared by SPY and QQQ when both benchmarks are used together.
     * Null when data is unavailable or the two sessions are not the same date.
     */
    LocalDate sessionDate;
    /**
     * COMPLETE or PARTIAL for a closed session that was actually used.
     * COMPLETE does not mean every expected candle exists: the tail inside the 15-minute window is listed in
     * {@link #missingSlots}. Null during an in-progress session (never COMPLETE while the session is open)
     * and when data is unavailable. INCOMPLETE is not stored here: that case is {@link #MARKET_DATA_UNAVAILABLE}.
     */
    String sessionStatus;
    /**
     * Missing 5-minute slot opens for a usable closed session, prefixed with the benchmark
     * ("SPY 15:55"). Includes interior holes and the final intervals inside the 15-minute window.
     * A COMPLETE status with a non-empty list means the close threshold was met and the tail is short.
     * Empty when none or when in progress.
     */
    @Builder.Default
    List<String> missingSlots = List.of();
    /**
     * True only when both benchmarks include the official closing bar (15:55 ET, or 12:55 on a 13:00 close).
     * False when that bar is in {@link #missingSlots}, when the session is still open, and when data is unavailable.
     * A COMPLETE status does not make this true. Do not use the last present bar as this close.
     */
    @Builder.Default
    boolean officialCloseAvailable = false;

    public boolean isMarketDataAvailable() {
        return DATA_OK.equals(dataStatus);
    }
}
