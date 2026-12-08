package com.tradingbot.runtime;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.paper.ExecutionControlService;
import com.tradingbot.paper.PaperExecutionMode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties({RuntimeProfileProperties.class, LiveTraderRuntimeProperties.class})
public class RuntimeBootstrap {

    private final RuntimeProfileService runtimeProfile;
    private final RuntimeExecutionSafetyGuard safetyGuard;
    private final LiveTraderRuntimeState runtimeState;
    private final PaperExecutionProperties paperExecutionProperties;
    private final ExecutionControlService executionControl;

    @EventListener(ApplicationReadyEvent.class)
    void onReady() {
        safetyGuard.enforceOnStartup();
        applyConfiguredExecution();
        logStartupBanner();
        logPaperExecutionReadiness();
    }

    /**
     * A fresh process never enables paper or auto execution from profile flags.
     * Explicit activation is {@code PUT /api/live-trader/runtime/execution}.
     * Scanning is left as set at bean creation (off unless
     * {@code live-trader.scanning-on-startup=true}); it is not execution.
     */
    private void applyConfiguredExecution() {
        executionControl.disable();
        runtimeState.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                null,
                false,
                false,
                PaperExecutionMode.OFF,
                null,
                null
        ));
    }

    private void logStartupBanner() {
        var p = runtimeProfile.snapshot();
        log.info(
                """
                [RUNTIME]
                profile={}
                port={}
                ibkrPort={}
                execution={}
                integrity={}
                autoPaper={}
                liveExecution={}
                """,
                p.runtime(),
                p.port(),
                p.ibkrPort(),
                p.executionMode(),
                p.integrityMode(),
                p.autoPaperEnabled(),
                p.liveExecutionEnabled()
        );
    }

    private void logPaperExecutionReadiness() {
        var controls = runtimeState.snapshot();
        log.info(
                "[PAPER] researchEnabled={} autoPaperConfig={} allowsAutoPaper={} "
                        + "mode={} autoExecution={} simulatedFillsOnly={}",
                paperExecutionProperties.isResearchEnabled(),
                runtimeProfile.isAutoPaperEnabled(),
                runtimeProfile.allowsAutoPaper(),
                controls.executionMode(),
                controls.autoExecutionEnabled(),
                paperExecutionProperties.isSimulatedFillsOnly()
        );
    }
}
