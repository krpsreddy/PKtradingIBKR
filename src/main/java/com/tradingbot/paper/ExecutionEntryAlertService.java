package com.tradingbot.paper;

import com.tradingbot.alerts.TelegramAlertService;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Phase 233 — one Telegram alert per position when status becomes OPEN. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutionEntryAlertService {

    private final TelegramAlertService telegramAlertService;
    private final PaperExecutionRecordRepository repository;
    private final LiveTraderRuntimeState runtimeState;

    @Transactional
    public void onPositionOpened(PaperExecutionRecord record, LiveTraderDtos.RankedOpportunityDto opp) {
        if (record == null || record.getId() == null) {
            return;
        }
        if (record.getStatus() != PaperExecutionStatus.OPEN
                && record.getStatus() != PaperExecutionStatus.FILLED) {
            return;
        }
        if (Boolean.TRUE.equals(record.getTelegramEntryAlertSent())) {
            return;
        }
        if (!runtimeState.isTelegramEnabled()) {
            return;
        }

        PaperExecutionRecord fresh = repository.findById(record.getId()).orElse(record);
        if (Boolean.TRUE.equals(fresh.getTelegramEntryAlertSent())) {
            return;
        }

        BigDecimal fill = effectiveFill(fresh);
        if (fill == null) {
            log.debug("Skip entry Telegram for {} — no fill price yet", fresh.getSymbol());
            return;
        }

        int persistence = fresh.getPersistenceDurationSec() != null
                ? fresh.getPersistenceDurationSec()
                : (opp != null ? opp.persistenceSeconds() : 0);

        String message = formatEntryMessage(fresh, fill, persistence);
        boolean sent = telegramAlertService.sendOperationalAlert(message);
        if (sent) {
            fresh.setTelegramEntryAlertSent(true);
            repository.save(fresh);
            log.info("Entry Telegram sent for {} ({})", fresh.getSymbol(), fresh.getExecutionMode());
        }
    }

    static String formatEntryMessage(PaperExecutionRecord r, BigDecimal fill, int persistenceSec) {
        boolean live = r.getExecutionMode() != null && r.getExecutionMode().isLiveFamily();
        String header = live ? "🚨 LIVE ENTRY" : "🟢 PAPER ENTRY";
        String strategy = formatRegime(r.getRegime());
        int conviction = r.getConvictionScore() != null ? r.getConvictionScore() : 0;
        int qty = r.getQuantity();

        return """
                %s
                
                %s
                
                BUY
                Qty %d
                
                Fill:
                %s
                
                Conviction:
                %d
                
                Persistence:
                %d
                
                Strategy:
                %s
                """.formatted(
                header,
                r.getSymbol(),
                qty,
                fill.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                conviction,
                persistenceSec,
                strategy
        ).trim();
    }

    public static BigDecimal effectiveFill(PaperExecutionRecord r) {
        if (r.getFillPrice() != null && r.getFillPrice().compareTo(BigDecimal.ZERO) > 0) {
            return r.getFillPrice();
        }
        return null;
    }

    private static String formatRegime(String regime) {
        if (regime == null || regime.isBlank()) {
            return "Unknown";
        }
        String s = regime.replace('_', ' ').toLowerCase(Locale.US);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
