package com.tradingbot.paper;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.quotes.LiveQuoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Phase 233 — live price + PnL enrichment for open positions (fill-based). */
@Service
@RequiredArgsConstructor
public class ActivePositionViewService {

    private final LiveQuoteService liveQuoteService;
    private final IBKRClientService ibkrClientService;

    public PaperExecutionDtos.PaperExecutionRecordDto enrich(PaperExecutionRecord record) {
        PaperExecutionDtos.PaperExecutionRecordDto base = PaperExecutionDtos.toDto(record);
        BigDecimal fill = ExecutionEntryAlertService.effectiveFill(record);
        BigDecimal limit = record.getLimitEntryPrice() != null
                ? record.getLimitEntryPrice()
                : record.getEntryPrice();
        BigDecimal displayEntry = fill != null ? fill : limit;

        String entrySource = fill != null ? "FILL" : (limit != null ? "LIMIT" : "UNKNOWN");

        ExecutionSource executionSource = PositionLifecycleMapper.resolveExecutionSource(record);
        OrderLifecycleStatus orderStatus = PositionLifecycleMapper.resolveOrderStatus(record);
        OrderLifecycleStatus exitOrderLifecycle = PositionLifecycleMapper.resolveExitOrderStatus(record);

        Instant entryTs = record.getFilledAt() != null ? record.getFilledAt() : record.getSubmittedAt();
        int daysOpen = entryTs != null
                ? (int) ChronoUnit.DAYS.between(entryTs.atZone(ZoneId.of("America/New_York")).toLocalDate(),
                Instant.now().atZone(ZoneId.of("America/New_York")).toLocalDate())
                : 0;

        BigDecimal current = resolveCurrentPrice(record.getSymbol());
        BigDecimal unrealizedPnL = null;
        BigDecimal unrealizedPnLPercent = null;
        int qty = record.getQuantity() > 0 ? record.getQuantity() : 1;

        if (current != null && displayEntry != null && displayEntry.compareTo(BigDecimal.ZERO) > 0) {
            unrealizedPnL = current.subtract(displayEntry)
                    .multiply(BigDecimal.valueOf(qty))
                    .setScale(2, RoundingMode.HALF_UP);
            unrealizedPnLPercent = current.subtract(displayEntry)
                    .divide(displayEntry, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        return PaperExecutionDtos.PaperExecutionRecordDto.builder()
                .id(base.getId())
                .symbol(base.getSymbol())
                .regime(base.getRegime())
                .executionMode(base.getExecutionMode())
                .status(base.getStatus())
                .planSource(base.getPlanSource())
                .entryPrice(displayEntry)
                .fillPrice(fill)
                .slippage(base.getSlippage())
                .quantity(base.getQuantity())
                .ibkrOrderId(base.getIbkrOrderId())
                .orderType(base.getOrderType())
                .submittedAt(base.getSubmittedAt())
                .filledAt(base.getFilledAt())
                .closedAt(base.getClosedAt())
                .entryLatencyMs(base.getEntryLatencyMs())
                .mfeR(base.getMfeR())
                .maeR(base.getMaeR())
                .realizedR(base.getRealizedR())
                .continuationSurvival(base.getContinuationSurvival())
                .persistenceDurationSec(base.getPersistenceDurationSec())
                .secondLegCaptured(base.getSecondLegCaptured())
                .postExitContinuationR(base.getPostExitContinuationR())
                .exitQualityNote(base.getExitQualityNote())
                .convictionScore(base.getConvictionScore())
                .dominanceScore(base.getDominanceScore())
                .executionQuality(base.getExecutionQuality())
                .blockedReason(base.getBlockedReason())
                .exitSuggestion(base.getExitSuggestion())
                .updatedAt(base.getUpdatedAt())
                .currentPrice(current)
                .unrealizedPnL(unrealizedPnL)
                .unrealizedPnLPercent(unrealizedPnLPercent)
                .daysOpen(daysOpen)
                .entryTimestamp(entryTs)
                .entryPriceSource(entrySource)
                .limitEntryPrice(limit)
                .executionSource(executionSource)
                .orderStatus(orderStatus)
                .brokerOrderId(PositionLifecycleMapper.formatBrokerOrderId(record))
                .brokerPermId(PositionLifecycleMapper.formatBrokerPermId(record))
                .submittedTime(record.getSubmittedAt())
                .filledTime(record.getFilledAt())
                .limitPrice(limit)
                .simulatedFill(record.getSimulatedFill())
                .createdAt(record.getCreatedAt())
                .exitIbkrOrderId(record.getExitIbkrOrderId())
                .exitOrderStatus(record.getExitOrderStatus())
                .exitOrderType(record.getExitOrderType())
                .exitLimitPrice(record.getExitLimitPrice())
                .exitOrderLifecycle(exitOrderLifecycle)
                .exitSubmittedAt(record.getExitSubmittedAt())
                .build();
    }

    public List<PaperExecutionDtos.PaperExecutionRecordDto> enrichActive(List<PaperExecutionRecord> records) {
        return records.stream().map(this::enrich).toList();
    }

    private BigDecimal resolveCurrentPrice(String symbol) {
        if (symbol == null) {
            return null;
        }
        Double tick = ibkrClientService.getLastPrice(symbol);
        if (tick != null && tick > 0) {
            return BigDecimal.valueOf(tick).setScale(2, RoundingMode.HALF_UP);
        }
        var quotes = liveQuoteService.getQuotes(List.of(symbol));
        var dto = quotes.get(symbol.toUpperCase());
        if (dto != null && dto.price() > 0) {
            return BigDecimal.valueOf(dto.price()).setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }
}
