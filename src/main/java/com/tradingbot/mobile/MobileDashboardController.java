package com.tradingbot.mobile;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Phase 231 — read-only mobile viewer (never triggers scans). */
@RestController
@RequestMapping("/api/mobile")
@RequiredArgsConstructor
public class MobileDashboardController {

    private final MobileDashboardPublisher publisher;

    @GetMapping("/dashboard")
    public MobileDashboardDtos.MobileDashboardDto dashboard() {
        return publisher.current();
    }
}
