package com.tradingbot.scanner.audit;

import com.tradingbot.ibkr.connection.VerifiedStreamRegistry;
import com.tradingbot.intelligence.live.LiveScannerRollingCache;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.paper.PaperExecutionResearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScannerMissedOpportunityAuditServiceTest {

    @Mock
    LiveScannerRollingCache rollingCache;
    @Mock
    VerifiedStreamRegistry verifiedStreamRegistry;
    @Mock
    PaperExecutionResearchService paperExecutionResearchService;

    ScannerAuditStore store;
    ScannerMissedOpportunityAuditService service;

    @BeforeEach
    void setUp() {
        store = new ScannerAuditStore();
        service = new ScannerMissedOpportunityAuditService(
                store, rollingCache, verifiedStreamRegistry, paperExecutionResearchService);
        when(paperExecutionResearchService.activeRecords()).thenReturn(List.of());
        when(verifiedStreamRegistry.verifiedSymbols()).thenReturn(List.of());
    }

    @Test
    void audit_mrvlStyleCompression_rankedBelowTop20() {
        ScannerOpportunityDto mrvl = ScannerOpportunityDto.base(
                "MRVL", "COMPRESSION_RELEASE", "ENTER", "GREEN", "badge",
                75, 70, 75, 80, 60, 20, 85, "zone", "LOW",
                List.of("compression"), "RTH", "3.35x");

        java.util.ArrayList<ScannerOpportunityDto> sorted = new java.util.ArrayList<>();
        for (int i = 0; i < 25; i++) {
            sorted.add(ScannerOpportunityDto.base(
                    "SYM" + i, "EARLY_CONTINUATION", "ENTER", "GREEN", "b",
                    90 - i, 70, 50, 80, 60, 20, 85, "z", "LOW",
                    List.of(), "RTH", "4x"));
        }
        sorted.add(mrvl);
        service.recordScanCycle(sorted, 1);

        var audit = service.auditSymbol("MRVL");
        assertTrue(audit.isPresent());
        assertTrue(audit.get().scannerRank() > ScannerMissedOpportunityAuditService.TOP20_CUTOFF);
        assertFalse(audit.get().reasons().isEmpty());
    }
}
