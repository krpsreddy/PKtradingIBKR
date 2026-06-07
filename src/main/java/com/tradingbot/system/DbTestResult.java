package com.tradingbot.system;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DbTestResult(
        boolean connected,
        String host,
        String database,
        String serverTime,
        String postgresVersion,
        String error
) {
    public static DbTestResult connected(String host, String database, String serverTime, String postgresVersion) {
        return new DbTestResult(true, host, database, serverTime, postgresVersion, null);
    }

    public static DbTestResult failed(String host, String database, String error) {
        return new DbTestResult(false, host, database, null, null, error);
    }
}
