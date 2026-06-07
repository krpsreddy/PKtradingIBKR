package com.tradingbot.api;

import com.tradingbot.system.readiness.TradingReadinessDtos;
import com.tradingbot.system.readiness.TradingReadinessService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Phase 241 — single endpoint for autonomous trading readiness. */
@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class TradingReadinessController {

    private final TradingReadinessService tradingReadinessService;

    @GetMapping("/trading-readiness")
    public TradingReadinessDtos.TradingReadinessSnapshot tradingReadiness() {
        return tradingReadinessService.evaluate();
    }
}
