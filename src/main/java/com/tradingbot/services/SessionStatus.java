package com.tradingbot.services;

/**
 * Completeness of a session that has already closed. An in-progress session is never one of these.
 * The threshold is {@link BenchmarkFreshness#MAX_CLOSE_GAP} (15 minutes, strict greater-than).
 */
public enum SessionStatus {
    /**
     * The last regular-hours bar ends within 15 minutes of the official close, and no 5-minute slot
     * strictly before that last bar is missing. This does <b>not</b> mean every expected candle exists.
     * Bars after the last present bar, still inside the 15-minute window (a missing 15:55 bar, or a
     * last open at 15:40 on a 16:00 day), are listed as missing final intervals. Early close uses 13:00 ET.
     */
    COMPLETE,
    /**
     * The session reaches within 15 minutes of the close, but one or more interior 5-minute slots
     * (strictly before the last bar) are missing. The session stays usable. Interior gaps do not
     * make the session {@link #INCOMPLETE}.
     */
    PARTIAL,
    /**
     * The last bar ends more than 15 minutes before the official close (truncated session).
     * Must not be reported as {@link #COMPLETE}.
     */
    INCOMPLETE
}
