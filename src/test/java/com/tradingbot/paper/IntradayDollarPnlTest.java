package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.models.PaperExecutionRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class IntradayDollarPnlTest {

    @Test
    void computesGrossCostsAndNet() {
        IntradayDollarPnl.Result r = IntradayDollarPnl.compute(new BigDecimal("100"), new BigDecimal("102"), 10,
                0.04, 0.0).orElseThrow();
        assertThat(r.gross()).isEqualByComparingTo("20");
        // (100 + 102) x 10 x 0.04% = 0.808
        assertThat(r.costs()).isEqualByComparingTo("0.808");
        assertThat(r.net()).isEqualByComparingTo("19.192");
    }

    @Test
    void perShareCostIsChargedOnBothSides() {
        IntradayDollarPnl.Result r = IntradayDollarPnl.compute(new BigDecimal("50"), new BigDecimal("49"), 100,
                0.0, 0.005).orElseThrow();
        assertThat(r.gross()).isEqualByComparingTo("-100");
        assertThat(r.costs()).isEqualByComparingTo("1.0");
        assertThat(r.net()).isEqualByComparingTo("-101");
    }

    @Test
    void noDollarsWithoutRealInputs() {
        assertThat(IntradayDollarPnl.compute(null, new BigDecimal("1"), 1, 0.04, 0)).isEmpty();
        assertThat(IntradayDollarPnl.compute(new BigDecimal("1"), null, 1, 0.04, 0)).isEmpty();
        assertThat(IntradayDollarPnl.compute(new BigDecimal("1"), new BigDecimal("2"), 0, 0.04, 0)).isEmpty();
        assertThat(IntradayDollarPnl.compute(new BigDecimal("0"), new BigDecimal("2"), 1, 0.04, 0)).isEmpty();
    }

    @Test
    void applyRecordsExitPriceSourceAndDollars() {
        PaperExecutionRecord rec = PaperExecutionRecord.builder().fillPrice(new BigDecimal("100")).quantity(10).build();
        IntradayDollarPnl.apply(rec, new BigDecimal("102"), IntradayDollarPnl.SOURCE_BROKER_FILL,
                new PaperExecutionProperties.Costs());
        assertThat(rec.getExitPrice()).isEqualByComparingTo("102");
        assertThat(rec.getExitPriceSource()).isEqualTo("BROKER_FILL");
        assertThat(rec.getTransactionCosts()).isEqualByComparingTo("0.808");
        assertThat(rec.getRealizedPnl()).isEqualByComparingTo("19.192");
    }

    @Test
    void applyWithoutFillPriceKeepsExitButNoDollars() {
        PaperExecutionRecord rec = PaperExecutionRecord.builder().quantity(10).build();
        IntradayDollarPnl.apply(rec, new BigDecimal("102"), IntradayDollarPnl.SOURCE_MANUAL,
                new PaperExecutionProperties.Costs());
        assertThat(rec.getExitPrice()).isEqualByComparingTo("102");
        assertThat(rec.getRealizedPnl()).isNull();
        assertThat(rec.getTransactionCosts()).isNull();
    }

    @Test
    void applyWithoutExitPriceChangesNothing() {
        PaperExecutionRecord rec = PaperExecutionRecord.builder().fillPrice(new BigDecimal("100")).quantity(10).build();
        IntradayDollarPnl.apply(rec, null, IntradayDollarPnl.SOURCE_MANUAL, new PaperExecutionProperties.Costs());
        assertThat(rec.getExitPrice()).isNull();
        assertThat(rec.getExitPriceSource()).isNull();
        assertThat(rec.getRealizedPnl()).isNull();
    }
}