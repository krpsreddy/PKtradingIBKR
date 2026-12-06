package com.tradingbot.paper;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.quotes.LiveQuoteDtos;
import com.tradingbot.quotes.LiveQuoteService;
import com.tradingbot.quotes.QuotePriceSelection;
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

        Mark mark = resolveMark(record.getSymbol());
        BigDecimal current = mark.price();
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
                .markSource(mark.source())
                .markAsOfEpochMs(mark.asOfEpochMs())
                .markFreshness(mark.freshness())
                .build();
    }

    public List<PaperExecutionDtos.PaperExecutionRecordDto> enrichActive(List<PaperExecutionRecord> records) {
        return records.stream().map(this::enrich).toList();
    }

    private Mark resolveMark(String symbol) {
        if (symbol == null) {
            return Mark.unavailable();
        }
        Double last = ibkrClientService.getLastPrice(symbol);
        if (last != null && last > 0) {
            QuotePriceSelection.Selection selected = QuotePriceSelection.select(
                    last,
                    ibkrClientService.getLastTickEpochMs(symbol),
                    null,
                    ibkrClientService.isConnectedAndStreaming(),
                    System.currentTimeMillis());
            return Mark.fromSelection(selected);
        }
        LiveQuoteDtos.QuoteDto dto = liveQuoteService.getQuotes(List.of(symbol)).get(symbol.toUpperCase());
        if (dto == null || dto.price() <= 0) {
            return Mark.unavailable();
        }
        Long asOf = dto.timestamp() > 0 ? dto.timestamp() * 1000L : null;
        String freshness = QuotePriceSelection.IBKR_LAST.equals(dto.priceSource())
                ? (dto.stale() ? "STALE" : "LIVE")
                : "CANDLE_CLOSE";
        String source = dto.priceSource() != null ? dto.priceSource() : "UNAVAILABLE";
        return new Mark(
                BigDecimal.valueOf(dto.price()).setScale(2, RoundingMode.HALF_UP),
                source,
                asOf,
                freshness);
    }

    private record Mark(BigDecimal price, String source, Long asOfEpochMs, String freshness) {
        static Mark unavailable() {
            return new Mark(null, "UNAVAILABLE", null, "UNAVAILABLE");
        }

        static Mark fromSelection(QuotePriceSelection.Selection selected) {
            if (selected == null) {
                return unavailable();
            }
            String freshness = QuotePriceSelection.IBKR_LAST.equals(selected.priceSource())
                    ? (selected.stale() ? "STALE" : "LIVE")
                    : "CANDLE_CLOSE";
            Long asOf = selected.tickEpochMs() != null && selected.tickEpochMs() > 0
                    ? selected.tickEpochMs()
                    : null;
            return new Mark(
                    BigDecimal.valueOf(selected.price()).setScale(2, RoundingMode.HALF_UP),
                    selected.priceSource(),
                    asOf,
                    freshness);
        }
    }
}
