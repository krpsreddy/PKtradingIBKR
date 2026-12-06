package com.tradingbot.scanner.contract;

/**
 * One calculated scanner feature. A measured zero has {@link FeatureAvailability#MEASURED}
 * and value 0. Missing data has a null value and is never stored as 0.
 */
public record FeatureValue(
        String id,
        String version,
        String unit,
        String timeframe,
        Double value,
        FeatureAvailability availability,
        String timestamp,
        String source
) {
    public static FeatureValue measured(String id, String version, String unit, String timeframe,
                                        double value, String timestamp, String source) {
        return new FeatureValue(id, version, unit, timeframe, value, FeatureAvailability.MEASURED,
                timestamp, source);
    }

    public static FeatureValue unavailable(String id, String version, String unit, String timeframe,
                                           FeatureAvailability availability, String source) {
        return new FeatureValue(id, version, unit, timeframe, null, availability, null, source);
    }

    public boolean measuredZero() {
        return availability == FeatureAvailability.MEASURED && value != null && value == 0.0;
    }
}
