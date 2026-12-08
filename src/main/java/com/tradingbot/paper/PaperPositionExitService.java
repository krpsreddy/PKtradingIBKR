package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

/** Phase 239 — manual IBKR paper exits (market / limit / cancel). */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaperPositionExitService {

    private final PaperExecutionRecordRepository repository;
    private final PaperOrderPlacementService orderPlacementService;
    private final PaperExecutionResearchService researchService;
    private final PaperExecutionPolicyService policyService;
    private final ManualExitCooldownService cooldownService;
    private final ExecutionExitAlertService exitAlertService;
    private final PaperExecutionProperties properties;

    @Transactional
    public PaperExecutionRecord exitMarket(Long positionId) {
        PaperExecutionRecord record = requireOpenIbkrPosition(positionId);
        assertNoPendingExit(record);
        int qty = remainingQty(record);
        PaperOrderPlacementService.PlacementResult result = orderPlacementService.placeMarketSell(record, qty);
        if (!result.success()) {
            throw new IllegalStateException(result.error());
        }
        record.setExitIbkrOrderId(result.orderId());
        record.setExitOrderType("MKT");
        record.setExitOrderStatus(OrderLifecycleStatus.SUBMITTED.name());
        record.setExitLimitPrice(null);
        record.setExitSubmittedAt(Instant.now());
        repository.save(record);
        exitAlertService.onExitOrderSubmitted(record, "MKT", null);
        log.info("Exit market submitted positionId={} orderId={}", positionId, result.orderId());
        return record;
    }

    @Transactional
    public PaperExecutionRecord exitLimit(Long positionId, BigDecimal limitPrice) {
        PaperExecutionRecord record = requireOpenIbkrPosition(positionId);
        assertNoPendingExit(record);
        if (limitPrice == null || limitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("limitPrice required");
        }
        int qty = remainingQty(record);
        PaperOrderPlacementService.PlacementResult result =
                orderPlacementService.placeLimitSell(record, qty, limitPrice);
        if (!result.success()) {
            throw new IllegalStateException(result.error());
        }
        record.setExitIbkrOrderId(result.orderId());
        record.setExitOrderType("LMT");
        record.setExitOrderStatus(OrderLifecycleStatus.SUBMITTED.name());
        record.setExitLimitPrice(limitPrice);
        record.setExitSubmittedAt(Instant.now());
        repository.save(record);
        exitAlertService.onExitOrderSubmitted(record, "LMT", limitPrice);
        log.info("Exit limit submitted positionId={} orderId={} limit={}", positionId, result.orderId(), limitPrice);
        return record;
    }

    @Transactional
    public PaperExecutionRecord cancelExitOrder(Long positionId) {
        PaperExecutionRecord record = repository.findById(positionId)
                .orElseThrow(() -> new IllegalArgumentException("Position not found: " + positionId));
        if (record.getExitIbkrOrderId() == null) {
            throw new IllegalStateException("No pending exit order");
        }
        String status = record.getExitOrderStatus();
        if (status != null && (OrderLifecycleStatus.FILLED.name().equals(status)
                || OrderLifecycleStatus.CANCELLED.name().equals(status))) {
            throw new IllegalStateException("Exit order not cancellable: " + status);
        }
        orderPlacementService.cancelOrder(record.getExitIbkrOrderId());
        record.setExitOrderStatus(OrderLifecycleStatus.CANCELLED.name());
        return repository.save(record);
    }

    @Transactional
    public void onExitOrderStatus(int orderId, String ibkrStatus) {
        repository.findByExitIbkrOrderId(orderId).ifPresent(record -> {
            String mapped = mapIbkrStatus(ibkrStatus);
            if (mapped != null) {
                record.setExitOrderStatus(mapped);
                repository.save(record);
            }
        });
    }

    @Transactional
    public void onExitOrderFilled(int orderId, double avgFillPrice) {
        repository.findByExitIbkrOrderId(orderId).ifPresent(record -> {
            BigDecimal exit = BigDecimal.valueOf(avgFillPrice);
            record.setExitOrderStatus(OrderLifecycleStatus.FILLED.name());
            repository.save(record);
            cooldownService.recordManualExit(record.getSymbol());
            PaperExecutionRecord closed = researchService.markClose(record.getId(), exit, IntradayDollarPnl.SOURCE_BROKER_FILL);
            closed.setExitQualityNote("IBKR_EXIT_FILL");
            repository.save(closed);
            exitAlertService.onPositionClosed(closed, exit);
            log.info("Exit filled positionId={} orderId={} price={}", record.getId(), orderId, avgFillPrice);
        });
    }

    private PaperExecutionRecord requireOpenIbkrPosition(Long id) {
        PaperExecutionRecord record = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Position not found: " + id));
        if (record.getStatus() != PaperExecutionStatus.OPEN && record.getStatus() != PaperExecutionStatus.FILLED) {
            throw new IllegalStateException("Position not open: " + record.getStatus());
        }
        if (!policyService.isEligibleOpenPosition(record)) {
            throw new IllegalStateException(policyService.rejectSimulatedCreationReason());
        }
        if (record.getIbkrOrderId() == null && !Boolean.FALSE.equals(record.getSimulatedFill())) {
            throw new IllegalStateException("Position has no IBKR entry order — cannot exit via broker");
        }
        return record;
    }

    private void assertNoPendingExit(PaperExecutionRecord record) {
        if (record.getExitIbkrOrderId() == null) {
            return;
        }
        String status = record.getExitOrderStatus();
        if (status == null || OrderLifecycleStatus.SUBMITTED.name().equals(status)
                || OrderLifecycleStatus.PENDING.name().equals(status)
                || OrderLifecycleStatus.PARTIAL_FILL.name().equals(status)) {
            throw new IllegalStateException("Exit order already pending (orderId=" + record.getExitIbkrOrderId() + ")");
        }
    }

    private int remainingQty(PaperExecutionRecord record) {
        int qty = record.getQuantity() > 0 ? record.getQuantity() : properties.getFixedQuantity();
        return Math.max(1, qty);
    }

    private static String mapIbkrStatus(String status) {
        if (status == null) {
            return null;
        }
        return switch (status.toUpperCase(java.util.Locale.ROOT)) {
            case "PENDINGSUBMIT", "PRESUBMITTED" -> OrderLifecycleStatus.PENDING.name();
            case "SUBMITTED" -> OrderLifecycleStatus.SUBMITTED.name();
            case "PARTIALLYFILLED" -> OrderLifecycleStatus.PARTIAL_FILL.name();
            case "FILLED" -> OrderLifecycleStatus.FILLED.name();
            case "CANCELLED", "APICANCELLED", "INACTIVE" -> OrderLifecycleStatus.CANCELLED.name();
            case "REJECTED" -> OrderLifecycleStatus.REJECTED.name();
            default -> OrderLifecycleStatus.SUBMITTED.name();
        };
    }
}
