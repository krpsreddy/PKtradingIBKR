package com.tradingbot.scanner.regime;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** In-memory regime decision row for one symbol scan tick. */
@Getter
@Setter
public class RegimeDecisionSnapshot {

    private String symbol;
    private long timestampMs;
    private int scanGeneration;
    private int scannerRank;

    private String finalRegime;
    private String bullishDisplayRegime;
    private String bearishLifecycle;
    private String winningEngine;
    private int winningScore;

    private int compressionBreakoutScore;
    private int earlyExpansionScore;
    private int continuationScore;
    private int secondLegScore;

    private int earlyWeaknessScore;
    private int failedTrendScore;
    private int distributionScore;
    private int rolloverScore;

    private String pmState;
    private int pmScore;
    private int pmPenalty;
    private double gapPct;

    private int conviction;
    private int dominance;
    private int persistence;
    private Double rvol;
    private int integrity;

    private String selectedRegime;
    private List<RegimeDecisionAuditDtos.RejectedRegime> rejectedRegimes = new ArrayList<>();
    private List<String> penaltyReasons = new ArrayList<>();
    private String summaryReason;

    private String bullishLeader;
    private String bearishLeader;
    private int topBullishScore;
    private int topBearishScore;
    private int effectiveBullishScore;

    /** Phase 237.1 — penalty impact diagnostics */
    private int rawBullishScore;
    private int totalPenalty;
    private int rvolPenalty;
    private int supportPenalty;
    private int integrityPenalty;
    private int otherPenalty;

    /** Phase 237.2 — legitimacy audit */
    private String pmReason;
    private String supportReason;
    private String suppressionLevel;
    private String integrityReason;
    private String otherReason;
    private String penaltyPattern;
    private List<RegimeDecisionAuditDtos.PenaltyLegitimacyDetail> penaltyLegitimacy = new ArrayList<>();

    /** Phase 237.3 — RVOL feed health */
    private String rvolHealthState;
    private boolean bypassRvolPenalty;
}
