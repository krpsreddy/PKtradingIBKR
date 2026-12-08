package com.tradingbot.portfolio;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.paper.ActivePositionViewService;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.paper.PaperExecutionStatus;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.strategy.StrategyDescriptor;
import com.tradingbot.strategy.StrategyIds;
import com.tradingbot.strategy.StrategyRegistry;
import com.tradingbot.strategy.StrategySelectionService;
import com.tradingbot.strategy.pkj025.Pkj025DailyService;
import com.tradingbot.strategy.pkj025.Pkj025Dtos;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Read-only aggregation of positions and P&L across strategies. It reuses the existing services
 * (paper-execution research/view services for intraday, the PKJ-025 dashboard for the daily strategy)
 * and never writes, routes or evaluates anything.
 */
@Service
public class PortfolioViewService {

    public static final String ALL = "ALL";

    private final StrategyRegistry registry;
    private final StrategySelectionService selection;
    private final PaperExecutionResearchService research;
    private final ActivePositionViewService activeView;
    private final Pkj025DailyService pkj025;

    public PortfolioViewService(StrategyRegistry registry, StrategySelectionService selection,
                                PaperExecutionResearchService research, ActivePositionViewService activeView,
                                Pkj025DailyService pkj025) {
        this.registry = registry;
        this.selection = selection;
        this.research = research;
        this.activeView = activeView;
        this.pkj025 = pkj025;
    }

    /** Normalises a strategy filter; throws IllegalArgumentException for an unknown strategy id. */
    public String normalizeFilter(String raw) {
        if (raw == null || raw.isBlank() || ALL.equalsIgnoreCase(raw.trim())) {
            return ALL;
        }
        String id = raw.trim();
        for (StrategyDescriptor d : registry.descriptors()) {
            if (d.id().equalsIgnoreCase(id)) {
                return d.id();
            }
        }
        throw new IllegalArgumentException("Unknown strategy " + raw);
    }

    public PortfolioDtos.PositionsResponse positions(String strategyFilter) {
        String filter = normalizeFilter(strategyFilter);
        List<String> warnings = new ArrayList<>();
        List<PortfolioDtos.PositionRow> intraday = intradayRows(warnings);
        List<PortfolioDtos.PositionRow> daily = pkj025Rows(null, warnings);
        List<PortfolioDtos.StrategyCount> counts = new ArrayList<>();
        for (StrategyDescriptor d : registry.descriptors()) {
            int n = StrategyIds.INTRADAY.equals(d.id()) ? intraday.size()
                    : StrategyIds.PKJ_025.equals(d.id()) ? daily.size() : 0;
            counts.add(new PortfolioDtos.StrategyCount(d.id(), d.name(), d.timeframe(), selection.isActive(d.id()), n));
        }
        List<PortfolioDtos.PositionRow> rows = new ArrayList<>();
        if (ALL.equals(filter) || StrategyIds.INTRADAY.equals(filter)) {
            rows.addAll(intraday);
        }
        if (ALL.equals(filter) || StrategyIds.PKJ_025.equals(filter)) {
            rows.addAll(daily);
        }
        return new PortfolioDtos.PositionsResponse(Instant.now(), selection.activeStrategyId(), filter, counts,
                rows.size(), rows, warnings);
    }

    public PortfolioDtos.PnlResponse pnl() {
        List<String> warnings = new ArrayList<>();
        List<PortfolioDtos.StrategyPnl> by = new ArrayList<>();
        by.add(intradayPnl(warnings));
        PortfolioDtos.StrategyPnl daily = pkj025Pnl(warnings);
        if (daily != null) {
            by.add(daily);
        }
        int open = 0;
        int closed = 0;
        double realized = 0;
        double unrealized = 0;
        List<String> realizedIncludes = new ArrayList<>();
        List<String> unrealizedIncludes = new ArrayList<>();
        for (PortfolioDtos.StrategyPnl s : by) {
            open += s.openPositions();
            closed += s.closedTrades();
            if (s.realizedPnl() != null) {
                realized += s.realizedPnl();
                realizedIncludes.add(s.strategyId());
            }
            if (s.unrealizedPnl() != null) {
                unrealized += s.unrealizedPnl();
                unrealizedIncludes.add(s.strategyId());
            }
        }
        StringBuilder note = new StringBuilder("Combined = sum of the per-strategy dollar figures that exist.");
        for (PortfolioDtos.StrategyPnl s : by) {
            PortfolioDtos.DollarCoverage c = s.dollarCoverage();
            if (c != null && c.withoutDollars() > 0) {
                note.append(' ').append(s.strategyId()).append(" realized dollars cover ").append(c.withDollars())
                        .append(" of ").append(c.closedTrades()).append(" closed trades; the rest are R only.");
            }
        }
        note.append(" Equity bases differ per strategy and are not summed.");
        PortfolioDtos.CombinedPnl combined = new PortfolioDtos.CombinedPnl(open, closed, round2(realized),
                round2(unrealized), round2(realized + unrealized), realizedIncludes, unrealizedIncludes, note.toString());
        return new PortfolioDtos.PnlResponse(Instant.now(), selection.activeStrategyId(), combined, by, warnings);
    }

    // ------------------------------------------------------------------ intraday (paper_execution_records)

    List<PortfolioDtos.PositionRow> intradayRows(List<String> warnings) {
        List<PaperExecutionDtos.PaperExecutionRecordDto> active;
        try {
            active = activeView.enrichActive(research.activeRecords());
        } catch (RuntimeException ex) {
            warnings.add("Intraday positions unavailable: " + ex.getMessage());
            return List.of();
        }
        String name = name(StrategyIds.INTRADAY);
        String tf = timeframe(StrategyIds.INTRADAY);
        List<PortfolioDtos.PositionRow> out = new ArrayList<>();
        for (PaperExecutionDtos.PaperExecutionRecordDto p : active) {
            Double entry = d(p.getFillPrice() != null ? p.getFillPrice() : p.getEntryPrice());
            Double mark = d(p.getCurrentPrice());
            Double mv = mark == null ? null : round2(mark * p.getQuantity());
            Instant opened = p.getFilledAt() != null ? p.getFilledAt() : p.getSubmittedAt();
            out.add(new PortfolioDtos.PositionRow(StrategyIds.INTRADAY + ":" + p.getId(), StrategyIds.INTRADAY, name, tf,
                    "paper_execution_records", p.getId(), p.getSymbol(), "LONG", p.getQuantity(), entry, mark,
                    p.getMarkAsOfEpochMs() == null ? null : Instant.ofEpochMilli(p.getMarkAsOfEpochMs()).toString(),
                    mv, d(p.getUnrealizedPnL()), d(p.getUnrealizedPnLPercent()),
                    opened == null ? null : opened.toString(), p.getDaysOpen(), "DAYS", false, null,
                    p.getExitSuggestion(), p.getStatus() == null ? null : p.getStatus().name(), true));
        }
        return out;
    }

    PortfolioDtos.StrategyPnl intradayPnl(List<String> warnings) {
        List<PortfolioDtos.PositionRow> open = intradayRows(warnings);
        Double unrealized = null;
        for (PortfolioDtos.PositionRow r : open) {
            if (r.unrealizedPnl() != null) {
                unrealized = (unrealized == null ? 0 : unrealized) + r.unrealizedPnl();
            }
        }
        if (open.isEmpty()) {
            unrealized = 0.0;
        }
        int closed = 0;
        int wins = 0;
        double sumR = 0;
        double winR = 0;
        double lossR = 0;
        int withDollars = 0;
        double knownPnl = 0;
        double knownCosts = 0;
        try {
            for (PaperExecutionRecord r : research.history()) {
                if (r.getStatus() != PaperExecutionStatus.CLOSED) {
                    continue;
                }
                closed++;
                double rr = r.getRealizedR() == null ? 0 : r.getRealizedR().doubleValue();
                sumR += rr;
                if (rr > 0) {
                    wins++;
                    winR += rr;
                } else {
                    lossR += -rr;
                }
                if (r.getRealizedPnl() != null) {
                    withDollars++;
                    knownPnl += r.getRealizedPnl().doubleValue();
                    if (r.getTransactionCosts() != null) {
                        knownCosts += r.getTransactionCosts().doubleValue();
                    }
                }
            }
        } catch (RuntimeException ex) {
            warnings.add("Intraday history unavailable: " + ex.getMessage());
        }
        Double pf = lossR > 0 ? round2(winR / lossR) : null;
        int without = closed - withDollars;
        boolean dollars = withDollars > 0;
        Double realized = dollars ? round2(knownPnl) : null;
        Double total = unrealized == null ? realized
                : round2((realized == null ? 0 : realized) + unrealized);
        String coverageNote = closed == 0 ? "No closed intraday trades."
                : without == 0 ? "All closed trades have recorded exit prices."
                : without + " of " + closed + " closed trades have no recorded exit price (closed before dollar "
                        + "P&L was recorded) and are not reconstructable; their results exist in R only.";
        PortfolioDtos.DollarCoverage coverage = new PortfolioDtos.DollarCoverage(closed, withDollars, without,
                closed == 0 ? null : round2(100.0 * withDollars / closed), dollars ? round2(knownPnl) : null,
                dollars ? round2(knownCosts) : null, coverageNote);
        if (without > 0) {
            warnings.add("Intraday realized dollars cover " + withDollars + " of " + closed + " closed trades.");
        }
        return new PortfolioDtos.StrategyPnl(StrategyIds.INTRADAY, name(StrategyIds.INTRADAY),
                timeframe(StrategyIds.INTRADAY), selection.isActive(StrategyIds.INTRADAY), "paper_execution_records",
                open.size(), closed, wins, closed - wins, closed == 0 ? null : round2(100.0 * wins / closed), pf, "R",
                realized, unrealized == null ? null : round2(unrealized), total,
                round2(sumR), null, null, null, dollars,
                "Win rate, profit factor and realizedR use the stored R values for all closed trades. Realized "
                        + "dollars include only trades with a recorded exit price (" + withDollars + " of " + closed
                        + "). History is limited to the latest 2000 records.", coverage);
    }
    // ------------------------------------------------------------------ PKJ-025 (strategy_position)

    List<PortfolioDtos.PositionRow> pkj025Rows(Pkj025Dtos.Dashboard dash, List<String> warnings) {
        Pkj025Dtos.Dashboard d = dash;
        if (d == null) {
            try {
                d = pkj025.dashboard();
            } catch (RuntimeException ex) {
                warnings.add("PKJ-025 positions unavailable: " + ex.getMessage());
                return List.of();
            }
        }
        String name = name(StrategyIds.PKJ_025);
        List<PortfolioDtos.PositionRow> out = new ArrayList<>();
        for (Pkj025Dtos.OpenPositionDto p : d.openPositions()) {
            out.add(new PortfolioDtos.PositionRow(StrategyIds.PKJ_025 + ":" + p.id(), StrategyIds.PKJ_025, name, "1D",
                    "strategy_position", p.id(), p.symbol(), "LONG", p.quantity(), p.entryPrice(), p.lastClose(),
                    p.lastMarkDate() == null ? null : p.lastMarkDate().toString(), p.marketValue(), p.unrealizedPnl(),
                    p.unrealizedPct(), p.entryDate() == null ? null : p.entryDate().toString(), p.sessionsHeld(),
                    "SESSIONS", p.exitCandidate(), p.exitOn() == null ? null : p.exitOn().toString(), p.exitReason(),
                    "OPEN", false));
        }
        return out;
    }

    PortfolioDtos.StrategyPnl pkj025Pnl(List<String> warnings) {
        Pkj025Dtos.Dashboard d;
        try {
            d = pkj025.dashboard();
        } catch (RuntimeException ex) {
            warnings.add("PKJ-025 P&L unavailable: " + ex.getMessage());
            return null;
        }
        Pkj025Dtos.PerformanceDto p = d.performance();
        int open = d.openPositions() == null ? 0 : d.openPositions().size();
        return new PortfolioDtos.StrategyPnl(StrategyIds.PKJ_025, name(StrategyIds.PKJ_025), "1D",
                selection.isActive(StrategyIds.PKJ_025), "strategy_position (simulator)", open, p.closedTrades(),
                p.wins(), p.losses(), p.closedTrades() == 0 ? null : p.winRatePct(), p.profitFactor(), "USD",
                p.realizedPnl(), p.unrealizedPnl(), round2(p.realizedPnl() + p.unrealizedPnl()), null, p.equity(),
                p.initialEquity(), p.returnPct(), true,
                "Simulator account, initial equity " + p.initialEquity() + ". Same figures as the PKJ-025 dashboard.",
                new PortfolioDtos.DollarCoverage(p.closedTrades(), p.closedTrades(), 0,
                        p.closedTrades() == 0 ? null : 100.0, p.realizedPnl(), null,
                        "All simulator trades carry dollar P&L."));
    }

    // ------------------------------------------------------------------ helpers

    private String name(String id) {
        return registry.find(id).map(s -> s.descriptor().name()).orElse(id);
    }

    private String timeframe(String id) {
        return registry.find(id).map(s -> s.descriptor().timeframe()).orElse("");
    }

    private static Double d(BigDecimal v) {
        return v == null ? null : v.doubleValue();
    }

    static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    static String upper(String s) {
        return s == null ? "" : s.toUpperCase(Locale.ROOT);
    }
}