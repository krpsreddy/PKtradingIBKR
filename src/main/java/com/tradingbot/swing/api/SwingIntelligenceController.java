package com.tradingbot.swing.api;

import com.tradingbot.swing.intelligence.DailyIntelligenceDtos;
import com.tradingbot.swing.intelligence.SwingIntelligenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Phase 225 — mobile-ready swing intelligence APIs (no scanner UI). */
@RestController
@RequestMapping("/api/swing/intelligence")
@RequiredArgsConstructor
public class SwingIntelligenceController {

    private final SwingIntelligenceService swingIntelligenceService;

    @GetMapping("/top-bullish")
    public DailyIntelligenceDtos.SwingTopListDto topBullish(
            @RequestParam(defaultValue = "25") int limit
    ) {
        return swingIntelligenceService.topBullish(limit);
    }

    @GetMapping("/top-bearish")
    public DailyIntelligenceDtos.SwingTopListDto topBearish(
            @RequestParam(defaultValue = "25") int limit
    ) {
        return swingIntelligenceService.topBearish(limit);
    }

    @GetMapping("/symbol/{symbol}")
    public DailyIntelligenceDtos.DailySymbolIntelligenceDto symbol(@PathVariable String symbol) {
        return swingIntelligenceService.symbolIntelligence(symbol);
    }

    @GetMapping("/explain/{symbol}")
    public DailyIntelligenceDtos.SwingSymbolExplainDto explain(@PathVariable String symbol) {
        return swingIntelligenceService.explainSymbol(symbol);
    }

    @GetMapping("/grade/{symbol}")
    public DailyIntelligenceDtos.SwingGradeDto grade(@PathVariable String symbol) {
        return swingIntelligenceService.gradeSymbol(symbol);
    }
}
