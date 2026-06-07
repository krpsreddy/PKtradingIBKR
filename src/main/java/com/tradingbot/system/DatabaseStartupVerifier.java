package com.tradingbot.system;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Logs PostgreSQL connectivity at startup (SELECT now(), version()). */
@Slf4j
@Component
@Order(0)
@RequiredArgsConstructor
public class DatabaseStartupVerifier implements ApplicationRunner {

    private final DatabaseConnectivityService databaseConnectivityService;

    @Override
    public void run(ApplicationArguments args) {
        DbTestResult result = databaseConnectivityService.test();
        if (result.connected()) {
            log.info("[DB] Connected successfully to {}", result.host());
            log.info("[DB] PostgreSQL version: {}", result.postgresVersion());
            log.info("[DB] Server time: {}", result.serverTime());
            log.info("[DB] Database: {}", result.database());
        } else {
            log.error("[DB] Connection failed to {} (database={}): {}",
                    result.host(), result.database(), result.error());
            log.error("[DB] Check VPN/LAN, pg_hba.conf on host, and firewall for port 5432");
        }
    }
}
