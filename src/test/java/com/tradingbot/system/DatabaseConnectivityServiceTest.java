package com.tradingbot.system;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/trading_signals",
        "db.remote.host=localhost"
})
class DatabaseConnectivityServiceTest {

    @Autowired
    DatabaseConnectivityService databaseConnectivityService;

    @Test
    void test_localPostgresWhenAvailable() {
        DbTestResult result = databaseConnectivityService.test();
        assertNotNull(result);
        if (result.connected()) {
            assertTrue(result.postgresVersion().contains("PostgreSQL"));
            assertNotNull(result.serverTime());
        }
    }
}
