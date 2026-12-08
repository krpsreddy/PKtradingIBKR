package com.tradingbot.strategy;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers the existing intraday signal engine in the selector. It only describes the engine; the engine
 * itself (signal evaluators, live-trader ranking, auto-paper hook, paper_execution_records) is unchanged.
 * The only coupling is that the auto-paper hook opens new entries only while this strategy is active.
 */
@Component
public class IntradaySignalEngineStrategy implements TradingStrategy {

    @Override
    public StrategyDescriptor descriptor() {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("signals", "MOM_BUY, PULL_BUY, CONT_BUY, OPEN_MOM_BUY");
        config.put("bars", "5m live candles");
        config.put("positions", "paper_execution_records");
        return new StrategyDescriptor(
                StrategyIds.INTRADAY,
                "Intraday signal engine",
                "INTRADAY",
                "5m",
                "Existing live-trader auto-paper hook during the regular session",
                "The existing intraday scanner, ranking and execution pipeline.",
                "paper_execution_records",
                config,
                List.of("Existing behaviour is unchanged while this strategy is active."));
    }
}