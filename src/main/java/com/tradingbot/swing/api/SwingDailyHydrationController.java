package com.tradingbot.swing.api;

import com.tradingbot.swing.dto.DailyHydrationDtos;
import com.tradingbot.swing.hydration.DailyBulkHydrationManager;
import com.tradingbot.swing.hydration.DailyDiscoveryReadinessService;
import com.tradingbot.swing.loader.DailyHistoryHydrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/swing/daily-hydration")
@RequiredArgsConstructor
public class SwingDailyHydrationController {

    private final DailyHistoryHydrationService hydrationService;
    private final DailyBulkHydrationManager bulkHydrationManager;
    private final DailyDiscoveryReadinessService readinessService;

    @GetMapping("/status")
    public DailyHydrationDtos.DailyHydrationStatusDto status() {
        return hydrationService.status();
    }

    @GetMapping("/job")
    public DailyHydrationDtos.DailyHydrationJobDto job() {
        return bulkHydrationManager.currentJob().orElse(null);
    }

    @PostMapping("/{symbol}/load")
    public DailyHydrationDtos.DailyHydrationLoadResultDto loadSymbol(@PathVariable String symbol) {
        return hydrationService.hydrateSymbol(symbol);
    }

    @PostMapping("/load-selected")
    public DailyHydrationDtos.DailyBulkStartResultDto loadSelected(@RequestBody List<String> symbols) {
        return bulkHydrationManager.startLoadSelected(symbols);
    }

    @PostMapping("/load-all")
    public DailyHydrationDtos.DailyBulkStartResultDto loadAll() {
        return bulkHydrationManager.startLoadAll();
    }

    @PostMapping("/cancel")
    public DailyHydrationDtos.DailyBulkCancelResultDto cancel() {
        return bulkHydrationManager.cancel();
    }
}
