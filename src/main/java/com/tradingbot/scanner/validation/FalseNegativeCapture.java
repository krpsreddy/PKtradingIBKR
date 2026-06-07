package com.tradingbot.scanner.validation;

import lombok.Getter;
import lombok.Setter;

/** Phase 238 — one bullish-rejection capture awaiting forward validation. */
@Getter
@Setter
public class FalseNegativeCapture {

    private String id;
    private String symbol;
    private long timestampMs;
    private String bullishLeader;
    private int bullishScore;
    private int effectiveBullish;
    private String selectedRegime;
    private int selectedScore;
    private int totalPenalty;
    private int pmPenalty;
    private int rvolPenalty;
    private int supportPenalty;
    private int integrityPenalty;
    private int otherPenalty;
    private String penaltyPattern;
    private double capturePrice;
    private double runningHigh;
    private Double forwardReturn30m;
    private Double forwardReturn60m;
    private Double forwardReturn120m;
    private boolean horizon30Done;
    private boolean horizon60Done;
    private boolean horizon120Done;
    private FalseNegativeOutcomeClassification classification = FalseNegativeOutcomeClassification.PENDING;
}
