package com.tradingbot.swing.validation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SwingValidationAggregationService {

    private final SwingPredictionRegistryRepository repository;

    public SwingValidationDtos.SwingValidationSummaryDto summary(int lookbackDays) {
        Instant since = Instant.now().minus(lookbackDays, ChronoUnit.DAYS);
        List<SwingPredictionRegistry> rows = repository.findSince(since);
        return buildSummary(rows, lookbackDays);
    }

    public List<SwingValidationDtos.SwingBucketStatsDto> byRegime(int lookbackDays) {
        return bucket(repository.findSince(Instant.now().minus(lookbackDays, ChronoUnit.DAYS)),
                SwingPredictionRegistry::getRegime);
    }

    public List<SwingValidationDtos.SwingBucketStatsDto> byEntryGrade(int lookbackDays) {
        return bucket(repository.findSince(Instant.now().minus(lookbackDays, ChronoUnit.DAYS)),
                SwingPredictionRegistry::getEntryGrade);
    }

    public List<SwingValidationDtos.SwingBucketStatsDto> byAction(int lookbackDays) {
        return bucket(repository.findSince(Instant.now().minus(lookbackDays, ChronoUnit.DAYS)),
                SwingPredictionRegistry::getOperationalAction);
    }

    public SwingValidationDtos.SwingValidationDashboardDto dashboard(int lookbackDays) {
        int days = lookbackDays > 0 ? lookbackDays : 30;
        List<SwingPredictionRegistry> rows30 = repository.findSince(
                Instant.now().minus(days, ChronoUnit.DAYS));
        List<SwingValidationDtos.SwingBucketStatsDto> regimes = bucket(rows30, SwingPredictionRegistry::getRegime);
        List<SwingValidationDtos.SwingBucketStatsDto> grades = bucket(rows30, SwingPredictionRegistry::getEntryGrade);
        List<SwingValidationDtos.SwingBucketStatsDto> actions = bucket(rows30, SwingPredictionRegistry::getOperationalAction);

        SwingValidationDtos.SwingBucketStatsDto best = regimes.stream()
                .filter(r -> r.predictions() >= 5)
                .max(Comparator.comparingDouble(SwingValidationDtos.SwingBucketStatsDto::winRate))
                .orElse(null);
        SwingValidationDtos.SwingBucketStatsDto worst = regimes.stream()
                .filter(r -> r.predictions() >= 5)
                .min(Comparator.comparingDouble(SwingValidationDtos.SwingBucketStatsDto::winRate))
                .orElse(null);

        return new SwingValidationDtos.SwingValidationDashboardDto(
                buildSummary(rows30, days),
                buildSummary(repository.findSince(Instant.now().minus(90, ChronoUnit.DAYS)), 90),
                actions,
                grades,
                regimes,
                best,
                worst
        );
    }

    private SwingValidationDtos.SwingValidationSummaryDto buildSummary(
            List<SwingPredictionRegistry> rows, int lookbackDays
    ) {
        return summarize(rows, lookbackDays);
    }

    /**
     * Win rate uses only SUCCESS, PARTIAL_SUCCESS, and FAILURE.
     * SUCCESS is the only win. PARTIAL_SUCCESS is a resolved non-win.
     * OPEN, a missing status, EXPIRED, and INVALIDATED are not in the denominator.
     * The 90-day banner passes {@code lookbackDays} 90 from {@link #dashboard(int)}.
     */
    static SwingValidationDtos.SwingValidationSummaryDto summarize(
            List<SwingPredictionRegistry> rows, int lookbackDays
    ) {
        List<SwingPredictionRegistry> safe = rows == null ? List.of() : rows;
        long unresolved = safe.stream().filter(r -> isUnresolved(r.getOutcomeStatus())).count();
        long excluded = safe.stream().filter(r -> isExcluded(r.getOutcomeStatus())).count();
        List<SwingPredictionRegistry> scored = safe.stream()
                .filter(r -> isScored(r.getOutcomeStatus()))
                .toList();
        long success = scored.stream()
                .filter(r -> r.getOutcomeStatus() == SwingPredictionOutcomeStatus.SUCCESS)
                .count();
        long targetHits = scored.stream().filter(r -> Boolean.TRUE.equals(r.getTargetHit())).count();
        long stopHits = scored.stream().filter(r -> Boolean.TRUE.equals(r.getStopHit())).count();
        double avgReturn = scored.stream()
                .filter(r -> r.getCurrentReturnPct() != null)
                .mapToDouble(r -> r.getCurrentReturnPct().doubleValue())
                .average()
                .orElse(0);
        boolean defined = !scored.isEmpty();
        double winRate = defined ? (success * 100.0 / scored.size()) : 0;
        double targetHitRate = defined ? (targetHits * 100.0 / scored.size()) : 0;
        double stopHitRate = defined ? (stopHits * 100.0 / scored.size()) : 0;

        return new SwingValidationDtos.SwingValidationSummaryDto(
                lookbackDays,
                round1(winRate),
                round1(avgReturn),
                round1(targetHitRate),
                round1(stopHitRate),
                unresolved,
                scored.size(),
                safe.size(),
                scored.size(),
                unresolved,
                excluded,
                defined
        );
    }

    static boolean isScored(SwingPredictionOutcomeStatus status) {
        return status == SwingPredictionOutcomeStatus.SUCCESS
                || status == SwingPredictionOutcomeStatus.PARTIAL_SUCCESS
                || status == SwingPredictionOutcomeStatus.FAILURE;
    }

    static boolean isUnresolved(SwingPredictionOutcomeStatus status) {
        return status == null || status == SwingPredictionOutcomeStatus.OPEN;
    }

    static boolean isExcluded(SwingPredictionOutcomeStatus status) {
        return status == SwingPredictionOutcomeStatus.EXPIRED
                || status == SwingPredictionOutcomeStatus.INVALIDATED;
    }

    private List<SwingValidationDtos.SwingBucketStatsDto> bucket(
            List<SwingPredictionRegistry> rows,
            java.util.function.Function<SwingPredictionRegistry, String> keyFn
    ) {
        return rows.stream()
                .filter(r -> isScored(r.getOutcomeStatus()))
                .collect(java.util.stream.Collectors.groupingBy(
                        r -> keyFn.apply(r) != null ? keyFn.apply(r) : "—",
                        java.util.stream.Collectors.toList()))
                .entrySet().stream()
                .map(e -> toBucket(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(SwingValidationDtos.SwingBucketStatsDto::bucket))
                .toList();
    }

    private SwingValidationDtos.SwingBucketStatsDto toBucket(String bucket, List<SwingPredictionRegistry> list) {
        long success = list.stream()
                .filter(r -> r.getOutcomeStatus() == SwingPredictionOutcomeStatus.SUCCESS)
                .count();
        double avg = list.stream()
                .filter(r -> r.getCurrentReturnPct() != null)
                .mapToDouble(r -> r.getCurrentReturnPct().doubleValue())
                .average()
                .orElse(0);
        double wr = list.isEmpty() ? 0 : success * 100.0 / list.size();
        return new SwingValidationDtos.SwingBucketStatsDto(
                bucket, list.size(), success, round1(wr), round1(avg));
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
