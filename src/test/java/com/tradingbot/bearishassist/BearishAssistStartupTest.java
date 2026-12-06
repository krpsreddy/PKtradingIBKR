package com.tradingbot.bearishassist;

import com.tradingbot.decisiontrace.DecisionTraceService;
import com.tradingbot.executionintelligence.ExecutionIntelligenceCoordinator;
import com.tradingbot.symbol.SymbolContextRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class BearishAssistStartupTest {

    @Test
    void freshServiceStartsOff() {
        BearishAssistService service = service();
        assertEquals(BearishAssistMode.LONG_ONLY, service.getMode());
    }

    @Test
    void missingOrOnConfigurationCannotEnableAssist() {
        BearishAssistService service = service();
        ReflectionTestUtils.setField(service, "configuredMode", null);
        service.initMode();
        assertEquals(BearishAssistMode.LONG_ONLY, service.getMode());

        ReflectionTestUtils.setField(service, "configuredMode", "");
        service.initMode();
        assertEquals(BearishAssistMode.LONG_ONLY, service.getMode());

        ReflectionTestUtils.setField(service, "configuredMode", "LONG_PLUS_PUT_ASSIST");
        service.initMode();
        assertEquals(BearishAssistMode.LONG_ONLY, service.getMode());
    }

    @Test
    void explicitModeChangesStillWork() {
        BearishAssistService service = service();
        assertEquals(BearishAssistMode.LONG_PLUS_PUT_ASSIST, service.setMode(BearishAssistMode.LONG_PLUS_PUT_ASSIST));
        assertEquals(BearishAssistMode.LONG_PLUS_PUT_ASSIST, service.getMode());
        assertEquals(BearishAssistMode.LONG_ONLY, service.setMode(BearishAssistMode.LONG_ONLY));
        assertEquals(BearishAssistMode.LONG_ONLY, service.getMode());
        assertEquals(BearishAssistMode.LONG_ONLY, service.setMode(null));
        assertEquals(BearishAssistMode.LONG_ONLY, service.setMode(BearishAssistMode.FULL_SHORT_EXECUTION));
    }

    @Test
    void parseModeDoesNotTreatMissingOrUnknownInputAsOn() {
        assertEquals(BearishAssistMode.LONG_ONLY, BearishAssistService.parseMode(null));
        assertEquals(BearishAssistMode.LONG_ONLY, BearishAssistService.parseMode("  "));
        assertEquals(BearishAssistMode.LONG_ONLY, BearishAssistService.parseMode("nope"));
        assertEquals(BearishAssistMode.LONG_ONLY, BearishAssistService.parseMode("FULL_SHORT_EXECUTION"));
        assertEquals(BearishAssistMode.LONG_ONLY, BearishAssistService.parseMode("LONG_ONLY"));
        assertEquals(BearishAssistMode.LONG_PLUS_PUT_ASSIST, BearishAssistService.parseMode("LONG_PLUS_PUT_ASSIST"));
    }

    private static BearishAssistService service() {
        return new BearishAssistService(
                mock(PutAssistEvaluator.class),
                mock(SymbolContextRegistry.class),
                mock(ExecutionIntelligenceCoordinator.class),
                mock(BearishAssistTelemetryService.class),
                mock(DecisionTraceService.class));
    }
}
