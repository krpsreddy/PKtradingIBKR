package com.tradingbot.scanner.validation;

import com.tradingbot.scanner.regime.RegimeDecisionSnapshot;
import com.tradingbot.symbol.SymbolContext;
import com.tradingbot.symbol.SymbolContextRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Phase 238 — captures bullish rejections and measures forward outcomes. */
@Service
@RequiredArgsConstructor
public class FalseNegativeValidationService {

    private static final int RAW_BULLISH_MIN = 90;
    private static final long HORIZON_30_MS = 30L * 60 * 1000;
    private static final long HORIZON_60_MS = 60L * 60 * 1000;
    private static final long HORIZON_120_MS = 120L * 60 * 1000;
    private static final long DEDUPE_MS = 120_000;
    private static final ZoneId ET = ZoneId.of("America/New_York");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final FalseNegativeValidationStore store;
    private final SymbolContextRegistry symbolContextRegistry;

    /** Called on every regime audit tick. */
    public void onRegimeScan(RegimeDecisionSnapshot snap, SymbolContext ctx) {
        if (snap == null || !shouldCapture(snap)) {
            return;
        }
        if (isDuplicate(snap.getSymbol(), snap.getTimestampMs())) {
            return;
        }
        double price = capturePrice(ctx);
        if (price <= 0) {
            return;
        }
        FalseNegativeCapture row = new FalseNegativeCapture();
        row.setId(snap.getSymbol() + "-" + snap.getTimestampMs());
        row.setSymbol(snap.getSymbol());
        row.setTimestampMs(snap.getTimestampMs());
        row.setBullishLeader(snap.getBullishLeader());
        row.setBullishScore(snap.getRawBullishScore() > 0 ? snap.getRawBullishScore() : snap.getTopBullishScore());
        row.setEffectiveBullish(snap.getEffectiveBullishScore());
        row.setSelectedRegime(snap.getFinalRegime());
        row.setSelectedScore(snap.getWinningScore());
        row.setTotalPenalty(snap.getTotalPenalty());
        row.setPmPenalty(snap.getPmPenalty());
        row.setRvolPenalty(snap.getRvolPenalty());
        row.setSupportPenalty(snap.getSupportPenalty());
        row.setIntegrityPenalty(snap.getIntegrityPenalty());
        row.setOtherPenalty(snap.getOtherPenalty());
        row.setPenaltyPattern(snap.getPenaltyPattern() != null ? snap.getPenaltyPattern() : "NONE");
        row.setCapturePrice(price);
        row.setRunningHigh(price);
        store.append(row);
    }

    /** Update forward metrics for all pending captures (scheduler). */
    public void refreshForwardOutcomes() {
        long now = System.currentTimeMillis();
        for (FalseNegativeCapture c : store.all()) {
            if (c.getClassification() != FalseNegativeOutcomeClassification.PENDING
                    && c.isHorizon120Done()) {
                continue;
            }
            SymbolContext ctx = symbolContextRegistry.get(c.getSymbol());
            double price = currentPrice(ctx, c.getCapturePrice());
            if (price > c.getRunningHigh()) {
                c.setRunningHigh(price);
            }
            long elapsed = now - c.getTimestampMs();
            if (elapsed >= HORIZON_30_MS && !c.isHorizon30Done()) {
                c.setForwardReturn30m(FalseNegativeOutcomeClassifier.forwardReturnPct(c.getCapturePrice(), price));
                c.setHorizon30Done(true);
            }
            if (elapsed >= HORIZON_60_MS && !c.isHorizon60Done()) {
                c.setForwardReturn60m(FalseNegativeOutcomeClassifier.forwardReturnPct(c.getCapturePrice(), price));
                c.setHorizon60Done(true);
            }
            if (elapsed >= HORIZON_120_MS && !c.isHorizon120Done()) {
                c.setForwardReturn120m(FalseNegativeOutcomeClassifier.forwardReturnPct(c.getCapturePrice(), price));
                c.setHorizon120Done(true);
                double maxMove = FalseNegativeOutcomeClassifier.maxMovePct(c.getCapturePrice(), c.getRunningHigh());
                c.setClassification(FalseNegativeOutcomeClassifier.classify(maxMove));
            }
        }
    }

    public FalseNegativeValidationDtos.FalseNegativeOutcomesReport outcomesThisWeek(int limit) {
        long weekStart = ZonedDateTime.now(ET).with(java.time.DayOfWeek.MONDAY).truncatedTo(ChronoUnit.DAYS)
                .toInstant().toEpochMilli();
        List<FalseNegativeCapture> week = store.all().stream()
                .filter(c -> c.getTimestampMs() >= weekStart)
                .toList();
        refreshForwardOutcomes();
        List<FalseNegativeValidationDtos.FalseNegativeOutcomeRow> rows = week.stream()
                .map(this::toRow)
                .sorted(Comparator.<FalseNegativeValidationDtos.FalseNegativeOutcomeRow>comparingDouble(
                        r -> r.forward().maxMovePct() != null ? r.forward().maxMovePct() : 0).reversed())
                .limit(Math.min(100, Math.max(1, limit)))
                .toList();
        int pending = 0;
        int correct = 0;
        int fn = 0;
        int severe = 0;
        for (FalseNegativeCapture c : week) {
            switch (c.getClassification()) {
                case PENDING -> pending++;
                case CORRECT_REJECTION -> correct++;
                case FALSE_NEGATIVE -> fn++;
                case SEVERE_FALSE_NEGATIVE -> severe++;
                default -> {
                }
            }
        }
        return new FalseNegativeValidationDtos.FalseNegativeOutcomesReport(
                week.size(),
                pending,
                correct,
                fn,
                severe,
                rows,
                penaltyCostStats(week)
        );
    }

    static boolean shouldCapture(RegimeDecisionSnapshot snap) {
        int raw = snap.getRawBullishScore() > 0 ? snap.getRawBullishScore() : snap.getTopBullishScore();
        if (raw < RAW_BULLISH_MIN) {
            return false;
        }
        String leader = snap.getBullishLeader();
        String selected = snap.getFinalRegime();
        if (leader == null || selected == null) {
            return false;
        }
        String mappedLeader = mapLeaderLabel(leader);
        return !mappedLeader.equalsIgnoreCase(selected) && !leader.equalsIgnoreCase(selected);
    }

    private static String mapLeaderLabel(String leader) {
        return switch (leader) {
            case "COMPRESSION_BREAKOUT" -> "COMPRESSION_BREAKOUT";
            case "EARLY_EXPANSION" -> "EARLY_EXPANSION";
            case "CONTINUATION" -> "CONFIRMING";
            case "SECOND_LEG" -> "PERSISTING";
            default -> leader;
        };
    }

    private boolean isDuplicate(String symbol, long timestampMs) {
        return store.all().stream()
                .anyMatch(c -> c.getSymbol().equals(symbol)
                        && Math.abs(c.getTimestampMs() - timestampMs) < DEDUPE_MS);
    }

    private static double capturePrice(SymbolContext ctx) {
        if (ctx == null || ctx.getLastPrice() == null || ctx.getLastPrice() <= 0) {
            return 0;
        }
        return ctx.getLastPrice();
    }

    private static double currentPrice(SymbolContext ctx, double fallback) {
        if (ctx != null && ctx.getLastPrice() != null && ctx.getLastPrice() > 0) {
            return ctx.getLastPrice();
        }
        return fallback;
    }

    private FalseNegativeValidationDtos.FalseNegativeOutcomeRow toRow(FalseNegativeCapture c) {
        double maxMove = FalseNegativeOutcomeClassifier.maxMovePct(c.getCapturePrice(), c.getRunningHigh());
        var penalties = new FalseNegativeValidationDtos.PenaltySnapshot(
                c.getTotalPenalty(),
                c.getPmPenalty(),
                c.getRvolPenalty(),
                c.getSupportPenalty(),
                c.getIntegrityPenalty(),
                c.getOtherPenalty(),
                c.getPenaltyPattern()
        );
        var forward = new FalseNegativeValidationDtos.ForwardMetrics(
                c.getForwardReturn30m(),
                c.getForwardReturn60m(),
                c.getForwardReturn120m(),
                c.getRunningHigh(),
                round1(maxMove)
        );
        return new FalseNegativeValidationDtos.FalseNegativeOutcomeRow(
                c.getId(),
                c.getSymbol(),
                c.getTimestampMs(),
                formatTimeEt(c.getTimestampMs()),
                c.getBullishLeader(),
                c.getBullishScore(),
                c.getEffectiveBullish(),
                c.getSelectedRegime(),
                c.getSelectedScore(),
                penalties,
                c.getCapturePrice(),
                forward,
                c.getClassification().name(),
                c.isHorizon120Done()
        );
    }

    private static List<FalseNegativeValidationDtos.PenaltyCostStat> penaltyCostStats(
            List<FalseNegativeCapture> week
    ) {
        Map<String, List<FalseNegativeCapture>> byPattern = new HashMap<>();
        for (FalseNegativeCapture c : week) {
            if (c.getClassification() != FalseNegativeOutcomeClassification.FALSE_NEGATIVE
                    && c.getClassification() != FalseNegativeOutcomeClassification.SEVERE_FALSE_NEGATIVE) {
                continue;
            }
            String p = c.getPenaltyPattern() != null ? c.getPenaltyPattern() : "NONE";
            byPattern.computeIfAbsent(p, k -> new ArrayList<>()).add(c);
        }
        return byPattern.entrySet().stream()
                .map(e -> {
                    double avg = e.getValue().stream()
                            .mapToDouble(c -> FalseNegativeOutcomeClassifier.maxMovePct(
                                    c.getCapturePrice(), c.getRunningHigh()))
                            .average().orElse(0);
                    return new FalseNegativeValidationDtos.PenaltyCostStat(
                            e.getKey(), e.getValue().size(), round1(avg));
                })
                .sorted(Comparator.comparingInt(FalseNegativeValidationDtos.PenaltyCostStat::falseNegativeCount)
                        .reversed())
                .toList();
    }

    public static String formatTimeEt(long timestampMs) {
        return Instant.ofEpochMilli(timestampMs).atZone(ET).format(TIME_FMT);
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
