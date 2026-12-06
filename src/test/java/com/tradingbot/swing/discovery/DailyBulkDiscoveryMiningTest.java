package com.tradingbot.swing.discovery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("evolution")
class DailyBulkDiscoveryMiningTest {

    @Autowired
    DailyBulkDiscoveryService discovery;

    @Test
    void reportRunsAgainstTheTestDatabase() {
        discovery.evictCache();
        var report = discovery.report(252, DailyDiscoveryDirection.BULLISH);
        assertNotNull(report);
        assertNotNull(report.meta());
        assertTrue(report.meta().sampleCount() >= 0);
    }
}
