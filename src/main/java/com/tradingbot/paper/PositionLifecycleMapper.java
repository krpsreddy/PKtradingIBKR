package com.tradingbot.paper;

import com.tradingbot.models.PaperExecutionRecord;

/** Phase 234 — maps persisted records to execution source + order lifecycle. */
public final class PositionLifecycleMapper {

    private PositionLifecycleMapper() {
    }

    public static ExecutionSource resolveExecutionSource(PaperExecutionRecord record) {
        if (record == null) {
            return ExecutionSource.SIMULATED;
        }
        if (Boolean.TRUE.equals(record.getSimulatedFill())) {
            return ExecutionSource.SIMULATED;
        }
        if (record.getOrderType() != null && record.getOrderType().startsWith("SIM")) {
            return ExecutionSource.SIMULATED;
        }
        if (record.getExecutionMode() != null && record.getExecutionMode().isLiveFamily()) {
            if (record.getIbkrOrderId() != null) {
                return ExecutionSource.IBKR_LIVE;
            }
            return ExecutionSource.SIMULATED;
        }
        if (record.getIbkrOrderId() != null) {
            return ExecutionSource.IBKR_PAPER;
        }
        if (record.getStatus() == PaperExecutionStatus.OPEN
                || record.getStatus() == PaperExecutionStatus.FILLED) {
            return ExecutionSource.SIMULATED;
        }
        return ExecutionSource.SIMULATED;
    }

    public static OrderLifecycleStatus resolveOrderStatus(PaperExecutionRecord record) {
        if (record == null || record.getStatus() == null) {
            return OrderLifecycleStatus.NEW;
        }
        return switch (record.getStatus()) {
            case PENDING -> OrderLifecycleStatus.PENDING;
            case SUBMITTED -> record.getFillPrice() != null
                    ? OrderLifecycleStatus.FILLED
                    : OrderLifecycleStatus.SUBMITTED;
            case PARTIALLY_FILLED -> OrderLifecycleStatus.PARTIAL_FILL;
            case FILLED, OPEN -> OrderLifecycleStatus.FILLED;
            case REJECTED, BLOCKED -> OrderLifecycleStatus.REJECTED;
            case CLOSED -> record.getFillPrice() != null
                    ? OrderLifecycleStatus.FILLED
                    : OrderLifecycleStatus.CANCELLED;
        };
    }

    public static String formatBrokerOrderId(PaperExecutionRecord record) {
        if (record == null || record.getIbkrOrderId() == null) {
            return null;
        }
        return String.valueOf(record.getIbkrOrderId());
    }

    public static OrderLifecycleStatus resolveExitOrderStatus(PaperExecutionRecord record) {
        if (record == null || record.getExitIbkrOrderId() == null) {
            return null;
        }
        String raw = record.getExitOrderStatus();
        if (raw == null || raw.isBlank()) {
            return OrderLifecycleStatus.PENDING;
        }
        return switch (raw.toUpperCase(java.util.Locale.ROOT)) {
            case "PENDING" -> OrderLifecycleStatus.PENDING;
            case "SUBMITTED" -> OrderLifecycleStatus.SUBMITTED;
            case "PARTIAL", "PARTIAL_FILL" -> OrderLifecycleStatus.PARTIAL_FILL;
            case "FILLED" -> OrderLifecycleStatus.FILLED;
            case "CANCELLED", "CANCELED" -> OrderLifecycleStatus.CANCELLED;
            case "REJECTED" -> OrderLifecycleStatus.REJECTED;
            default -> OrderLifecycleStatus.SUBMITTED;
        };
    }

    public static String formatBrokerPermId(PaperExecutionRecord record) {
        if (record == null || record.getIbkrPermId() == null) {
            return null;
        }
        return String.valueOf(record.getIbkrPermId());
    }
}
