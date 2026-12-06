package com.tradingbot.livetrader;

import com.tradingbot.intelligence.situational.MarketHeartbeatService;
import com.tradingbot.livetrader.execution.ExecutionSafetyService;
import com.tradingbot.ibkr.stream.DynamicLiveStreamOrchestrator;
import com.tradingbot.livetrader.portfolio.PortfolioOrchestrationService;
import com.tradingbot.livetrader.readiness.ExecutionReadinessService;
import com.tradingbot.paper.ExecutionControlService;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.runtime.RuntimeExecutionSafetyGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Phase 185/188 — lightweight live screener + operational trader API. */
@RestController
@RequestMapping("/api/live-trader")
@RequiredArgsConstructor
public class LiveTraderController {

    private final LiveTraderSnapshotService snapshotService;
    private final LiveTraderRuntimeState runtimeState;
    private final LiveTraderOperationalService operationalService;
    private final ExecutionSafetyService safetyService;
    private final PortfolioOrchestrationService portfolioOrchestrationService;
    private final MarketHeartbeatService marketHeartbeatService;
    private final DynamicLiveStreamOrchestrator streamOrchestrator;
    private final RuntimeExecutionSafetyGuard runtimeSafetyGuard;
    private final ExecutionReadinessService executionReadinessService;
    private final ExecutionControlService executionControl;

    @GetMapping("/stream-state")
    public LiveTraderDtos.StreamStateDto streamState() {
        return streamOrchestrator.snapshot();
    }

    @GetMapping("/tier1")
    public LiveTraderDtos.Tier1SnapshotDto tier1() {
        return snapshotService.tier1FromCache();
    }

    /** Phase 187 — live scanner rankings for mobile (realtime-first, no analytics DB). */
    @GetMapping("/live-scan")
    public LiveTraderDtos.Tier1SnapshotDto liveScan(
            @RequestParam(defaultValue = "8") int limit
    ) {
        return snapshotService.liveScanTier1(Math.min(Math.max(limit, 1), 32));
    }

    @GetMapping("/snapshot")
    public LiveTraderDtos.LiveTraderSnapshotDto snapshot() {
        return snapshotService.fullSnapshot();
    }

    @GetMapping("/runtime")
    public LiveTraderDtos.RuntimeControlsDto runtime() {
        return withSharedExecution(runtimeState.snapshot());
    }

    @PutMapping("/runtime")
    public LiveTraderDtos.RuntimeControlsDto setRuntime(@RequestBody LiveTraderDtos.SetRuntimeControlsRequest request) {
        if (request != null) {
            runtimeSafetyGuard.validateRuntimeControlUpdate(
                    request.executionMode(),
                    request.autoExecutionEnabled()
            );
            if (request.executionMode() == PaperExecutionMode.OFF
                    || Boolean.FALSE.equals(request.autoExecutionEnabled())) {
                executionControl.disable();
            }
        }
        runtimeState.apply(request);
        return withSharedExecution(runtimeState.snapshot());
    }

    /**
     * Scanner only. Does not call paper mode, auto-execution, Telegram, IBKR,
     * order services, or the portfolio store. Enable is rejected while the kill
     * switch is on. Disable is still accepted.
     */
    @PutMapping("/runtime/scanning")
    public LiveTraderDtos.RuntimeControlsDto setScanning(@RequestBody LiveTraderDtos.SetScanningRequest request) {
        if (request == null || request.enabled() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "enabled required");
        }
        try {
            runtimeState.setScanningEnabled(request.enabled());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        }
        return withSharedExecution(runtimeState.snapshot());
    }

    /**
     * Explicit execution switch. Does not change scanning, Telegram, hydration, or PUT assist.
     * {@code enabled: true} selects paper research and auto execution together.
     */
    @PutMapping("/runtime/execution")
    public LiveTraderDtos.RuntimeControlsDto setExecution(
            @RequestBody LiveTraderDtos.SetExecutionRequest request
    ) {
        if (request == null || request.enabled() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "enabled required");
        }
        try {
            if (Boolean.TRUE.equals(request.enabled())) {
                executionControl.enablePaperResearch();
            } else {
                executionControl.disable();
            }
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
        return withSharedExecution(runtimeState.snapshot());
    }

    /** PUT assist advisory. The mode must be named. Omitting it does not enable assist. */
    @PutMapping("/runtime/bearish-assist")
    public LiveTraderDtos.RuntimeControlsDto setBearishAssistMode(
            @RequestParam(required = false) String mode
    ) {
        if (mode == null || mode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "mode required");
        }
        runtimeState.setBearishAssistMode(
                com.tradingbot.bearishassist.BearishAssistService.parseMode(mode));
        return withSharedExecution(runtimeState.snapshot());
    }

    private LiveTraderDtos.RuntimeControlsDto withSharedExecution(LiveTraderDtos.RuntimeControlsDto raw) {
        if (raw == null) {
            return null;
        }
        PaperExecutionMode mode = executionControl.sharedMode();
        if (mode == null) {
            mode = PaperExecutionMode.OFF;
        }
        boolean auto = mode == PaperExecutionMode.PAPER_RESEARCH && raw.autoExecutionEnabled() && !raw.killSwitchActive();
        return new LiveTraderDtos.RuntimeControlsDto(
                raw.scanningEnabled(),
                raw.telegramEnabled(),
                auto,
                mode,
                raw.bearishAssistMode(),
                raw.backgroundHydrationEnabled(),
                raw.backgroundHydrationPending(),
                raw.killSwitchActive()
        );
    }

    @GetMapping("/ops")
    public LiveTraderDtos.OperationalMonitorDto ops() {
        return operationalService.monitor();
    }

    /** Phase 232 — why auto paper did or did not execute (all gates visible). */
    @GetMapping("/execution-readiness")
    public LiveTraderDtos.ExecutionReadinessSnapshot executionReadiness() {
        return executionReadinessService.evaluate();
    }

    /** Phase 189 — portfolio orchestration state (active / queue / suppressed / replacement). */
    @GetMapping("/portfolio-state")
    public LiveTraderDtos.PortfolioStateDto portfolioState() {
        var tier1 = snapshotService.tier1();
        return portfolioOrchestrationService.refresh(tier1, marketHeartbeatService.heartbeat());
    }

    @PostMapping("/kill-switch")
    public LiveTraderDtos.KillSwitchResultDto killSwitch() {
        return safetyService.activateKillSwitch();
    }

    @PostMapping("/kill-switch/reset")
    public LiveTraderDtos.KillSwitchResultDto resetKillSwitch() {
        return safetyService.resetKillSwitch();
    }

    @PostMapping("/telegram/test")
    public LiveTraderDtos.TelegramTickResultDto testTelegram() {
        var tier1 = snapshotService.tier1();
        if (tier1.dominant() == null) {
            return new LiveTraderDtos.TelegramTickResultDto(false, "TEST", null, "no dominant");
        }
        return snapshotService.testTelegram(tier1.dominant());
    }
}
