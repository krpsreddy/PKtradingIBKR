package com.tradingbot.swing.discovery;

public enum DailyDiscoveryDirection {
    BULLISH,
    BEARISH;

    public boolean matchesRegime(String regime) {
        if (regime == null) {
            return false;
        }
        return switch (this) {
            case BULLISH -> !isBearishRegime(regime);
            case BEARISH -> isBearishRegime(regime);
        };
    }

    public static boolean isBearishRegime(String regime) {
        if (regime == null) {
            return false;
        }
        return switch (regime) {
            case "FAILED_TREND", "ROLL_OVER", "DISTRIBUTION", "EXHAUSTION",
                 "CLIMAX_TOP", "LATE_STAGE_FAILURE" -> true;
            default -> false;
        };
    }
}
