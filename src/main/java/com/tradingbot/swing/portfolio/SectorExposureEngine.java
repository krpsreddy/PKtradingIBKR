package com.tradingbot.swing.portfolio;

import com.tradingbot.livetrader.portfolio.CorrelationSuppressionEngine;
import com.tradingbot.swing.scanner.DailySwingOpportunity;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Phase 229C — normalize sector clusters and enforce per-sector position caps.
 */
@Component
public class SectorExposureEngine {

    private final CorrelationSuppressionEngine correlationEngine;

    public SectorExposureEngine(CorrelationSuppressionEngine correlationEngine) {
        this.correlationEngine = correlationEngine;
    }

    public String resolveSector(DailySwingOpportunity opp) {
        String cluster = correlationEngine.clusterFor(opp.symbol());
        if (!"OTHER".equals(cluster)) {
            return displaySector(cluster);
        }
        return normalizeSectorLabel(opp.sector());
    }

    public boolean canAdd(String sector, Map<String, Integer> counts, int maxPerSector) {
        String key = sector != null ? sector : "OTHER";
        return counts.getOrDefault(key, 0) < maxPerSector;
    }

    public void recordAdd(String sector, Map<String, Integer> counts) {
        String key = sector != null ? sector : "OTHER";
        counts.merge(key, 1, Integer::sum);
    }

    public Map<String, Double> exposurePct(Map<String, Double> sectorWeights) {
        double total = sectorWeights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) {
            return Map.of();
        }
        Map<String, Double> out = new LinkedHashMap<>();
        for (var e : sectorWeights.entrySet()) {
            out.put(e.getKey(), round1(e.getValue() * 100.0 / total));
        }
        return out;
    }

    static String normalizeSectorLabel(String raw) {
        if (raw == null || raw.isBlank() || "—".equals(raw)) {
            return "OTHER";
        }
        String u = raw.toUpperCase(Locale.US);
        if (u.contains("SEMICON") || u.contains("CHIP")) {
            return "SEMIS";
        }
        if (u.contains("SOFTWARE") || u.contains("SAAS")) {
            return "SOFTWARE";
        }
        if (u.contains("CLOUD")) {
            return "CLOUD";
        }
        if (u.contains("CYBER") || u.contains("SECURITY")) {
            return "CYBER";
        }
        if (u.contains("AI") || u.contains("ARTIFICIAL")) {
            return "AI";
        }
        if (u.contains("SPACE") || u.contains("AERO")) {
            return "SPACE";
        }
        if (u.contains("EV") || u.contains("AUTO") || u.contains("ELECTRIC")) {
            return "EV";
        }
        if (u.contains("HEALTH") || u.contains("BIO") || u.contains("PHARMA")) {
            return "HEALTHCARE";
        }
        if (u.contains("CONSUMER") || u.contains("RETAIL")) {
            return "CONSUMER";
        }
        if (u.contains("FINANC") || u.contains("BANK")) {
            return "FINANCIAL";
        }
        return u.length() > 24 ? u.substring(0, 24) : u;
    }

    private static String displaySector(String cluster) {
        return switch (cluster) {
            case "SEMIS" -> "SEMIS";
            case "MEGA_TECH" -> "MEGA_TECH";
            default -> cluster;
        };
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
