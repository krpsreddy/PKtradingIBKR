package com.tradingbot.scanner.audit;

import com.tradingbot.ibkr.connection.VerifiedStreamRegistry;
import com.tradingbot.intelligence.live.LiveScannerRollingCache;
import com.tradingbot.intelligence.live.LiveSymbolScanState;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.paper.PaperExecutionResearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/** Phase 235 — explains why valid scanner symbols did not reach mobile top ranks. */
@Service
@RequiredArgsConstructor
public class ScannerMissedOpportunityAuditService {

    public static final int TOP20_CUTOFF = 20;
    public static final int TIER1_CUTOFF = 8;
    public static final double RVOL_THRESHOLD = 1.5;

    private final ScannerAuditStore store;
    private final LiveScannerRollingCache rollingCache;
    private final VerifiedStreamRegistry verifiedStreamRegistry;
    private final PaperExecutionResearchService paperExecutionResearchService;

    public void recordScanCycle(List<ScannerOpportunityDto> sortedByScannerRank, int generation) {
        if (sortedByScannerRank == null || sortedByScannerRank.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        Set<String> verified = new HashSet<>(verifiedStreamRegistry.verifiedSymbols());
        boolean slotOccupied = !paperExecutionResearchService.activeRecords().isEmpty();

        Map<String, Integer> ranks = new LinkedHashMap<>();
        List<String> top20Selected = new ArrayList<>();
        List<String> top20Rejected = new ArrayList<>();
        List<ScannerCycleTelemetry.RankChange> rankChanges = new ArrayList<>();

        for (int i = 0; i < sortedByScannerRank.size(); i++) {
            ScannerOpportunityDto card = sortedByScannerRank.get(i);
            int scannerRank = i + 1;
            ranks.put(card.symbol(), scannerRank);

            ScannerSymbolAuditEntry entry = buildFromScanner(card, scannerRank, generation, now, verified, slotOccupied);
            store.put(entry);

            if (scannerRank <= TOP20_CUTOFF) {
                top20Selected.add(card.symbol());
            } else if (entry.isValidRegime()) {
                top20Rejected.add(card.symbol());
            }

            Integer prev = store.previousScannerRanks().get(card.symbol());
            if (prev != null && prev != scannerRank) {
                String promo = scannerRank < prev ? "Promoted: dominance/conviction improved" : null;
                String demo = scannerRank > prev ? "Demoted: rank fell vs prior cycle" : null;
                rankChanges.add(new ScannerCycleTelemetry.RankChange(
                        card.symbol(), prev, scannerRank, promo, demo));
            }
        }

        store.recordCycle(new ScannerCycleTelemetry(
                now, generation, top20Selected, top20Rejected, rankChanges), ranks);
    }

    public void recordTier1(List<LiveTraderDtos.RankedOpportunityDto> tier1Ranked) {
        if (tier1Ranked == null) {
            return;
        }
        boolean slotOccupied = !paperExecutionResearchService.activeRecords().isEmpty();
        Set<String> verified = new HashSet<>(verifiedStreamRegistry.verifiedSymbols());
        Map<String, Integer> tier1Pos = new LinkedHashMap<>();
        for (int i = 0; i < tier1Ranked.size(); i++) {
            tier1Pos.put(tier1Ranked.get(i).symbol(), i + 1);
        }

        for (ScannerSymbolAuditEntry entry : store.all()) {
            LiveTraderDtos.RankedOpportunityDto ranked = tier1Ranked.stream()
                    .filter(r -> r.symbol().equalsIgnoreCase(entry.getSymbol()))
                    .findFirst()
                    .orElse(null);

            int finalRank = tier1Pos.getOrDefault(entry.getSymbol(), 0);
            entry.setFinalRank(finalRank);
            entry.setInTier1(finalRank > 0 && finalRank <= TIER1_CUTOFF);

            if (ranked != null) {
                if (ranked.bearishOps() != null && "WARNING".equalsIgnoreCase(ranked.bearishOps().longSuppression())) {
                    entry.setLongSupportWarning(true);
                }
                entry.setLifecycle(ranked.tradeLifecycle() != null ? ranked.tradeLifecycle() : ranked.maturityState());
                entry.setDominance(ranked.dominanceScore());
                entry.setPersistence(ranked.persistenceSeconds());
                entry.setRvol(ranked.rvol());
                entry.setOperationalAction(ranked.action());
                entry.setScannerScore(ranked.conviction());
                entry.setEntryScore(scoreEntryQuality(ranked.executionQuality()));
                entry.setTrendScore(ranked.expansionProbability());
                entry.setRiskScore(ranked.degrading() ? 80 : 30);
                entry.setStreamVerified(verified.contains(entry.getSymbol().toUpperCase()));
            }

            finalizeRejection(entry, slotOccupied);
            store.put(entry);
        }
    }

    public Optional<ScannerAuditDtos.SymbolAuditResponse> auditSymbol(String symbol) {
        ScannerSymbolAuditEntry e = store.get(symbol);
        if (e == null) {
            return Optional.empty();
        }
        return Optional.of(toResponse(e));
    }

    public List<ScannerAuditDtos.MissedOpportunityRow> missedOpportunities(int limit) {
        return store.all().stream()
                .filter(ScannerSymbolAuditEntry::isValidRegime)
                .filter(e -> !e.isInTier1())
                .sorted(Comparator
                        .comparingInt(ScannerSymbolAuditEntry::getScannerScore).reversed()
                        .thenComparingInt(ScannerSymbolAuditEntry::getScannerRank))
                .limit(Math.max(1, limit))
                .map(this::toMissedRow)
                .collect(Collectors.toList());
    }

    private ScannerSymbolAuditEntry buildFromScanner(
            ScannerOpportunityDto card,
            int scannerRank,
            int generation,
            long now,
            Set<String> verified,
            boolean slotOccupied
    ) {
        LiveSymbolScanState state = rollingCache.stateFor(card.symbol());
        int dominance = state != null ? state.dominanceScore() : card.convictionScore();
        double rvol = parseRvol(card.rvolLabel());

        ScannerSymbolAuditEntry entry = new ScannerSymbolAuditEntry();
        entry.setSymbol(card.symbol().toUpperCase());
        entry.setScannerRank(scannerRank);
        entry.setScannerScore(card.convictionScore());
        entry.setEntryScore(card.executionQuality());
        entry.setTrendScore(card.expansionProbability());
        entry.setRiskScore(card.exhaustionProbability());
        entry.setRegime(card.opportunityType());
        entry.setLifecycle(card.bearishLifecycle() != null ? card.bearishLifecycle() : mapLifecycle(card));
        entry.setDominance(dominance);
        entry.setPersistence(card.continuationPersistence());
        entry.setRvol(rvol);
        entry.setIntegrity(card.triggerIntegrity());
        entry.setStreamVerified(verified.contains(card.symbol().toUpperCase()));
        entry.setOperationalAction(card.action());
        entry.setValidRegime(isValidRegime(card));
        entry.setLongSupportWarning("WARNING".equalsIgnoreCase(card.suppressionLevel()));
        entry.setInTop20(scannerRank <= TOP20_CUTOFF);
        entry.setInTier1(false);
        entry.setFinalRank(0);
        entry.setScanGeneration(generation);
        entry.setUpdatedAtMs(now);
        finalizeRejection(entry, slotOccupied);
        return entry;
    }

    private void finalizeRejection(ScannerSymbolAuditEntry entry, boolean slotOccupied) {
        List<String> reasons = new ArrayList<>();

        if (entry.getFinalRank() == 0) {
            reasons.add("Not promoted to Tier1 mobile ranking");
        } else if (entry.getFinalRank() > TIER1_CUTOFF) {
            reasons.add("Ranked below Tier1 cutoff (#" + entry.getFinalRank() + " > top" + TIER1_CUTOFF + ")");
        }
        if (entry.getScannerRank() > TOP20_CUTOFF) {
            reasons.add("Ranked below Top20 cutoff (#" + entry.getScannerRank() + " > top" + TOP20_CUTOFF + ")");
        }
        if (entry.getRvol() < RVOL_THRESHOLD) {
            reasons.add("RVOL below threshold (" + String.format(Locale.US, "%.2f", entry.getRvol()) + " < " + RVOL_THRESHOLD + ")");
        }
        if (!entry.isStreamVerified()) {
            reasons.add("Not stream verified");
        }
        if (slotOccupied) {
            reasons.add("Active slot unavailable");
        }
        if (entry.getLifecycle() != null && entry.getLifecycle().toUpperCase().contains("EXTENDED")) {
            reasons.add("Extended lifecycle");
        }
        if (entry.isLongSupportWarning()) {
            reasons.add("Long support warning");
        }
        String action = entry.getOperationalAction();
        if (action != null && (action.equalsIgnoreCase("WATCH") || action.equalsIgnoreCase("WAIT"))) {
            reasons.add("Operational Action = " + action.toUpperCase() + " — removed from BUY_NOW ranking");
        }
        if ("AVOID".equalsIgnoreCase(action)) {
            reasons.add("Operational Action = AVOID");
        }
        if (entry.getRiskScore() >= 55) {
            reasons.add("Elevated exhaustion / risk score");
        }

        entry.setRejectionReasons(reasons);
        entry.setRejectionReason(reasons.isEmpty() ? null : String.join("; ", reasons));
        entry.setOpportunityStatus(resolveStatus(entry, reasons));
    }

    private String resolveStatus(ScannerSymbolAuditEntry entry, List<String> reasons) {
        if (entry.isInTier1()) {
            return "ACCEPTED";
        }
        if (!entry.isValidRegime()) {
            return "NOT_QUALIFIED";
        }
        if (reasons.stream().anyMatch(r -> r.contains("WAIT") || r.contains("WATCH"))) {
            return "WAITING";
        }
        return reasons.isEmpty() ? "QUALIFIED_NOT_TOP" : "REJECTED";
    }

    private boolean isValidRegime(ScannerOpportunityDto card) {
        if ("LATE_STAGE_EXHAUSTION".equals(card.opportunityType())) {
            return false;
        }
        if ("AVOID".equalsIgnoreCase(card.action())) {
            return false;
        }
        return card.convictionScore() >= 55
                || "COMPRESSION_RELEASE".equals(card.opportunityType())
                || "INSTITUTIONAL_ACCELERATION".equals(card.opportunityType());
    }

    private String mapLifecycle(ScannerOpportunityDto card) {
        if (card.deteriorationLevel() != null && !"HEALTHY".equals(card.deteriorationLevel())) {
            return "CONFIRMING";
        }
        if (card.exhaustionProbability() > 50) {
            return "EXTENDED";
        }
        return "CONFIRMING";
    }

    private static double parseRvol(String label) {
        if (label == null) {
            return 0;
        }
        try {
            return Double.parseDouble(label.replaceAll("[^0-9.]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private static int scoreEntryQuality(String quality) {
        if (quality == null) {
            return 50;
        }
        return switch (quality.toUpperCase()) {
            case "HIGH", "A" -> 90;
            case "MEDIUM", "B" -> 70;
            case "LOW", "C" -> 40;
            default -> 55;
        };
    }

    private ScannerAuditDtos.SymbolAuditResponse toResponse(ScannerSymbolAuditEntry e) {
        return new ScannerAuditDtos.SymbolAuditResponse(
                e.getSymbol(),
                e.getRegime(),
                e.getLifecycle(),
                e.getFinalRank(),
                e.getScannerRank(),
                e.getScannerScore(),
                e.getEntryScore(),
                e.getTrendScore(),
                e.getRiskScore(),
                e.getDominance(),
                e.getPersistence(),
                e.getRvol(),
                e.getIntegrity(),
                e.isStreamVerified(),
                e.getOpportunityStatus(),
                e.getOperationalAction(),
                List.copyOf(e.getRejectionReasons())
        );
    }

    private ScannerAuditDtos.MissedOpportunityRow toMissedRow(ScannerSymbolAuditEntry e) {
        return new ScannerAuditDtos.MissedOpportunityRow(
                e.getSymbol(),
                e.getRegime(),
                e.getLifecycle(),
                e.getScannerScore(),
                e.getFinalRank(),
                e.getScannerRank(),
                e.getRejectionReason(),
                List.copyOf(e.getRejectionReasons())
        );
    }
}
