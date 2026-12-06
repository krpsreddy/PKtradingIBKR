package com.tradingbot.intelligence.snapshot.dto;

import java.util.List;

/** Phase 164 — precomputed intelligence snapshot DTOs. */
public final class IntelligenceSnapshotDtos {

    private IntelligenceSnapshotDtos() {}

    public record IdealEntryZoneDto(double low, double high, String label) {}

    public record IntelligenceBarSnapshotDto(
            String symbol,
            String sessionDate,
            int barIndex,
            long timestamp,
            String regime,
            String classification,
            String triggerType,
            String traderAction,
            int continuationIntegrity,
            int expansionProbability,
            int exhaustionProbability,
            IdealEntryZoneDto entryZone,
            String chartZone,
            String markerText,
            String markerColor,
            String markerShape,
            String markerPosition,
            boolean addOpportunity,
            String triggerReason,
            String whyValid
    ) {}

    public record ReplayMarkerDto(
            long timestamp,
            String markerText,
            String markerColor,
            String shape,
            String position
    ) {}

    public record TimelineEventDto(
            long timestamp,
            String timeLabel,
            String eventType,
            String label,
            String detail,
            int triggerScore
    ) {}

    public record ExecutionCardDto(
            String symbol,
            String action,
            String entryType,
            String continuationIntegrity,
            String rvolLabel,
            String shallowPbQuality,
            String vwapPersistenceLabel,
            int expansionProbability,
            IdealEntryZoneDto idealEntryZone,
            String continuationRisk,
            String triggerReason,
            String windowLabel
    ) {}

    public record LiveRegimeSnapshotDto(
            boolean advisoryOnly,
            int lookbackDays,
            long generatedAt,
            int analyticsVersion,
            int sampleCount,
            List<ActiveRegimeRowDto> activeContinuationRegimes,
            List<ParticipationOpportunityDto> participationOpportunities,
            List<String> summaryInsights
    ) {}

    public record ActiveRegimeRowDto(
            String symbol,
            String regimeType,
            String classification,
            int expansionProbability,
            int continuationPersistenceScore,
            Integer sessionTimeMinutes
    ) {}

    public record ParticipationOpportunityDto(
            String symbol,
            String classification,
            int expansionProbability,
            int shallowPullbackQuality,
            String windowLabel,
            String advisoryNote
    ) {}

    public record ExecutionCardsSnapshotDto(
            boolean advisoryOnly,
            long generatedAt,
            int analyticsVersion,
            String symbol,
            List<ExecutionCardDto> cards,
            List<String> summaryInsights
    ) {}

    public record ReplayTriggerSnapshotDto(
            boolean advisoryOnly,
            long generatedAt,
            int analyticsVersion,
            String symbol,
            String sessionDate,
            List<IntelligenceBarSnapshotDto> triggers,
            List<ReplayMarkerDto> replayMarkers,
            List<TimelineEventDto> timelineEvents,
            List<String> summaryInsights
    ) {}

    public record ReplayTimelineSnapshotDto(
            boolean advisoryOnly,
            long generatedAt,
            int analyticsVersion,
            String symbol,
            String sessionDate,
            List<IntelligenceBarSnapshotDto> bars,
            List<ReplayMarkerDto> replayMarkers,
            List<TimelineEventDto> timelineEvents,
            VisualizationPayloadDto visualizationPayload
    ) {}

    public record VisualizationPayloadDto(
            int triggerCount,
            int addOpportunityCount,
            int exhaustionCount,
            String dominantRegime
    ) {}

    /** Phase 165 — autonomous regime scanner batch snapshot. */
    public record ScannerOpportunityDto(
            String symbol,
            String opportunityType,
            String action,
            String tone,
            String badge,
            int convictionScore,
            int expansionProbability,
            int continuationPersistence,
            int triggerIntegrity,
            int institutionalPressure,
            int exhaustionProbability,
            int executionQuality,
            String entryZoneLabel,
            String riskLabel,
            List<String> whyNow,
            String windowLabel,
            String rvolLabel,
            int bearishBias,
            String bearishLifecycle,
            String suppressionLevel,
            String deteriorationLevel,
            boolean putAssistActive,
            String operationalChip,
            /** Bar open of the price, America/New_York, ISO-8601 with offset. Null when no price is available. */
            String priceAsOf,
            /** LIVE_TICK, LAST_COMPLETED_BAR, or NONE. Not the official session close. */
            String priceSource,
            /** Symbol last price when the signal context has one. Never parsed from a label. */
            Double evaluationPrice,
            /** Numeric RVOL from the signal context. Never parsed from rvolLabel. */
            Double rvol,
            /**
             * Provenance of {@code rvol}. Ranking values keep their own status, such as OK.
             * A display label is never turned into a status.
             */
            String rvolStatus,
            /**
             * Execution freshness from {@code PriceFreshness}. Same value as {@code executionFreshness}.
             * This is not the session display classification.
             */
            String dataFreshness,
            String rankingAlgorithmId,
            String contractVersion,
            /** LIVE, DELAYED, or MISSING. Never inferred from candle age. */
            String quoteFreshness,
            /** Session VWAP. Null when {@code vwapStatus} is not AVAILABLE. */
            Double vwap,
            String vwapStatus,
            String vwapReason,
            /** True when the NYSE regular session is closed. Null before session facts are attached. */
            Boolean marketClosed,
            /**
             * Session display freshness: CURRENT, LAST_SESSION_CLOSE, DELAYED, STALE, or MISSING.
             * LAST_SESSION_CLOSE does not make the row executable.
             */
            String displayFreshness,
            /** Same clock check the execution gate reads. STALE and DELAYED stay ineligible. */
            String executionFreshness
    ) {
        public ScannerOpportunityDto(
                String symbol,
                String opportunityType,
                String action,
                String tone,
                String badge,
                int convictionScore,
                int expansionProbability,
                int continuationPersistence,
                int triggerIntegrity,
                int institutionalPressure,
                int exhaustionProbability,
                int executionQuality,
                String entryZoneLabel,
                String riskLabel,
                List<String> whyNow,
                String windowLabel,
                String rvolLabel,
                int bearishBias,
                String bearishLifecycle,
                String suppressionLevel,
                String deteriorationLevel,
                boolean putAssistActive,
                String operationalChip,
                String priceAsOf,
                String priceSource
        ) {
            this(symbol, opportunityType, action, tone, badge, convictionScore,
                    expansionProbability, continuationPersistence, triggerIntegrity,
                    institutionalPressure, exhaustionProbability, executionQuality,
                    entryZoneLabel, riskLabel, whyNow, windowLabel, rvolLabel,
                    bearishBias, bearishLifecycle, suppressionLevel, deteriorationLevel,
                    putAssistActive, operationalChip, priceAsOf, priceSource,
                    null, null, null, null, null, null,
                    null, null, null, null, null,
                    null, null);
        }

        public ScannerOpportunityDto withPriceProvenance(String priceAsOf, String priceSource) {
            return new ScannerOpportunityDto(
                    symbol, opportunityType, action, tone, badge, convictionScore,
                    expansionProbability, continuationPersistence, triggerIntegrity,
                    institutionalPressure, exhaustionProbability, executionQuality,
                    entryZoneLabel, riskLabel, whyNow, windowLabel, rvolLabel,
                    bearishBias, bearishLifecycle, suppressionLevel, deteriorationLevel,
                    putAssistActive, operationalChip, priceAsOf, priceSource,
                    evaluationPrice, rvol, rvolStatus, dataFreshness, rankingAlgorithmId, contractVersion,
                    quoteFreshness, vwap, vwapStatus, vwapReason, marketClosed,
                    displayFreshness, executionFreshness);
        }

        public ScannerOpportunityDto withMeasured(Double evaluationPrice, Double rvol) {
            return new ScannerOpportunityDto(
                    symbol, opportunityType, action, tone, badge, convictionScore,
                    expansionProbability, continuationPersistence, triggerIntegrity,
                    institutionalPressure, exhaustionProbability, executionQuality,
                    entryZoneLabel, riskLabel, whyNow, windowLabel, rvolLabel,
                    bearishBias, bearishLifecycle, suppressionLevel, deteriorationLevel,
                    putAssistActive, operationalChip, priceAsOf, priceSource,
                    evaluationPrice, rvol, null, null, null, null,
                    quoteFreshness, vwap, vwapStatus, vwapReason, marketClosed,
                    displayFreshness, executionFreshness);
        }

        /**
         * Attaches session facts without changing conviction or an existing numeric RVOL.
         * {@code rankingRvolStatus} is the ranking engine status. It is never inferred from
         * {@code rvolLabel}. When that status is present, the session calculator does not
         * replace the number or the status. {@code executionFreshness} is the gate input.
         */
        public ScannerOpportunityDto withSessionFacts(
                com.tradingbot.scanner.session.ScannerProvenance.Facts facts,
                boolean replacePrice,
                String rankingRvolStatus,
                String executionFreshness
        ) {
            boolean keepPrice = !replacePrice
                    && priceSource != null
                    && !"NONE".equals(priceSource);
            boolean keepRankingRvol = rvol != null || rankingRvolStatus != null;
            String nextStatus = keepRankingRvol
                    ? (rankingRvolStatus != null ? rankingRvolStatus : rvolStatus)
                    : facts.rvolStatus();
            Double nextRvol = rvol != null || rankingRvolStatus != null ? rvol : facts.rvol();
            return new ScannerOpportunityDto(
                    symbol, opportunityType, action, tone, badge, convictionScore,
                    expansionProbability, continuationPersistence, triggerIntegrity,
                    institutionalPressure, exhaustionProbability, executionQuality,
                    entryZoneLabel, riskLabel, whyNow, windowLabel, rvolLabel,
                    bearishBias, bearishLifecycle, suppressionLevel, deteriorationLevel,
                    putAssistActive, operationalChip,
                    keepPrice ? priceAsOf : facts.priceAsOf(),
                    keepPrice ? priceSource : facts.priceSource(),
                    keepPrice && evaluationPrice != null ? evaluationPrice : facts.evaluationPrice(),
                    nextRvol,
                    nextStatus,
                    executionFreshness,
                    rankingAlgorithmId, contractVersion,
                    facts.quoteFreshness(), facts.vwap(), facts.vwapStatus(), facts.vwapReason(),
                    facts.marketClosed(),
                    facts.dataFreshness(),
                    executionFreshness);
        }

        public static ScannerOpportunityDto base(
                String symbol,
                String opportunityType,
                String action,
                String tone,
                String badge,
                int convictionScore,
                int expansionProbability,
                int continuationPersistence,
                int triggerIntegrity,
                int institutionalPressure,
                int exhaustionProbability,
                int executionQuality,
                String entryZoneLabel,
                String riskLabel,
                List<String> whyNow,
                String windowLabel,
                String rvolLabel
        ) {
            return new ScannerOpportunityDto(
                    symbol, opportunityType, action, tone, badge, convictionScore,
                    expansionProbability, continuationPersistence, triggerIntegrity,
                    institutionalPressure, exhaustionProbability, executionQuality,
                    entryZoneLabel, riskLabel, whyNow, windowLabel, rvolLabel,
                    0, null, "NONE", "HEALTHY", false, null, null, "NONE");
        }
    }

    public record ScannerSnapshotDto(
            boolean advisoryOnly,
            long generatedAt,
            List<String> symbols,
            List<ScannerOpportunityDto> opportunities,
            List<String> summaryInsights,
            String snapshotSchema
    ) {
        public static final String LEGACY_SCHEMA = "scanner-opportunity-legacy";

        public ScannerSnapshotDto(
                boolean advisoryOnly,
                long generatedAt,
                List<String> symbols,
                List<ScannerOpportunityDto> opportunities,
                List<String> summaryInsights
        ) {
            this(advisoryOnly, generatedAt, symbols, opportunities, summaryInsights, LEGACY_SCHEMA);
        }
    }
}
