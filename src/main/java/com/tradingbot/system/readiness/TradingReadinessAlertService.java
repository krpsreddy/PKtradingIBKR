package com.tradingbot.system.readiness;

import com.tradingbot.alerts.TelegramAlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/** Phase 241 — Telegram when unified trading readiness changes. */
@Slf4j
@Service
@RequiredArgsConstructor
public class TradingReadinessAlertService {

    private final TradingReadinessService tradingReadinessService;
    private final TelegramAlertService telegramAlertService;

    private final AtomicReference<Boolean> lastTradingReady = new AtomicReference<>();

    @Scheduled(fixedRate = 5_000, initialDelay = 15_000)
    public void checkAndNotify() {
        TradingReadinessDtos.TradingReadinessSnapshot snap = tradingReadinessService.evaluate();
        Boolean prev = lastTradingReady.getAndSet(snap.tradingReady());
        if (prev != null && prev == snap.tradingReady()) {
            return;
        }
        if (prev == null) {
            return;
        }
        String message = snap.tradingReady() ? readyMessage() : blockedMessage(snap.blockingReasons());
        boolean sent = telegramAlertService.sendOperationalAlert(message);
        if (sent) {
            log.info("Trading readiness Telegram sent (ready={})", snap.tradingReady());
        }
    }

    private static String readyMessage() {
        return "🟢 TRADING READY\n\nAll execution gates satisfied.";
    }

    private static String blockedMessage(List<String> reasons) {
        StringBuilder sb = new StringBuilder("🔴 TRADING BLOCKED\n\nReason:");
        if (reasons == null || reasons.isEmpty()) {
            sb.append("\nUNKNOWN");
        } else {
            for (String r : reasons) {
                sb.append("\n").append(r);
            }
        }
        return sb.toString();
    }
}
