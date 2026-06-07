package com.tradingbot.api;

import com.tradingbot.scanner.audit.ScannerAuditDtos;
import com.tradingbot.scanner.audit.ScannerMissedOpportunityAuditService;
import com.tradingbot.scanner.regime.RegimeDecisionAuditDtos;
import com.tradingbot.scanner.regime.RegimeDecisionAuditService;
import com.tradingbot.scanner.rvol.RvolHealthAuditDtos;
import com.tradingbot.scanner.rvol.RvolHealthService;
import com.tradingbot.scanner.rvol.RvolTraceAuditDtos;
import com.tradingbot.scanner.rvol.RvolTraceService;
import com.tradingbot.scanner.validation.FalseNegativeValidationDtos;
import com.tradingbot.scanner.validation.FalseNegativeValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/scanner")
@RequiredArgsConstructor
public class ScannerAuditController {

    private final ScannerMissedOpportunityAuditService auditService;
    private final RegimeDecisionAuditService regimeDecisionAuditService;
    private final RvolHealthService rvolHealthService;
    private final RvolTraceService rvolTraceService;
    private final FalseNegativeValidationService falseNegativeValidationService;

    @GetMapping("/audit/{symbol}")
    public ResponseEntity<ScannerAuditDtos.SymbolAuditResponse> audit(@PathVariable String symbol) {
        return auditService.auditSymbol(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/missed-opportunities")
    public List<ScannerAuditDtos.MissedOpportunityRow> missedOpportunities(
            @RequestParam(defaultValue = "50") int limit
    ) {
        return auditService.missedOpportunities(Math.min(50, Math.max(1, limit)));
    }

    /** Phase 237 — regime decision forensics for a symbol (timeline + latest scores). */
    @GetMapping("/decision-audit/{symbol}")
    public ResponseEntity<RegimeDecisionAuditDtos.DecisionAuditResponse> decisionAudit(
            @PathVariable String symbol
    ) {
        return regimeDecisionAuditService.decisionAudit(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** Phase 237 — symbols where bullish and bearish scores both exceed 70. */
    @GetMapping("/regime-conflicts")
    public List<RegimeDecisionAuditDtos.RegimeConflictRow> regimeConflicts() {
        return regimeDecisionAuditService.regimeConflicts();
    }

    /** Phase 237.1 — penalty impact per symbol + top penalties applied today. */
    @GetMapping("/penalty-impact")
    public RegimeDecisionAuditDtos.PenaltyImpactReport penaltyImpact() {
        return regimeDecisionAuditService.penaltyImpact();
    }

    /** Phase 237.1 — raw bullish >= 90 but effective <= 60 (penalty-crushed setups). */
    @GetMapping("/false-negatives")
    public List<RegimeDecisionAuditDtos.FalseNegativeRow> falseNegatives() {
        return regimeDecisionAuditService.falseNegatives();
    }

    /** Phase 237.2 — penalty legitimacy: observed vs threshold + pattern frequency + flags. */
    @GetMapping("/penalty-legitimacy")
    public RegimeDecisionAuditDtos.PenaltyLegitimacyReport penaltyLegitimacy() {
        return regimeDecisionAuditService.penaltyLegitimacy();
    }

    /** Phase 237.3 — RVOL volume feed health + universe summary + failsafe state. */
    @GetMapping("/rvol-health")
    public RvolHealthAuditDtos.RvolHealthReport rvolHealth() {
        return rvolHealthService.buildReport();
    }

    /** Phase 237.4 — end-to-end RVOL source trace for one symbol. */
    @GetMapping("/rvol-trace/{symbol}")
    public ResponseEntity<RvolTraceAuditDtos.RvolSymbolTraceResponse> rvolTrace(
            @PathVariable String symbol
    ) {
        return rvolTraceService.traceSymbol(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** Phase 237.4 — universe daily volume / RVOL source audit. */
    @GetMapping("/rvol-source-audit")
    public RvolTraceAuditDtos.RvolSourceAuditResponse rvolSourceAudit() {
        return rvolTraceService.sourceAudit();
    }

    /** Phase 238 — bullish rejections with 30/60/120m forward outcome validation. */
    @GetMapping("/false-negative-outcomes")
    public FalseNegativeValidationDtos.FalseNegativeOutcomesReport falseNegativeOutcomes(
            @RequestParam(defaultValue = "50") int limit
    ) {
        return falseNegativeValidationService.outcomesThisWeek(Math.min(100, Math.max(1, limit)));
    }
}
