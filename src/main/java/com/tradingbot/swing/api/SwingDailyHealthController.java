package com.tradingbot.swing.api;

import com.tradingbot.swing.daily.DailyCandleHealthService;
import com.tradingbot.swing.dto.DailyHealthDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swing")
@RequiredArgsConstructor
public class SwingDailyHealthController {

    private final DailyCandleHealthService healthService;

    @GetMapping("/daily-health")
    public DailyHealthDto dailyHealth() {
        return healthService.health();
    }
}
