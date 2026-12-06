package com.tradingbot.paper;

import com.tradingbot.repository.PaperExecutionRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Loads paper records once and builds the list and summary from that load. */
@Service
@RequiredArgsConstructor
public class PaperPortfolioSnapshotService {

    private final PaperExecutionRecordRepository repository;
    private final PaperExecutionPolicyService policyService;

    public PaperPortfolioMath.Result capture(Instant now) {
        return PaperPortfolioMath.capture(
                repository.findAllByOrderBySubmittedAtDesc(),
                policyService::isEligibleOpenPosition,
                now
        );
    }
}
