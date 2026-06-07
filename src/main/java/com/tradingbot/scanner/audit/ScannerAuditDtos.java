package com.tradingbot.scanner.audit;

import java.util.List;

public final class ScannerAuditDtos {

    private ScannerAuditDtos() {
    }

    public record SymbolAuditResponse(
            String symbol,
            String currentRegime,
            String lifecycle,
            int finalRank,
            int scannerRank,
            int scannerScore,
            int entryScore,
            int trendScore,
            int riskScore,
            int dominance,
            int persistence,
            double rvol,
            int integrity,
            boolean streamVerified,
            String opportunityStatus,
            String operationalAction,
            List<String> reasons
    ) {
    }

    public record MissedOpportunityRow(
            String symbol,
            String regime,
            String lifecycle,
            int scannerScore,
            int finalRank,
            int scannerRank,
            String rejectionReason,
            List<String> rejectionReasons
    ) {
    }
}
