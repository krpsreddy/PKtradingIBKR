package com.tradingbot.quotes;

public final class LiveQuoteDtos {

    private LiveQuoteDtos() {}

    public record QuoteDto(
            double price,
            Double change,
            Double changePercent,
            Long volume,
            long timestamp,
            boolean stale,
            /** IBKR_LAST or CANDLE_CLOSE. A candle close is not a live IBKR mark. */
            String priceSource,
            boolean ibkrConnected
    ) {}
}
