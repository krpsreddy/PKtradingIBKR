package com.tradingbot.quotes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuotePriceSelectionTest {

    @Test
    void liveTickKeepsItsOwnTimestamp() {
        QuotePriceSelection.Selection selected = QuotePriceSelection.select(
                101.25, 1_700_000_000_000L, 90.0, true, 1_700_000_001_000L);

        assertEquals(QuotePriceSelection.IBKR_LAST, selected.priceSource());
        assertEquals(101.25, selected.price());
        assertEquals(1_700_000_000_000L, selected.tickEpochMs());
        assertEquals(false, selected.stale());
    }

    @Test
    void candleCloseIsNotStampedWithTheCurrentClock() {
        long now = 1_700_000_010_000L;
        QuotePriceSelection.Selection selected = QuotePriceSelection.select(
                null, null, 88.5, false, now);

        assertEquals(QuotePriceSelection.CANDLE_CLOSE, selected.priceSource());
        assertEquals(88.5, selected.price());
        assertNull(selected.tickEpochMs());
        assertTrue(selected.stale());
    }

    @Test
    void missingTickAndCandleProducesNoPrice() {
        assertNull(QuotePriceSelection.select(null, null, null, false, 1L));
    }
}
