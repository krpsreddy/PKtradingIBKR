package com.tradingbot.scanner.session;

import com.tradingbot.historical.CandleHistoryService;
import com.tradingbot.models.Candle;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads stored bars and asks {@link ScannerProvenance} for session facts.
 * Does not rank, sort, or open a broker connection.
 */
@Service
@RequiredArgsConstructor
public class ScannerSessionFactsLoader {

    private final CandleHistoryService candleHistoryService;

    public ScannerProvenance.Facts assess(String symbol, QuoteObservation quote) {
        List<ScannerBar> bars = new ArrayList<>();
        for (Candle candle : candleHistoryService.loadSessionCandles(symbol)) {
            if (candle.getOpenTime() == null || candle.getHigh() == null
                    || candle.getLow() == null || candle.getClose() == null) {
                continue;
            }
            bars.add(new ScannerBar(
                    candle.getOpenTime(),
                    candle.getHigh().doubleValue(),
                    candle.getLow().doubleValue(),
                    candle.getClose().doubleValue(),
                    candle.getVolume()));
        }
        return ScannerProvenance.assess(bars, quote, ZonedDateTime.now(UsEquityCalendar.ET));
    }
}
