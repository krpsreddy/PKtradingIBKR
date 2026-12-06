package com.tradingbot.scanner.session;

import java.time.LocalDateTime;

/** One intraday bar. {@code openTime} is an America/New_York wall-clock time. Volume null is not zero. */
public record ScannerBar(
        LocalDateTime openTime,
        double high,
        double low,
        double close,
        Long volume
) {
}
