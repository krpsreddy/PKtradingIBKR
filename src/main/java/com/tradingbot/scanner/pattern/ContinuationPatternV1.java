package com.tradingbot.scanner.pattern;

import com.tradingbot.scanner.contract.PatternDefinition;
import com.tradingbot.scanner.contract.ScannerVersions;

import java.util.List;

/** Describes the continuation family already scored by the intelligence engine. Detection is unchanged. */
public final class ContinuationPatternV1 implements PatternDefinition {

    public static final String ID = "continuation-v1";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String version() {
        return "1.0.0";
    }

    @Override
    public String description() {
        return "Momentum continuation from persistence, expansion, and same-time RVOL.";
    }

    @Override
    public List<String> requiredInputs() {
        return List.of(ScannerVersions.PRICE_FEATURE, ScannerVersions.RVOL_FEATURE, "vwap-distance", "trend");
    }

    @Override
    public List<String> timeframes() {
        return List.of("5MIN");
    }

    @Override
    public List<String> applicableRegimes() {
        return List.of("TREND_UP", "TREND_DOWN", "CHOP");
    }

    @Override
    public String entryConditions() {
        return "Existing continuation trigger in IntelligenceScoringEngine. Thresholds are unchanged.";
    }

    @Override
    public String invalidationConditions() {
        return "Exhaustion and chop gates already in IntelligenceScoringEngine.";
    }

    @Override
    public String riskRequirements() {
        return "Existing risk labels. This descriptor does not add a gate.";
    }
}
