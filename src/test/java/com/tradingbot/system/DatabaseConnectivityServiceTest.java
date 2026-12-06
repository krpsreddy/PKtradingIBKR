package com.tradingbot.system;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Uses the in-memory test datasource. Scanner bootstrap and scheduled workers stay off.
 */
@SpringBootTest
class DatabaseConnectivityServiceTest {

    @Autowired
    DatabaseConnectivityService databaseConnectivityService;

    @Test
    void testReadsTheTestDatabase() {
        DbTestResult result = databaseConnectivityService.test();
        assertNotNull(result);
        assertTrue(result.connected(), result.error());
        assertNotNull(result.serverTime());
        assertNotNull(result.postgresVersion());
        assertFalse(result.postgresVersion().isBlank());
    }
}
