package com.tradingbot.mobile;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.ibkr.stream.DynamicLiveStreamOrchestrator;
import com.tradingbot.intelligence.situational.MarketHeartbeatService;
import com.tradingbot.livetrader.LiveTraderAutoExecutionHook;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderOperationalService;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.livetrader.LiveTraderSnapshotService;
import com.tradingbot.livetrader.readiness.ExecutionReadinessService;
import com.tradingbot.system.readiness.TradingReadinessDtos;
import com.tradingbot.system.readiness.TradingReadinessService;
import com.tradingbot.paper.PaperExecutionAnalyticsService;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.paper.ActivePositionViewService;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.scanner.audit.ScannerAuditDtos;
import com.tradingbot.scanner.audit.ScannerMissedOpportunityAuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * Phase 231 — backend producer: publishes mobile dashboard every 5s from in-memory state.
 * Never calls {@link com.tradingbot.intelligence.live.LiveScannerService#refresh()}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MobileDashboardPublisher {

    private static final int LIVE_SCAN_LIMIT = 8;

    private final LiveTraderSnapshotService snapshotService;
    private final LiveTraderRuntimeState runtimeState;
    private final LiveTraderOperationalService operationalService;
    private final LiveTraderAutoExecutionHook autoExecutionHook;
    private final PaperExecutionResearchService paperExecutionResearchService;
    private final PaperExecutionAnalyticsService paperAnalyticsService;
    private final MarketHeartbeatService marketHeartbeatService;
    private final DynamicLiveStreamOrchestrator streamOrchestrator;
    private final ExecutionReadinessService executionReadinessService;
    private final TradingReadinessService tradingReadinessService;
    private final ActivePositionViewService activePositionViewService;
    private final ScannerMissedOpportunityAuditService scannerAuditService;

    private final AtomicReference<MobileDashboardDtos.MobileDashboardDto> cache =
            new AtomicReference<>(empty());

    @EventListener(ApplicationReadyEvent.class)
    public void warmOnStartup() {
        publishInternal();
    }

    @Scheduled(fixedRate = 5000, initialDelay = 8000)
    public void publish() {
        publishInternal();
    }

    private void publishInternal() {
        List<LiveTraderDtos.MissedOpportunityMobileDto> missed;
        try {
            missed = buildMissedOpportunities();
        } catch (Exception ex) {
            log.warn("Missed opportunities unavailable: {}", ex.getMessage());
            missed = List.of();
        }
        // Keep last good scanner snapshot visible while slow DB/readiness work runs (never blank tier1).
        try {
            LiveTraderDtos.Tier1SnapshotDto tier1 = snapshotService.tier1FromCache();
            PaperExecutionMode mode = runtimeState.getExecutionMode();
            if (runtimeState.isAutoExecutionEnabled() && mode == PaperExecutionMode.PAPER_RESEARCH) {
                autoExecutionHook.maybeExecute(tier1);
            }

            var activeEntities = safeActiveEntities();
            var active = safeEnrichActive(activeEntities);
            PaperExecutionDtos.ExecutionAnalyticsDto analytics = safeAnalytics();
            LiveTraderDtos.CurrentPositionSlotDto slot = buildCurrentSlot(activeEntities, active);

            cache.set(new MobileDashboardDtos.MobileDashboardDto(
                    System.currentTimeMillis(),
                    runtimeState.snapshot(),
                    tier1,
                    snapshotService.liveScanTier1FromCache(LIVE_SCAN_LIMIT),
                    active,
                    snapshotService.buildPnlForViewer(active, analytics),
                    operationalService.monitorFromCache(),
                    marketHeartbeatService.heartbeat(),
                    snapshotService.buildPaperStatusForViewer(mode),
                    snapshotService.buildAdvisoriesForViewer(tier1),
                    snapshotService.topBearishForViewer(tier1),
                    streamOrchestrator.snapshot(),
                    analytics,
                    safeExecutionReadiness(),
                    slot,
                    missed,
                    safeTradingReadiness()
            ));
        } catch (Exception ex) {
            log.warn("Mobile dashboard publish degraded (missed={}): {}", missed.size(), ex.getMessage());
            try {
                cache.set(degradedCache(missed));
            } catch (Exception degradedEx) {
                log.warn("Degraded mobile dashboard cache failed: {}", degradedEx.getMessage());
                cache.set(fastCache(missed));
            }
        }
    }

    /** Lightweight fallback when full publish has not run yet (still includes live scanner cache). */
    private MobileDashboardDtos.MobileDashboardDto scannerOnlyCache(
            List<LiveTraderDtos.MissedOpportunityMobileDto> missed
    ) {
        LiveTraderDtos.Tier1SnapshotDto tier1;
        LiveTraderDtos.Tier1SnapshotDto liveScan;
        try {
            tier1 = snapshotService.tier1FromCache();
            liveScan = snapshotService.liveScanTier1FromCache(LIVE_SCAN_LIMIT);
        } catch (Exception ex) {
            tier1 = new LiveTraderDtos.Tier1SnapshotDto(null, List.of(), List.of(), System.currentTimeMillis(), 0);
            liveScan = tier1;
        }
        return new MobileDashboardDtos.MobileDashboardDto(
                System.currentTimeMillis(),
                runtimeState.snapshot(),
                tier1,
                liveScan,
                List.of(),
                new LiveTraderDtos.PnlSummaryDto(
                        java.math.BigDecimal.ZERO,
                        java.math.BigDecimal.ZERO,
                        0, 0,
                        java.math.BigDecimal.ZERO,
                        0),
                operationalService.monitorFromCache(),
                null,
                PaperExecutionDtos.ExecutionStatusDto.builder().mode(runtimeState.getExecutionMode()).build(),
                List.of(),
                List.of(),
                streamOrchestrator.snapshot(),
                null,
                emptyReadiness(),
                null,
                missed,
                safeTradingReadiness()
        );
    }

    private List<com.tradingbot.models.PaperExecutionRecord> safeActiveEntities() {
        try {
            return paperExecutionResearchService.activeRecords();
        } catch (Exception ex) {
            log.warn("Active positions unavailable: {}", ex.getMessage());
            return List.of();
        }
    }

    private PaperExecutionDtos.ExecutionAnalyticsDto safeAnalytics() {
        try {
            return paperAnalyticsService.buildAnalytics();
        } catch (Exception ex) {
            log.warn("Paper analytics unavailable: {}", ex.getMessage());
            return null;
        }
    }

    private List<PaperExecutionDtos.PaperExecutionRecordDto> safeEnrichActive(
            List<com.tradingbot.models.PaperExecutionRecord> entities
    ) {
        try {
            return activePositionViewService.enrichActive(entities);
        } catch (Exception ex) {
            log.warn("Active position enrich unavailable: {}", ex.getMessage());
            return entities.stream().map(PaperExecutionDtos::toDto).toList();
        }
    }

    private MobileDashboardDtos.MobileDashboardDto fastCache(
            List<LiveTraderDtos.MissedOpportunityMobileDto> missed
    ) {
        LiveTraderDtos.Tier1SnapshotDto tier1 =
                new LiveTraderDtos.Tier1SnapshotDto(null, List.of(), List.of(), System.currentTimeMillis(), 0);
        return new MobileDashboardDtos.MobileDashboardDto(
                System.currentTimeMillis(),
                runtimeState.snapshot(),
                tier1,
                tier1,
                List.of(),
                new LiveTraderDtos.PnlSummaryDto(
                        java.math.BigDecimal.ZERO,
                        java.math.BigDecimal.ZERO,
                        0, 0,
                        java.math.BigDecimal.ZERO,
                        0),
                new LiveTraderDtos.OperationalMonitorDto(
                        false, false, false, "OFFLINE",
                        false, false, false, 0, 0, 0, 0,
                        "OFF", null, "UNKNOWN", 0, false,
                        List.of(), List.of()),
                null,
                PaperExecutionDtos.ExecutionStatusDto.builder().mode(runtimeState.getExecutionMode()).build(),
                List.of(),
                List.of(),
                null,
                null,
                emptyReadiness(),
                null,
                missed,
                emptyTradingReadiness()
        );
    }

    private MobileDashboardDtos.MobileDashboardDto degradedCache(
            List<LiveTraderDtos.MissedOpportunityMobileDto> missed
    ) {
        LiveTraderDtos.Tier1SnapshotDto tier1;
        try {
            tier1 = snapshotService.tier1FromCache();
        } catch (Exception ex) {
            tier1 = new LiveTraderDtos.Tier1SnapshotDto(null, List.of(), List.of(), System.currentTimeMillis(), 0);
        }
        return new MobileDashboardDtos.MobileDashboardDto(
                System.currentTimeMillis(),
                runtimeState.snapshot(),
                tier1,
                tier1,
                List.of(),
                snapshotService.buildPnlForViewer(List.of(), null),
                operationalService.monitorFromCache(),
                marketHeartbeatService.heartbeat(),
                PaperExecutionDtos.ExecutionStatusDto.builder().mode(runtimeState.getExecutionMode()).build(),
                List.of(),
                List.of(),
                streamOrchestrator.snapshot(),
                null,
                emptyReadiness(),
                null,
                missed,
                safeTradingReadiness()
        );
    }

    private LiveTraderDtos.ExecutionReadinessSnapshot safeExecutionReadiness() {
        try {
            return CompletableFuture.supplyAsync(executionReadinessService::evaluate)
                    .get(5, TimeUnit.SECONDS);
        } catch (TimeoutException ex) {
            log.warn("Execution readiness timed out after 5s");
            return emptyReadiness();
        } catch (Exception ex) {
            log.warn("Execution readiness unavailable: {}", ex.getMessage());
            return emptyReadiness();
        }
    }

    /** Never blocks HTTP — returns last publish or a lightweight stub while producer catches up. */
    public MobileDashboardDtos.MobileDashboardDto current() {
        MobileDashboardDtos.MobileDashboardDto dto = cache.get();
        if (dto != null && dto.generatedAt() > 0) {
            return dto;
        }
        CompletableFuture.runAsync(this::publishInternal);
        return fastCache(List.of());
    }

    private static MobileDashboardDtos.MobileDashboardDto empty() {
        LiveTraderDtos.Tier1SnapshotDto emptyTier1 =
                new LiveTraderDtos.Tier1SnapshotDto(null, java.util.List.of(), java.util.List.of(), 0, 0);
        return new MobileDashboardDtos.MobileDashboardDto(
                0,
                new LiveTraderDtos.RuntimeControlsDto(
                        false, false, false,
                        PaperExecutionMode.OFF,
                        com.tradingbot.bearishassist.BearishAssistMode.LONG_ONLY,
                        false, 0, false),
                emptyTier1,
                emptyTier1,
                java.util.List.of(),
                new LiveTraderDtos.PnlSummaryDto(
                        java.math.BigDecimal.ZERO,
                        java.math.BigDecimal.ZERO,
                        0, 0,
                        java.math.BigDecimal.ZERO,
                        0),
                new LiveTraderDtos.OperationalMonitorDto(
                        false, false, false, "OFFLINE",
                        false, false, false, 0, 0, 0, 0,
                        "OFF", null, "UNKNOWN", 0, false,
                        java.util.List.of(), java.util.List.of()),
                null,
                PaperExecutionDtos.ExecutionStatusDto.builder().mode(PaperExecutionMode.OFF).build(),
                java.util.List.of(),
                java.util.List.of(),
                null,
                null,
                emptyReadiness(),
                null,
                java.util.List.of(),
                emptyTradingReadiness()
        );
    }

    private List<LiveTraderDtos.MissedOpportunityMobileDto> buildMissedOpportunities() {
        return scannerAuditService.missedOpportunities(50).stream()
                .map(this::toMissedMobile)
                .collect(Collectors.toList());
    }

    private LiveTraderDtos.MissedOpportunityMobileDto toMissedMobile(ScannerAuditDtos.MissedOpportunityRow row) {
        return new LiveTraderDtos.MissedOpportunityMobileDto(
                row.symbol(),
                row.regime(),
                row.lifecycle(),
                row.scannerScore(),
                row.finalRank(),
                row.scannerRank(),
                row.rejectionReason(),
                row.rejectionReasons()
        );
    }

    private static LiveTraderDtos.CurrentPositionSlotDto buildCurrentSlot(
            java.util.List<com.tradingbot.models.PaperExecutionRecord> entities,
            List<PaperExecutionDtos.PaperExecutionRecordDto> active
    ) {
        if (active == null || active.isEmpty()) {
            return null;
        }
        PaperExecutionDtos.PaperExecutionRecordDto p = active.get(0);
        boolean telegramSent = !entities.isEmpty()
                && Boolean.TRUE.equals(entities.get(0).getTelegramEntryAlertSent());
        long entryMs = p.getEntryTimestamp() != null
                ? p.getEntryTimestamp().toEpochMilli()
                : (p.getSubmittedAt() != null ? p.getSubmittedAt().toEpochMilli() : 0L);
        long submittedMs = p.getSubmittedTime() != null
                ? p.getSubmittedTime().toEpochMilli()
                : (p.getSubmittedAt() != null ? p.getSubmittedAt().toEpochMilli() : 0L);
        long filledMs = p.getFilledTime() != null
                ? p.getFilledTime().toEpochMilli()
                : (p.getFilledAt() != null ? p.getFilledAt().toEpochMilli() : 0L);
        return new LiveTraderDtos.CurrentPositionSlotDto(
                p.getSymbol(),
                p.getRegime(),
                p.getEntryPrice(),
                p.getFillPrice(),
                p.getCurrentPrice(),
                p.getUnrealizedPnL(),
                p.getUnrealizedPnLPercent(),
                p.getDaysOpen(),
                entryMs,
                p.getEntryPriceSource(),
                telegramSent,
                p.getExecutionSource() != null ? p.getExecutionSource().name() : null,
                p.getOrderStatus() != null ? p.getOrderStatus().name() : null,
                p.getBrokerOrderId(),
                p.getBrokerPermId(),
                p.getLimitPrice(),
                submittedMs,
                filledMs
        );
    }

    private TradingReadinessDtos.TradingReadinessSnapshot safeTradingReadiness() {
        try {
            return CompletableFuture.supplyAsync(tradingReadinessService::evaluate)
                    .get(5, TimeUnit.SECONDS);
        } catch (TimeoutException ex) {
            log.warn("Trading readiness timed out after 5s");
            return emptyTradingReadiness();
        } catch (Exception ex) {
            log.warn("Trading readiness unavailable: {}", ex.getMessage());
            return emptyTradingReadiness();
        }
    }

    private static LiveTraderDtos.ExecutionReadinessSnapshot emptyReadiness() {
        return new LiveTraderDtos.ExecutionReadinessSnapshot(
                false, false, false, 0,
                java.util.List.of("PAPER_MODE_DISABLED"),
                java.util.List.of(),
                java.util.List.of(),
                0, 5_000L,
                true
        );
    }

    private static TradingReadinessDtos.TradingReadinessSnapshot emptyTradingReadiness() {
        return new TradingReadinessDtos.TradingReadinessSnapshot(
                false, false, false, false, false, false,
                "UNKNOWN", false, "UNKNOWN", false, false,
                "OFF", 0, 0, 0, 0, 0,
                java.util.List.of("UNAVAILABLE"),
                java.util.List.of(),
                java.time.Instant.now().toString()
        );
    }
}
