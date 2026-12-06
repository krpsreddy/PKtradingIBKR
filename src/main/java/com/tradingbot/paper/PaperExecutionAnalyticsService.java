package com.tradingbot.paper;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PaperExecutionAnalyticsService {

    private final PaperExecutionRecordRepository repository;
    private final PaperExecutionPolicyService policyService;

    private volatile PaperExecutionDtos.ExecutionAnalyticsDto cached;
    private volatile long cachedMs;

    public PaperExecutionDtos.ExecutionAnalyticsDto buildAnalytics() {
        long now = System.currentTimeMillis();
        if (cached != null && now - cachedMs < 60_000) {
            return cached;
        }
        PaperExecutionDtos.ExecutionAnalyticsDto built = buildAnalyticsUncached();
        cached = built;
        cachedMs = now;
        return built;
    }

    private PaperExecutionDtos.ExecutionAnalyticsDto buildAnalyticsUncached() {
        return PaperPortfolioMath.capture(
                repository.findAllByOrderBySubmittedAtDesc(),
                policyService::isEligibleOpenPosition,
                Instant.now()
        ).analytics();
    }
}
