package com.tradingbot.scanner.contract;

/** Stable identifiers. A new algorithm gets a new id. Old results keep the id that produced them. */
public final class ScannerVersions {

    public static final String RANKING_ALGORITHM = "dominance-v1";
    public static final String RANKING_VERSION = "1.0.0";
    public static final String RANKED_CONTRACT = "ranked-opportunity-v1";
    public static final String RVOL_FEATURE = "same-time-rvol";
    public static final String RVOL_FEATURE_VERSION = "1.0.0";
    public static final String PRICE_FEATURE = "scan-price";
    public static final String PRICE_FEATURE_VERSION = "1.0.0";

    private ScannerVersions() {
    }
}
