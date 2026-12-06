package com.tradingbot.paper;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.models.PaperExecutionRecord;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * One pass over paper execution records. The active list, open count, and averages
 * come from that pass. Records are not modified.
 */
public final class PaperPortfolioMath {

    public static final ZoneId NEW_YORK = ZoneId.of("America/New_York");
    public static final String EXCURSION_UNIT = "ENTRY_PRICE_FRACTION";
    public static final String EXCURSION_BASIS =
            "(mark - entry) / entry. Not profit divided by stop distance, and not an R multiple.";
    public static final String OPEN_COUNT_MEANING =
            "SUBMITTED, PARTIALLY_FILLED, FILLED, and OPEN records that pass the current eligibility filter. "
                    + "PARTIALLY_FILLED is open. PENDING and REJECTED are not open.";
    public static final List<String> EXCLUDED_STATUSES = List.of("PENDING", "REJECTED", "BLOCKED");
    public static final String AVAILABLE = "AVAILABLE";
    public static final String UNAVAILABLE = "UNAVAILABLE";

    private static final Set<PaperExecutionStatus> ACTIVE = EnumSet.of(
            PaperExecutionStatus.SUBMITTED,
            PaperExecutionStatus.PARTIALLY_FILLED,
            PaperExecutionStatus.FILLED,
            PaperExecutionStatus.OPEN
    );
    private static final Set<PaperExecutionStatus> EXCURSION = EnumSet.of(
            PaperExecutionStatus.SUBMITTED,
            PaperExecutionStatus.PARTIALLY_FILLED,
            PaperExecutionStatus.FILLED,
            PaperExecutionStatus.OPEN,
            PaperExecutionStatus.CLOSED
    );

    private PaperPortfolioMath() {
    }

    public record Result(
            List<PaperExecutionRecord> active,
            LiveTraderDtos.PnlSummaryDto pnl,
            PaperExecutionDtos.ExecutionAnalyticsDto analytics,
            LiveTraderDtos.PortfolioPopulationDto population
    ) {
    }

    public static Result capture(
            List<PaperExecutionRecord> all,
            Predicate<PaperExecutionRecord> eligible,
            Instant now
    ) {
        List<PaperExecutionRecord> rows = all == null ? List.of() : List.copyOf(all);
        Predicate<PaperExecutionRecord> allow = eligible == null ? record -> true : eligible;
        Instant asOf = now == null ? Instant.now() : now;
        LocalDate today = asOf.atZone(NEW_YORK).toLocalDate();

        List<PaperExecutionRecord> active = new ArrayList<>();
        int closedAll = 0;
        int closedToday = 0;
        int blocked = 0;
        BigDecimal realizedSum = BigDecimal.ZERO;
        int realizedN = 0;
        BigDecimal mfeSum = BigDecimal.ZERO;
        int mfeN = 0;
        BigDecimal maeSum = BigDecimal.ZERO;
        int maeN = 0;
        BigDecimal slipSum = BigDecimal.ZERO;
        int slipN = 0;
        int continuation = 0;
        Map<String, PaperExecutionDtos.RegimeStatsDto> byRegime = new LinkedHashMap<>();

        for (PaperExecutionRecord record : rows) {
            PaperExecutionStatus status = record.getStatus();
            if (status == PaperExecutionStatus.BLOCKED) {
                blocked++;
                continue;
            }
            if (status == PaperExecutionStatus.CLOSED) {
                closedAll++;
                if (record.getClosedAt() != null
                        && today.equals(record.getClosedAt().atZone(NEW_YORK).toLocalDate())) {
                    closedToday++;
                }
            }
            if (status != null && ACTIVE.contains(status) && allow.test(record)) {
                active.add(record);
            }
            if (status == null || !EXCURSION.contains(status)) {
                continue;
            }
            if (record.getSlippage() != null) {
                slipSum = slipSum.add(record.getSlippage());
                slipN++;
            }
            if (record.getRealizedR() != null) {
                realizedSum = realizedSum.add(record.getRealizedR());
                realizedN++;
            }
            if (record.getMfeR() != null) {
                mfeSum = mfeSum.add(record.getMfeR());
                mfeN++;
            }
            if (record.getMaeR() != null) {
                maeSum = maeSum.add(record.getMaeR());
                maeN++;
            }
            if (Boolean.TRUE.equals(record.getContinuationSurvival())) {
                continuation++;
            }
            String regime = record.getRegime() != null ? record.getRegime() : "UNKNOWN";
            PaperExecutionDtos.RegimeStatsDto prev = byRegime.get(regime);
            byRegime.put(regime, prev == null
                    ? regimeStart(regime, record)
                    : regimeAdd(prev, record));
        }

        BigDecimal openFavorable = null;
        int openFavorableN = 0;
        BigDecimal openFavorableSum = BigDecimal.ZERO;
        for (PaperExecutionRecord record : active) {
            if (record.getMfeR() != null) {
                openFavorableSum = openFavorableSum.add(record.getMfeR());
                openFavorableN++;
            }
        }
        if (openFavorableN > 0) {
            openFavorable = openFavorableSum.setScale(4, RoundingMode.HALF_UP);
        }

        LiveTraderDtos.PnlSummaryDto pnl = new LiveTraderDtos.PnlSummaryDto(
                null,
                realizedN == 0 ? BigDecimal.ZERO : realizedSum.setScale(4, RoundingMode.HALF_UP),
                active.size(),
                closedToday,
                avg(realizedSum, realizedN),
                continuation,
                closedAll,
                active.size(),
                openFavorable,
                avg(mfeSum, mfeN),
                avg(maeSum, maeN),
                mfeN,
                EXCURSION_UNIT,
                AVAILABLE,
                asOf.toEpochMilli()
        );
        PaperExecutionDtos.ExecutionAnalyticsDto analytics = PaperExecutionDtos.ExecutionAnalyticsDto.builder()
                .totalProbes(rows.size())
                .openCount(active.size())
                .closedCount(closedAll)
                .blockedCount(blocked)
                .byRegime(byRegime)
                .avgSlippage(avg(slipSum, slipN))
                .avgRealizedR(avg(realizedSum, realizedN))
                .avgMfeR(avg(mfeSum, mfeN))
                .avgMaeR(avg(maeSum, maeN))
                .closedToday(closedToday)
                .excursionSampleCount(mfeN)
                .excursionUnit(EXCURSION_UNIT)
                .excursionBasis(EXCURSION_BASIS)
                .excursionExcludedStatuses(EXCLUDED_STATUSES)
                .build();
        LiveTraderDtos.PortfolioPopulationDto population = new LiveTraderDtos.PortfolioPopulationDto(
                asOf.toEpochMilli(),
                AVAILABLE,
                rows.size(),
                active.size(),
                active.size(),
                closedToday,
                closedAll,
                OPEN_COUNT_MEANING,
                EXCURSION_UNIT,
                EXCURSION_BASIS,
                EXCLUDED_STATUSES
        );
        return new Result(List.copyOf(active), pnl, analytics, population);
    }

    public static LiveTraderDtos.PortfolioPopulationDto unavailable(Instant now) {
        Instant asOf = now == null ? Instant.now() : now;
        return new LiveTraderDtos.PortfolioPopulationDto(
                asOf.toEpochMilli(),
                UNAVAILABLE,
                null,
                null,
                null,
                null,
                null,
                OPEN_COUNT_MEANING,
                EXCURSION_UNIT,
                EXCURSION_BASIS,
                EXCLUDED_STATUSES
        );
    }

    public static LiveTraderDtos.PnlSummaryDto unavailablePnl(Instant now) {
        Instant asOf = now == null ? Instant.now() : now;
        return new LiveTraderDtos.PnlSummaryDto(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                EXCURSION_UNIT,
                UNAVAILABLE,
                asOf.toEpochMilli()
        );
    }

    private static BigDecimal avg(BigDecimal sum, int n) {
        if (n == 0) {
            return null;
        }
        return sum.divide(BigDecimal.valueOf(n), 4, RoundingMode.HALF_UP);
    }

    private static PaperExecutionDtos.RegimeStatsDto regimeStart(String regime, PaperExecutionRecord record) {
        return regimeAdd(PaperExecutionDtos.RegimeStatsDto.builder()
                .regime(regime)
                .count(0)
                .closed(0)
                .avgRealizedR(null)
                .avgMfeR(null)
                .avgMaeR(null)
                .continuationSurvivalCount(0)
                .build(), record);
    }

    private static PaperExecutionDtos.RegimeStatsDto regimeAdd(
            PaperExecutionDtos.RegimeStatsDto prev,
            PaperExecutionRecord record
    ) {
        int count = prev.getCount() + 1;
        int closed = prev.getClosed() + (record.getStatus() == PaperExecutionStatus.CLOSED ? 1 : 0);
        int survival = prev.getContinuationSurvivalCount()
                + (Boolean.TRUE.equals(record.getContinuationSurvival()) ? 1 : 0);
        return PaperExecutionDtos.RegimeStatsDto.builder()
                .regime(prev.getRegime())
                .count(count)
                .closed(closed)
                .avgRealizedR(rolling(prev.getAvgRealizedR(), prev.getCount(), record.getRealizedR()))
                .avgMfeR(rolling(prev.getAvgMfeR(), prev.getCount(), record.getMfeR()))
                .avgMaeR(rolling(prev.getAvgMaeR(), prev.getCount(), record.getMaeR()))
                .continuationSurvivalCount(survival)
                .build();
    }

    private static BigDecimal rolling(BigDecimal prevAvg, int prevCount, BigDecimal next) {
        if (next == null) {
            return prevAvg;
        }
        if (prevAvg == null || prevCount == 0) {
            return next;
        }
        return prevAvg.multiply(BigDecimal.valueOf(prevCount))
                .add(next)
                .divide(BigDecimal.valueOf(prevCount + 1), 4, RoundingMode.HALF_UP);
    }
}
