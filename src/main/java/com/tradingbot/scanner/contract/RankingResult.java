package com.tradingbot.scanner.contract;

public record RankingResult(
        String algorithmId,
        String version,
        int score,
        String explanation
) {
}
