package com.tradingbot.execution;

import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.paper.*;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PositionAuditService {

    private final PaperExecutionRecordRepository repository;

    public Optional<PositionAuditDtos.PositionAuditDto> audit(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Optional.empty();
        }
        String sym = symbol.toUpperCase(Locale.ROOT);
        return repository.findTopBySymbolAndStatusInOrderByUpdatedAtDesc(
                        sym,
                        java.util.List.of(
                                PaperExecutionStatus.OPEN,
                                PaperExecutionStatus.FILLED,
                                PaperExecutionStatus.SUBMITTED,
                                PaperExecutionStatus.PARTIALLY_FILLED,
                                PaperExecutionStatus.PENDING
                        ))
                .map(this::toAudit);
    }

    private PositionAuditDtos.PositionAuditDto toAudit(PaperExecutionRecord r) {
        BigDecimal fill = ExecutionEntryAlertService.effectiveFill(r);
        String entrySource = fill != null ? "FILL" : (r.getLimitEntryPrice() != null ? "LIMIT" : "UNKNOWN");
        return new PositionAuditDtos.PositionAuditDto(
                r.getSymbol(),
                r.getId(),
                PositionLifecycleMapper.resolveExecutionSource(r),
                PositionLifecycleMapper.resolveOrderStatus(r),
                PositionLifecycleMapper.formatBrokerOrderId(r),
                PositionLifecycleMapper.formatBrokerPermId(r),
                r.getFillPrice(),
                r.getLimitEntryPrice(),
                entrySource,
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }
}
