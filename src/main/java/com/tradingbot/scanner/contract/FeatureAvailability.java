package com.tradingbot.scanner.contract;

/** Missing, stale, and insufficient stay distinct from a measured zero. */
public enum FeatureAvailability {
    MEASURED,
    MISSING,
    STALE,
    INSUFFICIENT
}
