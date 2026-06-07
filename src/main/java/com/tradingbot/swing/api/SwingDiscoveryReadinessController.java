package com.tradingbot.swing.api;

import com.tradingbot.swing.dto.DailyHydrationDtos;
import com.tradingbot.swing.hydration.DailyDiscoveryReadinessService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swing/discovery")
@RequiredArgsConstructor
public class SwingDiscoveryReadinessController {

    private final DailyDiscoveryReadinessService readinessService;

    @GetMapping("/readiness")
    public DailyHydrationDtos.DailyDiscoveryReadinessDto readiness() {
        return readinessService.readiness();
    }
}
