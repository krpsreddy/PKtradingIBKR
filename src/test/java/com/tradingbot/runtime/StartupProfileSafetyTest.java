package com.tradingbot.runtime;

import com.tradingbot.config.IBKRProperties;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class StartupProfileSafetyTest {

    @Test
    void javaDefaultsCannotArmAutoPaper() {
        LiveTraderRuntimeProperties live = new LiveTraderRuntimeProperties();
        RuntimeProfileProperties runtime = new RuntimeProfileProperties();

        assertEquals("MANUAL_ASSIST", live.getExecutionMode());
        assertFalse(live.isAutoPaperEnabled());
        assertFalse(live.isLiveExecutionEnabled());
        assertEquals("MANUAL_ASSIST", runtime.getExecutionMode());
        assertEquals("PAPER", runtime.getProfile());
    }

    @Test
    void missingAndInvalidExecutionModesStayManual() {
        assertEquals(RuntimeExecutionMode.MANUAL_ASSIST, RuntimeProfileService.parseExecutionMode(null));
        assertEquals(RuntimeExecutionMode.MANUAL_ASSIST, RuntimeProfileService.parseExecutionMode("  "));
        assertEquals(RuntimeExecutionMode.MANUAL_ASSIST, RuntimeProfileService.parseExecutionMode("PAPER"));
        assertEquals(RuntimeExecutionMode.MANUAL_ASSIST, RuntimeProfileService.parseExecutionMode("ON"));
        assertEquals(RuntimeExecutionMode.AUTO_PAPER, RuntimeProfileService.parseExecutionMode("AUTO_PAPER"));
        assertEquals(RuntimeExecutionMode.MANUAL_ASSIST, RuntimeProfileService.parseExecutionMode("manual_assist"));

        RuntimeProfileService missing = profile("PAPER", null, true);
        assertFalse(missing.allowsAutoPaper());
        assertEquals(RuntimeExecutionMode.MANUAL_ASSIST, missing.getExecutionMode());

        RuntimeProfileService invalid = profile("PAPER", "ENABLED", true);
        assertFalse(invalid.allowsAutoPaper());

        RuntimeProfileService live = profile("LIVE", "AUTO_PAPER", true);
        assertFalse(live.allowsAutoPaper());
        assertFalse(live.isLiveExecutionEnabled());
    }

    @Test
    void explicitAutoPaperConfigDoesNotChangeTheFreshProcessContract() {
        RuntimeProfileService configured = profile("PAPER", "AUTO_PAPER", true);
        assertEquals(RuntimeExecutionMode.AUTO_PAPER, configured.getExecutionMode());
        assertFalse(profile("PAPER", "MANUAL_ASSIST", false).allowsAutoPaper());
    }

    @Test
    void packagedProfilesDoNotEnableAutoPaper() throws IOException {
        assertSafeProfile("application-paper.properties");
        assertSafeProfile("application-evolution.properties");
        assertSafeProfile("application-live.properties");
        assertAbsent("application.properties");
        assertAbsent("application-remote.properties");
    }

    private static void assertSafeProfile(String resource) throws IOException {
        Properties properties = load(resource);
        assertEquals("MANUAL_ASSIST", properties.getProperty("runtime.execution-mode"), resource);
        assertEquals("MANUAL_ASSIST", properties.getProperty("live-trader.execution-mode"), resource);
        assertEquals("false", properties.getProperty("live-trader.auto-paper-enabled"), resource);
        assertEquals("false", properties.getProperty("live-trader.live-execution-enabled"), resource);
        String assist = properties.getProperty("live-trader.bearish-assist-mode");
        if (assist != null) {
            assertEquals("LONG_ONLY", assist, resource);
        }
        assertEquals("false", properties.getProperty("live-runtime.research-hydration-enabled"), resource);
    }

    private static void assertAbsent(String resource) throws IOException {
        Properties properties = load(resource);
        assertNull(properties.getProperty("live-trader.auto-paper-enabled"), resource);
        assertNull(properties.getProperty("live-trader.execution-mode"), resource);
        assertFalse(properties.containsValue("AUTO_PAPER"), resource);
    }

    private static Properties load(String resource) throws IOException {
        try (InputStream in = StartupProfileSafetyTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, resource);
            Properties properties = new Properties();
            properties.load(in);
            return properties;
        }
    }

    private static RuntimeProfileService profile(String runtimeProfile, String executionMode, boolean autoPaper) {
        RuntimeProfileProperties runtime = new RuntimeProfileProperties();
        runtime.setProfile(runtimeProfile);
        LiveTraderRuntimeProperties live = new LiveTraderRuntimeProperties();
        live.setExecutionMode(executionMode);
        live.setAutoPaperEnabled(autoPaper);
        live.setLiveExecutionEnabled(false);
        return new RuntimeProfileService(runtime, live, new IBKRProperties(), 8180);
    }
}
