package com.tradingbot.paper;

import com.tradingbot.alerts.TelegramAlertService;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.models.PaperExecutionRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Phase 239 — Telegram alerts for manual IBKR exits. */
@Service
@RequiredArgsConstructor
public class ExecutionExitAlertService {

    private final TelegramAlertService telegramAlertService;
    private final LiveTraderRuntimeState runtimeState;

    public void onExitOrderSubmitted(PaperExecutionRecord record, String orderType, BigDecimal limitPrice) {
        if (!runtimeState.isTelegramEnabled() || record == null) {
            return;
        }
        String priceLine = "LMT".equalsIgnoreCase(orderType) && limitPrice != null
                ? "Price:\n" + limitPrice.setScale(2, RoundingMode.HALF_UP).toPlainString()
                : "Price:\nMARKET";
        String message = """
                🔴 EXIT ORDER SUBMITTED
                
                %s
                
                Type:
                %s
                
                %s
                
                Qty:
                %d
                """.formatted(
                record.getSymbol(),
                orderType,
                priceLine,
                record.getQuantity()
        ).trim();
        telegramAlertService.sendOperationalAlert(message);
    }

    public void onPositionClosed(PaperExecutionRecord record, BigDecimal exitPrice) {
        if (!runtimeState.isTelegramEnabled() || record == null) {
            return;
        }
        BigDecimal fill = record.getFillPrice();
        BigDecimal exit = exitPrice != null ? exitPrice : fill;
        String pnlLine = "—";
        if (fill != null && exit != null && fill.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal pnl = exit.subtract(fill).multiply(BigDecimal.valueOf(record.getQuantity()));
            pnlLine = (pnl.compareTo(BigDecimal.ZERO) >= 0 ? "+$" : "-$")
                    + pnl.abs().setScale(0, RoundingMode.HALF_UP).toPlainString();
        }
        String message = """
                🟢 POSITION CLOSED
                
                %s
                
                Exit:
                %s
                
                PnL:
                %s
                """.formatted(
                record.getSymbol(),
                exit != null ? exit.setScale(2, RoundingMode.HALF_UP).toPlainString() : "—",
                pnlLine
        ).trim();
        telegramAlertService.sendOperationalAlert(message);
    }
}
