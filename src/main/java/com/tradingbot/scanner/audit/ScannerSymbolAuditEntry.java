package com.tradingbot.scanner.audit;

import java.util.ArrayList;
import java.util.List;

/** Phase 235 — per-symbol scanner audit snapshot (latest cycle). */
public class ScannerSymbolAuditEntry {

    private String symbol;
    private int finalRank;
    private int scannerRank;
    private int scannerScore;
    private int entryScore;
    private int trendScore;
    private int riskScore;
    private String regime;
    private String lifecycle;
    private int dominance;
    private int persistence;
    private double rvol;
    private int integrity;
    private boolean streamVerified;
    private String rejectionReason;
    private List<String> rejectionReasons = new ArrayList<>();
    private String opportunityStatus;
    private String operationalAction;
    private boolean validRegime;
    private boolean inTier1;
    private boolean inTop20;
    private boolean longSupportWarning;
    private long updatedAtMs;
    private int scanGeneration;

    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public int getFinalRank() { return finalRank; }
    public void setFinalRank(int finalRank) { this.finalRank = finalRank; }
    public int getScannerRank() { return scannerRank; }
    public void setScannerRank(int scannerRank) { this.scannerRank = scannerRank; }
    public int getScannerScore() { return scannerScore; }
    public void setScannerScore(int scannerScore) { this.scannerScore = scannerScore; }
    public int getEntryScore() { return entryScore; }
    public void setEntryScore(int entryScore) { this.entryScore = entryScore; }
    public int getTrendScore() { return trendScore; }
    public void setTrendScore(int trendScore) { this.trendScore = trendScore; }
    public int getRiskScore() { return riskScore; }
    public void setRiskScore(int riskScore) { this.riskScore = riskScore; }
    public String getRegime() { return regime; }
    public void setRegime(String regime) { this.regime = regime; }
    public String getLifecycle() { return lifecycle; }
    public void setLifecycle(String lifecycle) { this.lifecycle = lifecycle; }
    public int getDominance() { return dominance; }
    public void setDominance(int dominance) { this.dominance = dominance; }
    public int getPersistence() { return persistence; }
    public void setPersistence(int persistence) { this.persistence = persistence; }
    public double getRvol() { return rvol; }
    public void setRvol(double rvol) { this.rvol = rvol; }
    public int getIntegrity() { return integrity; }
    public void setIntegrity(int integrity) { this.integrity = integrity; }
    public boolean isStreamVerified() { return streamVerified; }
    public void setStreamVerified(boolean streamVerified) { this.streamVerified = streamVerified; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public List<String> getRejectionReasons() { return rejectionReasons; }
    public void setRejectionReasons(List<String> rejectionReasons) { this.rejectionReasons = rejectionReasons; }
    public String getOpportunityStatus() { return opportunityStatus; }
    public void setOpportunityStatus(String opportunityStatus) { this.opportunityStatus = opportunityStatus; }
    public String getOperationalAction() { return operationalAction; }
    public void setOperationalAction(String operationalAction) { this.operationalAction = operationalAction; }
    public boolean isValidRegime() { return validRegime; }
    public void setValidRegime(boolean validRegime) { this.validRegime = validRegime; }
    public boolean isInTier1() { return inTier1; }
    public void setInTier1(boolean inTier1) { this.inTier1 = inTier1; }
    public boolean isInTop20() { return inTop20; }
    public void setInTop20(boolean inTop20) { this.inTop20 = inTop20; }
    public boolean isLongSupportWarning() { return longSupportWarning; }
    public void setLongSupportWarning(boolean longSupportWarning) { this.longSupportWarning = longSupportWarning; }
    public long getUpdatedAtMs() { return updatedAtMs; }
    public void setUpdatedAtMs(long updatedAtMs) { this.updatedAtMs = updatedAtMs; }
    public int getScanGeneration() { return scanGeneration; }
    public void setScanGeneration(int scanGeneration) { this.scanGeneration = scanGeneration; }
}
