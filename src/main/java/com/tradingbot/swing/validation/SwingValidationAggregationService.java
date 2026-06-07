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
        long open = rows.stream()
                .filter(r -> r.getOutcomeStatus() == SwingPredictionOutcomeStatus.OPEN)
                .count();
        List<SwingPredictionRegistry> done = rows.stream()
                .filter(r -> r.getOutcomeStatus() != SwingPredictionOutcomeStatus.OPEN)
                .toList();
        long success = done.stream()
                .filter(r -> r.getOutcomeStatus() == SwingPredictionOutcomeStatus.SUCCESS)
                .count();
        long targetHits = done.stream().filter(r -> Boolean.TRUE.equals(r.getTargetHit())).count();
        long stopHits = done.stream().filter(r -> Boolean.TRUE.equals(r.getStopHit())).count();
        double avgReturn = done.stream()
                .filter(r -> r.getCurrentReturnPct() != null)
                .mapToDouble(r -> r.getCurrentReturnPct().doubleValue())
                .average()
                .orElse(0);
        double winRate = done.isEmpty() ? 0 : (success * 100.0 / done.size());
        double targetHitRate = done.isEmpty() ? 0 : (targetHits * 100.0 / done.size());
        double stopHitRate = done.isEmpty() ? 0 : (stopHits * 100.0 / done.size());

        return new SwingValidationDtos.SwingValidationSummaryDto(
                lookbackDays,
                round1(winRate),
                round1(avgReturn),
                round1(targetHitRate),
                round1(stopHitRate),
                open,
                done.size(),
                rows.size()
        );
    }

    private List<SwingValidationDtos.SwingBucketStatsDto> bucket(
            List<SwingPredictionRegistry> rows,
            java.util.function.Function<SwingPredictionRegistry, String> keyFn
    ) {
        return rows.stream()
                .filter(r -> r.getOutcomeStatus() != SwingPredictionOutcomeStatus.OPEN)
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
