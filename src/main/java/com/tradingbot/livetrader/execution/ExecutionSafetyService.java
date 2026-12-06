package com.tradingbot.livetrader.execution;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.dataintegrity.ExecutionSafetyIntegrator;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.paper.ExecutionControlService;
import com.tradingbot.paper.OrderLifecycleStatus;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.paper.PaperExecutionStatus;
import com.tradingbot.paper.PaperOrderPlacementService;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Phase 188 — execution safety gates + kill switch.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutionSafetyService {

    private final LiveTraderRuntimeState runtimeState;
    private final IBKRClientService ibkrClientService;
    /** Lazy resolve — breaks cycle with {@link PaperExecutionResearchService}. */
    private final ObjectProvider<PaperExecutionResearchService> paperResearchServiceProvider;
    private final PaperExecutionRecordRepository paperRepository;
    private final ExecutionSafetyIntegrator dataIntegrityIntegrator;
    private final PaperExecutionProperties paperExecutionProperties;
    private final ExecutionControlService executionControl;
    private final PaperOrderPlacementService orderPlacementService;

    @Value("${live-trader.safety.max-daily-loss-r:3.0}")
    private double maxDailyLossR;

    @Value("${live-trader.safety.max-consecutive-losses:4}")
    private int maxConsecutiveLosses;

    @Value("${live-trader.safety.max-open-positions:3}")
    private int maxOpenPositions;

    @Value("${live-trader.safety.max-probes-per-hour:12}")
    private int maxProbesPerHour;

    private final AtomicInteger consecutiveLosses = new AtomicInteger(0);
    private final AtomicInteger probesThisHour = new AtomicInteger(0);
    private final AtomicReference<Instant> hourWindowStart = new AtomicReference<>(Instant.now());
    private final AtomicReference<LocalDate> lossDay = new AtomicReference<>(LocalDate.now(ZoneId.of("America/New_York")));
    private volatile double dailyRealizedR;

    public SafetyCheckResult checkAutoEntry() {
        if (runtimeState.isKillSwitchActive()) {
            return SafetyCheckResult.blocked("Kill switch active");
        }
        boolean simulatedOnly = paperExecutionProperties.isSimulatedFillsOnly()
                && paperExecutionProperties.isResearchEnabled();
        if (!simulatedOnly) {
            if (!ibkrClientService.isConnected()) {
                return SafetyCheckResult.blocked("IBKR disconnected");
            }
            if (!ibkrClientService.isReadyForOrders()) {
                return SafetyCheckResult.blocked("IBKR not ready");
            }
        }
        PaperExecutionResearchService paperResearch = paperResearchServiceProvider.getIfAvailable();
        if (paperResearch != null && paperResearch.activeRecords().size() >= maxOpenPositions) {
            return SafetyCheckResult.blocked("Max open positions (" + maxOpenPositions + ")");
        }
        rollLossDay();
        if (dailyRealizedR <= -maxDailyLossR) {
            return SafetyCheckResult.blocked("Daily max loss reached");
        }
        if (consecutiveLosses.get() >= maxConsecutiveLosses) {
            return SafetyCheckResult.blocked("Max consecutive losses");
        }
        rollProbeHour();
        if (probesThisHour.get() >= maxProbesPerHour) {
            return SafetyCheckResult.blocked("Probe rate limit");
        }
        var dataBlock = dataIntegrityIntegrator.blockReason();
        if (dataBlock.isPresent() && !simulatedOnly) {
            return SafetyCheckResult.blocked(dataBlock.get());
        }
        return SafetyCheckResult.ok();
    }

    public void recordProbeAttempt() {
        rollProbeHour();
        probesThisHour.incrementAndGet();
    }

    public void recordClosedTrade(BigDecimal realizedR) {
        rollLossDay();
        if (realizedR != null) {
            dailyRealizedR += realizedR.doubleValue();
            if (realizedR.doubleValue() < 0) {
                consecutiveLosses.incrementAndGet();
            } else {
                consecutiveLosses.set(0);
            }
        }
    }

    public LiveTraderDtos.KillSwitchResultDto activateKillSwitch() {
        log.warn("KILL SWITCH activated — halting scanner and execution");
        Set<Integer> trackedOrderIds = executionControl.engageKillSwitch();
        int cancelRequested = 0;
        int cancelFailed = 0;
        try {
            for (Integer orderId : trackedOrderIds) {
                if (orderId == null) {
                    continue;
                }
                PaperOrderPlacementService.PlacementResult result = orderPlacementService.cancelOrder(orderId);
                if (result.success()) {
                    cancelRequested++;
                } else {
                    cancelFailed++;
                }
            }
            for (PaperExecutionRecord record : workingOrders(List.of(
                    PaperExecutionStatus.SUBMITTED,
                    PaperExecutionStatus.PARTIALLY_FILLED))) {
                Integer orderId = record.getIbkrOrderId();
                if (orderId == null) {
                    continue;
                }
                PaperOrderPlacementService.PlacementResult result = orderPlacementService.cancelOrder(orderId);
                if (result.success()) {
                    cancelRequested++;
                } else {
                    cancelFailed++;
                }
            }
            for (PaperExecutionRecord record : workingOrders(List.of(
                    PaperExecutionStatus.FILLED,
                    PaperExecutionStatus.OPEN))) {
                if (!exitCancelable(record)) {
                    continue;
                }
                PaperOrderPlacementService.PlacementResult result =
                        orderPlacementService.cancelOrder(record.getExitIbkrOrderId());
                if (result.success()) {
                    cancelRequested++;
                } else {
                    cancelFailed++;
                }
            }
        } catch (Exception e) {
            log.error("Kill switch cancel error: {}", e.getMessage());
            cancelFailed++;
        }
        String message = "Kill switch on. Cancel requested for " + cancelRequested
                + " working orders this app submitted. Filled orders are not reversed. New orders are blocked.";
        if (cancelFailed > 0) {
            message += " " + cancelFailed + " cancel requests could not be sent.";
        }
        return new LiveTraderDtos.KillSwitchResultDto(true, cancelRequested, message);
    }

    public LiveTraderDtos.KillSwitchResultDto resetKillSwitch() {
        executionControl.releaseKillSwitch();
        return new LiveTraderDtos.KillSwitchResultDto(
                false, 0, "Kill switch cleared. Execution stays off until an explicit enable.");
    }

    private List<PaperExecutionRecord> workingOrders(List<PaperExecutionStatus> statuses) {
        List<PaperExecutionRecord> records = paperRepository.findByStatusInOrderBySubmittedAtDesc(statuses);
        return records == null ? List.of() : records;
    }

    private static boolean exitCancelable(PaperExecutionRecord record) {
        if (record.getExitIbkrOrderId() == null) {
            return false;
        }
        String status = record.getExitOrderStatus();
        return status == null
                || OrderLifecycleStatus.SUBMITTED.name().equals(status)
                || OrderLifecycleStatus.PENDING.name().equals(status)
                || OrderLifecycleStatus.PARTIAL_FILL.name().equals(status);
    }

    private void rollLossDay() {
        LocalDate today = LocalDate.now(ZoneId.of("America/New_York"));
        if (!today.equals(lossDay.get())) {
            lossDay.set(today);
            dailyRealizedR = 0;
            consecutiveLosses.set(0);
        }
    }

    private void rollProbeHour() {
        Instant start = hourWindowStart.get();
        if (Instant.now().isAfter(start.plusSeconds(3600))) {
            hourWindowStart.set(Instant.now());
            probesThisHour.set(0);
        }
    }

    public record SafetyCheckResult(boolean allowed, String reason) {
        static SafetyCheckResult ok() {
            return new SafetyCheckResult(true, null);
        }

        static SafetyCheckResult blocked(String reason) {
            return new SafetyCheckResult(false, reason);
        }
    }
}
