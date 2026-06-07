package com.tradingbot.execution;

import com.tradingbot.paper.ExecutionSource;
import com.tradingbot.paper.OrderLifecycleStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** Phase 234 — diagnostic audit for a symbol's active position. */
public final class PositionAuditDtos {

    private PositionAuditDtos() {
    }

    public record PositionAuditDto(
            String symbol,
            Long positionId,
            ExecutionSource executionSource,
            OrderLifecycleStatus orderStatus,
            String brokerOrderId,
            String brokerPermId,
            BigDecimal fillPrice,
            BigDecimal limitPrice,
            String entryPriceSource,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
