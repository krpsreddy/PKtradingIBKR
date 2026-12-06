package com.tradingbot.scanner.contract;

import com.tradingbot.scanner.pattern.ContinuationPatternV1;
import com.tradingbot.scanner.pattern.PatternRegistry;
import com.tradingbot.scanner.ranking.DominanceRankingV1;
import com.tradingbot.scanner.ranking.RankingRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScannerExtensionTest {

    @Test
    void newPatternDoesNotChangeTheExistingPattern() {
        PatternRegistry registry = new PatternRegistry();
        String before = registry.get(ContinuationPatternV1.ID).description();
        registry.register(new PatternDefinition() {
            public String id() { return "mean-reversion-test"; }
            public String version() { return "0.0.1"; }
            public String description() { return "Test-only pattern."; }
            public List<String> requiredInputs() { return List.of("scan-price"); }
            public List<String> timeframes() { return List.of("5MIN"); }
            public List<String> applicableRegimes() { return List.of("CHOP"); }
            public String entryConditions() { return "none"; }
            public String invalidationConditions() { return "none"; }
            public String riskRequirements() { return "none"; }
        });
        assertEquals(before, registry.get(ContinuationPatternV1.ID).description());
        assertEquals("Test-only pattern.", registry.get("mean-reversion-test").description());
    }

    @Test
    void anotherRankingCanBeSelectedWithoutChangingDominance() {
        RankingRegistry registry = new RankingRegistry();
        RankingInput input = new RankingInput(40, 5, 20, 25, 2.5);
        int dominance = registry.score(DominanceRankingV1.ID, input).score();
        registry.register(new RankingAlgorithm() {
            public String id() { return "flat-test"; }
            public String version() { return "0.0.1"; }
            public List<String> requiredFeatures() { return List.of(); }
            public String missingDataBehaviour() { return "returns 1"; }
            public RankingResult score(RankingInput ignored) {
                return new RankingResult(id(), version(), 1, "flat");
            }
        });
        assertEquals(1, registry.score("flat-test", input).score());
        assertEquals(dominance, registry.score(DominanceRankingV1.ID, input).score());
        assertEquals(72, dominance);
    }

    @Test
    void dominanceV1KeepsTheExistingWeights() {
        DominanceRankingV1 ranking = new DominanceRankingV1();
        assertEquals(34, ranking.score(new RankingInput(30, -4, 10, 13, null)).score());
        RankingResult zero = ranking.score(new RankingInput(30, 0, 10, 13, 0.0));
        RankingResult missing = ranking.score(new RankingInput(30, 0, 10, 13, null));
        assertEquals(missing.score(), zero.score());
        assertTrue(missing.explanation().contains("rvol=unavailable"));
        assertTrue(zero.explanation().contains("rvol=0.0"));
        assertEquals(72, ranking.score(new RankingInput(40, 5, 20, 25, 2.5)).score());
    }

    @Test
    void missingFeatureIsNotStoredAsZero() {
        FeatureValue missing = FeatureValue.unavailable(
                ScannerVersions.RVOL_FEATURE, ScannerVersions.RVOL_FEATURE_VERSION,
                "ratio", "5MIN", FeatureAvailability.INSUFFICIENT, "same-time");
        FeatureValue zero = FeatureValue.measured(
                ScannerVersions.RVOL_FEATURE, ScannerVersions.RVOL_FEATURE_VERSION,
                "ratio", "5MIN", 0.0, "2026-12-04T15:10:00-05:00", "same-time");
        assertNull(missing.value());
        assertEquals(FeatureAvailability.INSUFFICIENT, missing.availability());
        assertFalse(missing.measuredZero());
        assertTrue(zero.measuredZero());
        assertEquals(0.0, zero.value());
    }
}
