package com.tradingbot.mobile;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.api.dto.probabilistic.ProbabilisticExecutionDtos.MarketHeartbeatDto;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.system.readiness.TradingReadinessDtos;

import java.util.List;

/** Phase 231 — cached mobile viewer payload (read-only, no scan side effects). */
public final class MobileDashboardDtos {

    private MobileDashboardDtos() {
    }

    public record MobileDashboardDto(
            long generatedAt,
            LiveTraderDtos.RuntimeControlsDto runtime,
            LiveTraderDtos.Tier1SnapshotDto tier1,
            LiveTraderDtos.Tier1SnapshotDto liveScan,
            List<PaperExecutionDtos.PaperExecutionRecordDto> activePositions,
            LiveTraderDtos.PnlSummaryDto pnl,
            LiveTraderDtos.OperationalMonitorDto integrity,
            MarketHeartbeatDto market,
            PaperExecutionDtos.ExecutionStatusDto paperStatus,
            List<String> advisories,
            List<LiveTraderDtos.BearishOpportunityMobileDto> topBearish,
            LiveTraderDtos.StreamStateDto streamState,
            PaperExecutionDtos.ExecutionAnalyticsDto analytics,
            LiveTraderDtos.ExecutionReadinessSnapshot executionReadiness,
            LiveTraderDtos.CurrentPositionSlotDto currentPositionSlot,
            List<LiveTraderDtos.MissedOpportunityMobileDto> missedOpportunities,
            TradingReadinessDtos.TradingReadinessSnapshot tradingReadiness,
            LiveTraderDtos.PortfolioPopulationDto population
    ) {
    }
}
