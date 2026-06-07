package com.tradingbot.swing.api;

import com.tradingbot.swing.daily.trend.DailyTrendIntelligenceService;
import com.tradingbot.swing.daily.trend.DailyTrendQueryService;
import com.tradingbot.swing.dto.DailyRegimesResponseDto;
import com.tradingbot.swing.dto.DailyTrendResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/swing")
@RequiredArgsConstructor
public class SwingTrendController {

    private final DailyTrendQueryService queryService;
    private final DailyTrendIntelligenceService intelligenceService;

    @GetMapping("/trend")
    public DailyTrendResponseDto trend(@RequestParam(required = false) String symbol) {
        return queryService.trends(Optional.ofNullable(symbol).filter(s -> !s.isBlank()));
    }

    @GetMapping("/regimes")
    public DailyRegimesResponseDto regimes(@RequestParam(required = false) String symbol) {
        return queryService.regimes(Optional.ofNullable(symbol).filter(s -> !s.isBlank()));
    }

    @PostMapping("/trend/refresh")
    public Map<String, Object> refresh() {
        int updated = intelligenceService.refreshAll();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("updated", updated);
        body.put("asOfDate", intelligenceService.latestAsOfDate());
        return body;
    }
}
