package com.tradingbot.livetrader;

import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.intelligence.live.BackgroundHydrationOrchestrator;
import com.tradingbot.intelligence.live.HydrationControlsDto;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.runtime.RuntimeExecutionSafetyGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Phase 185/188 — in-memory runtime controls (operational app, not research UI). */
@Component
@RequiredArgsConstructor
public class LiveTraderRuntimeState {

    private final BackgroundHydrationOrchestrator hydrationOrchestrator;
    private final BearishAssistService bearishAssistService;
    private final RuntimeExecutionSafetyGuard runtimeSafetyGuard;

    /** Fresh process starts off unless live-trader.scanning-on-startup=true. PUT /api/live-trader/runtime/scanning also turns it on. */
    private final AtomicBoolean scanningEnabled = new AtomicBoolean(false);
    private final AtomicBoolean telegramEnabled = new AtomicBoolean(false);
    private final AtomicBoolean autoExecutionEnabled = new AtomicBoolean(false);
    private final AtomicBoolean killSwitchActive = new AtomicBoolean(false);
    private final AtomicReference<PaperExecutionMode> executionMode =
            new AtomicReference<>(PaperExecutionMode.OFF);

    /**
     * Optional startup default for the scanner only (live-trader.scanning-on-startup, default false).
     * It never touches execution mode, auto-execution, Telegram or the kill switch, which always start
     * off/disabled. A set kill switch is not persisted, so it cannot be bypassed here.
     */
    @Value("${live-trader.scanning-on-startup:false}")
    private boolean scanningOnStartup;

    @PostConstruct
    void applyScanningStartupDefault() {
        if (scanningOnStartup) {
            scanningEnabled.set(true);
        }
    }

    public boolean isScanningEnabled() {
        return scanningEnabled.get() && !killSwitchActive.get();
    }

    public boolean isTelegramEnabled() {
        return telegramEnabled.get();
    }

    public boolean isAutoExecutionEnabled() {
        return autoExecutionEnabled.get() && !killSwitchActive.get();
    }

    public boolean isKillSwitchActive() {
        return killSwitchActive.get();
    }

    public PaperExecutionMode getExecutionMode() {
        return executionMode.get();
    }

    public void apply(LiveTraderDtos.SetRuntimeControlsRequest req) {
        if (req == null) return;
        runtimeSafetyGuard.validateRuntimeControlUpdate(req.executionMode(), req.autoExecutionEnabled());
        // The aggregate runtime update may turn scanning off. Only the dedicated
        // scanning endpoint may turn it on.
        if (Boolean.FALSE.equals(req.scanningEnabled())) {
            scanningEnabled.set(false);
        }
        if (req.telegramEnabled() != null) telegramEnabled.set(req.telegramEnabled());
        // Aggregate updates may turn execution off. They cannot turn it on.
        if (Boolean.FALSE.equals(req.autoExecutionEnabled())) {
            autoExecutionEnabled.set(false);
        }
        if (req.executionMode() == PaperExecutionMode.OFF) {
            executionMode.set(PaperExecutionMode.OFF);
            autoExecutionEnabled.set(false);
        }
        if (req.backgroundHydrationEnabled() != null) {
            hydrationOrchestrator.setEnabled(req.backgroundHydrationEnabled());
        }
        // The aggregate update may turn PUT assist off. Only the dedicated
        // bearish-assist endpoint may turn it on.
        if (req.bearishAssistMode() == com.tradingbot.bearishassist.BearishAssistMode.LONG_ONLY) {
            bearishAssistService.setMode(com.tradingbot.bearishassist.BearishAssistMode.LONG_ONLY);
        }
    }

    /**
     * Changes only the PUT assist mode. A null or full-short value stays LONG_ONLY.
     */
    public void setBearishAssistMode(com.tradingbot.bearishassist.BearishAssistMode mode) {
        bearishAssistService.setMode(mode);
    }

    /**
     * Changes only the scanning flag. Does not change execution mode, auto-execution,
     * Telegram, the kill switch, paper mode, or broker connectivity.
     */
    /**
     * Explicit paper-execution change. {@code PAPER_RESEARCH} also enables auto execution.
     * {@code OFF} clears both. Live runtime and an active kill switch cannot enable it.
     */
    public void applyExplicitExecution(PaperExecutionMode requested) {
        PaperExecutionMode mode = runtimeSafetyGuard.explicitExecutionMode(requested);
        if (mode != PaperExecutionMode.OFF && killSwitchActive.get()) {
            throw new IllegalStateException("Kill switch is active; execution stays off");
        }
        executionMode.set(mode);
        autoExecutionEnabled.set(mode == PaperExecutionMode.PAPER_RESEARCH);
    }

    public void setScanningEnabled(boolean enabled) {
        if (enabled && killSwitchActive.get()) {
            throw new IllegalStateException("Kill switch is active; scanning stays off");
        }
        scanningEnabled.set(enabled);
    }

    public void activateKillSwitch() {
        killSwitchActive.set(true);
        scanningEnabled.set(false);
        autoExecutionEnabled.set(false);
        executionMode.set(PaperExecutionMode.OFF);
    }

    public void resetKillSwitch() {
        killSwitchActive.set(false);
    }

    public LiveTraderDtos.RuntimeControlsDto snapshot() {
        HydrationControlsDto hydration = hydrationOrchestrator.controlsSnapshot();
        return new LiveTraderDtos.RuntimeControlsDto(
                scanningEnabled.get(),
                telegramEnabled.get(),
                autoExecutionEnabled.get(),
                executionMode.get(),
                bearishAssistService.getMode(),
                hydration.enabled(),
                hydration.pendingJobs(),
                killSwitchActive.get()
        );
    }
}
