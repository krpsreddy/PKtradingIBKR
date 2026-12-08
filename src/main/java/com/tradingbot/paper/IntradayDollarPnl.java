package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.models.PaperExecutionRecord;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Realized dollar P&L for intraday paper records (long only, as placed by the intraday engine).
 * Dollars are computed only from a recorded fill price, a recorded exit price and the record quantity;
 * nothing is estimated or derived from R.
 */
public final class IntradayDollarPnl {

    public static final String SOURCE_BROKER_FILL = "BROKER_FILL";
    public static final String SOURCE_LAST_PRICE = "LAST_PRICE";
    public static final String SOURCE_MANUAL = "MANUAL";

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private IntradayDollarPnl() {
    }

    public record Result(BigDecimal gross, BigDecimal costs, BigDecimal net) {
    }

    public static Optional<Result> compute(BigDecimal fillPrice, BigDecimal exitPrice, int quantity,
                                           double commissionPct, double perShare) {
        if (fillPrice == null || exitPrice == null || quantity <= 0
                || fillPrice.signum() <= 0 || exitPrice.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal qty = BigDecimal.valueOf(quantity);
        BigDecimal gross = exitPrice.subtract(fillPrice).multiply(qty).setScale(6, RoundingMode.HALF_UP);
        BigDecimal notional = fillPrice.add(exitPrice).multiply(qty);
        BigDecimal costs = notional.multiply(BigDecimal.valueOf(Math.max(0, commissionPct)))
                .divide(HUNDRED, 6, RoundingMode.HALF_UP)
                .add(BigDecimal.valueOf(Math.max(0, perShare)).multiply(qty).multiply(TWO))
                .setScale(6, RoundingMode.HALF_UP);
        return Optional.of(new Result(gross, costs, gross.subtract(costs)));
    }

    /** Records the exit price, its source and (when computable) costs and net realized dollars. */
    public static void apply(PaperExecutionRecord record, BigDecimal exitPrice, String source,
                             PaperExecutionProperties.Costs costs) {
        if (exitPrice == null || exitPrice.signum() <= 0) {
            return;
        }
        record.setExitPrice(exitPrice);
        record.setExitPriceSource(source);
        double pct = costs == null ? 0 : costs.getCommissionPct();
        double perShare = costs == null ? 0 : costs.getPerShare();
        compute(record.getFillPrice(), exitPrice, record.getQuantity(), pct, perShare).ifPresent(r -> {
            record.setTransactionCosts(r.costs());
            record.setRealizedPnl(r.net());
        });
    }
}