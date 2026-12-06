package com.tradingbot.paper;

import com.ib.client.Contract;
import com.ib.client.EClientSocket;
import com.ib.client.Order;
import com.tradingbot.api.dto.PaperProbeRequest;
import com.tradingbot.bearishassist.BearishAssistMode;
import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.config.IBKRProperties;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.dataintegrity.ExecutionSafetyIntegrator;
import com.tradingbot.execution.paperintelligence.simulation.PaperExecutionIntelligenceCoordinator;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.intelligence.live.BackgroundHydrationOrchestrator;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.livetrader.execution.ExecutionSafetyService;
import com.tradingbot.livetrader.execution.ExecutionTelemetryService;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.paper.PaperOrderPlacementService.PlacementResult;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import com.tradingbot.runtime.RuntimeExecutionSafetyGuard;
import com.tradingbot.runtime.RuntimeProfileService;
import com.tradingbot.runtime.RuntimeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrokerOrderSafetyTest {

    @Mock
    private BackgroundHydrationOrchestrator hydration;
    @Mock
    private BearishAssistService bearishAssist;
    @Mock
    private RuntimeProfileService profile;
    @Mock
    private IBKRClientService ibkr;
    @Mock
    private EClientSocket socket;
    @Mock
    private PaperExecutionRecordRepository repository;
    @Mock
    private ObjectProvider<PaperExecutionResearchService> researchProvider;
    @Mock
    private ExecutionSafetyIntegrator dataIntegrity;
    @Mock
    private ExecutionTelemetryService telemetry;
    @Mock
    private PaperExecutionIntelligenceCoordinator simulatedFills;
    @Mock
    private PaperExecutionPolicyService policy;

    private PaperExecutionProperties properties;
    private LiveTraderRuntimeState runtime;
    private PaperExecutionStateService paperState;
    private BrokerOrderGate gate;
    private ExecutionControlService control;
    private PaperOrderPlacementService placement;

    @BeforeEach
    void setUp() {
        lenient().when(profile.isLiveRuntime()).thenReturn(false);
        properties = new PaperExecutionProperties();
        properties.getResearch().setEnabled(true);
        properties.setSimulatedFillsOnly(false);
        properties.setIntelligenceEnabled(false);
        runtime = new LiveTraderRuntimeState(hydration, bearishAssist, new RuntimeExecutionSafetyGuard(profile));
        paperState = new PaperExecutionStateService(properties);
        IBKRProperties ibkrProperties = new IBKRProperties();
        ibkrProperties.setPort(7497);
        IbkrGatewaySafetyService gateway = new IbkrGatewaySafetyService(ibkrProperties, ibkr);
        gate = new BrokerOrderGate(runtime, paperState, properties, profile, ibkr, gateway);
        placement = new PaperOrderPlacementService(ibkr, properties, gate);
        control = new ExecutionControlService(
                runtime, paperState, bearishAssist, new RuntimeExecutionSafetyGuard(profile), gate, placement);
    }

    @Test
    void paperPortWithVerifiedLiveAccountIsRejected() {
        lenient().when(ibkr.isConnected()).thenReturn(true);
        when(ibkr.managedAccountList()).thenReturn("U123456");

        assertThrows(IllegalStateException.class, () -> control.enablePaperResearch());
        assertBothOff();

        runtime.applyExplicitExecution(PaperExecutionMode.PAPER_RESEARCH);
        paperState.setMode(PaperExecutionMode.PAPER_RESEARCH);
        PlacementResult result = placement.placeOneShareBuy(order("AAPL"));

        assertFalse(result.success());
        assertTrue(result.error().contains("live"));
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void unverifiedAccountIdentityIsRejected() {
        lenient().when(ibkr.isConnected()).thenReturn(true);
        when(ibkr.managedAccountList()).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> control.enablePaperResearch());
        assertTrue(ex.getMessage().contains("unverified"));
        assertBothOff();

        runtime.applyExplicitExecution(PaperExecutionMode.PAPER_RESEARCH);
        paperState.setMode(PaperExecutionMode.PAPER_RESEARCH);
        PlacementResult result = placement.placeOneShareBuy(order("AAPL"));
        assertFalse(result.success());
        assertTrue(result.error().contains("unverified"));
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void verifiedPaperAccountCanPlaceOnlyAfterExplicitEnable() {
        connectedPaperPort();
        when(ibkr.managedAccountList()).thenReturn("DU12345");
        when(ibkr.isReadyForOrders()).thenReturn(true);
        when(ibkr.getApiClient()).thenReturn(socket);
        when(socket.isConnected()).thenReturn(true);
        when(ibkr.allocateOrderId()).thenReturn(11);

        PlacementResult before = placement.placeOneShareBuy(order("AAPL"));
        assertFalse(before.success());
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));

        control.enablePaperResearch();
        assertEquals(PaperExecutionMode.PAPER_RESEARCH, control.sharedMode());
        assertEquals(control.sharedMode(), runtime.getExecutionMode());
        assertEquals(control.sharedMode(), paperState.getMode());

        PlacementResult after = placement.placeOneShareBuy(order("AAPL"));
        assertTrue(after.success());
        verify(socket).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void simulatedFillsNeverCallPlaceOrder() {
        properties.setSimulatedFillsOnly(true);
        properties.setIntelligenceEnabled(true);
        control.enablePaperResearch();

        PlacementResult result = placement.placeOneShareBuy(order("AAPL"));

        assertFalse(result.success());
        assertTrue(result.error().contains("Simulated fills"));
        verify(ibkr, never()).getApiClient();
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void simulatedFillsWithIntelligenceDisabledStillAvoidBrokerOrders() {
        properties.setSimulatedFillsOnly(true);
        properties.setIntelligenceEnabled(false);
        control.enablePaperResearch();
        when(profile.getRuntimeType()).thenReturn(RuntimeType.PAPER);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findTopBySymbolAndRegimeAndSubmittedAtAfterOrderBySubmittedAtDesc(any(), any(), any()))
                .thenReturn(Optional.empty());
        when(simulatedFills.executeSimulatedEntry(any(), any(), any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        PaperOrderPlacementService placementMock = mock(PaperOrderPlacementService.class);
        PaperExecutionResearchService research = research(placementMock);

        research.submitProbe(new PaperProbeRequest(
                "AAPL", "EARLY_EXPANSION", "TEST", null, 1, 1, 1), mock(LiveTraderDtos.RankedOpportunityDto.class));

        verify(simulatedFills).executeSimulatedEntry(any(), any(), any());
        verify(placementMock, never()).placeOneShareBuy(any());
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void killSwitchBeforeProbeSubmitsNoOrder() {
        connectedPaperPort();
        when(ibkr.managedAccountList()).thenReturn("DU12345");
        control.enablePaperResearch();
        control.engageKillSwitch();
        when(profile.getRuntimeType()).thenReturn(RuntimeType.PAPER);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        PaperOrderPlacementService placementMock = mock(PaperOrderPlacementService.class);

        PaperExecutionRecord record = research(placementMock).submitProbe(
                new PaperProbeRequest("AAPL", "EARLY_EXPANSION", "TEST", null, 1, 1, 1));

        assertEquals(PaperExecutionStatus.BLOCKED, record.getStatus());
        verify(placementMock, never()).placeOneShareBuy(any());
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void killDuringPlaceOrderCancelsOnlyTheTrackedOrderAndBlocksTheNext() throws Exception {
        connectedPaperPort();
        when(ibkr.managedAccountList()).thenReturn("DU12345");
        when(ibkr.isReadyForOrders()).thenReturn(true);
        when(ibkr.getApiClient()).thenReturn(socket);
        when(socket.isConnected()).thenReturn(true);
        when(ibkr.allocateOrderId()).thenReturn(44);
        control.enablePaperResearch();

        java.util.concurrent.CountDownLatch entered = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        org.mockito.Mockito.doAnswer(invocation -> {
            entered.countDown();
            if (!release.await(3, java.util.concurrent.TimeUnit.SECONDS)) {
                throw new IllegalStateException("placeOrder was not released");
            }
            return null;
        }).when(socket).placeOrder(anyInt(), any(Contract.class), any(Order.class));

        java.util.concurrent.atomic.AtomicReference<PlacementResult> first = new java.util.concurrent.atomic.AtomicReference<>();
        Thread placer = new Thread(() -> first.set(placement.placeOneShareBuy(order("MSFT"))));
        placer.start();
        assertTrue(entered.await(2, java.util.concurrent.TimeUnit.SECONDS));

        ExecutionSafetyService safety = new ExecutionSafetyService(
                runtime, ibkr, researchProvider, repository, dataIntegrity, properties, control, placement);
        Thread killer = new Thread(safety::activateKillSwitch);
        killer.start();
        long deadline = System.currentTimeMillis() + 2000;
        while (!runtime.isKillSwitchActive() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertTrue(runtime.isKillSwitchActive());

        PlacementResult second = placement.placeOneShareBuy(order("IBM"));
        assertFalse(second.success());
        assertTrue(second.error().contains("Kill switch"));

        release.countDown();
        placer.join(3000);
        killer.join(3000);
        assertFalse(placer.isAlive());
        assertFalse(killer.isAlive());
        assertTrue(first.get().success());
        assertBothOff();
        verify(socket).placeOrder(anyInt(), any(Contract.class), any(Order.class));
        verify(socket).cancelOrder(org.mockito.ArgumentMatchers.eq(44), any());
    }

    @Test
    void disableDuringPlaceOrderCancelsTheTrackedOrderAndLeavesKillOff() throws Exception {
        connectedPaperPort();
        when(ibkr.managedAccountList()).thenReturn("DU12345");
        when(ibkr.isReadyForOrders()).thenReturn(true);
        when(ibkr.getApiClient()).thenReturn(socket);
        when(socket.isConnected()).thenReturn(true);
        when(ibkr.allocateOrderId()).thenReturn(44);
        control.enablePaperResearch();

        java.util.concurrent.CountDownLatch entered = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        org.mockito.Mockito.doAnswer(invocation -> {
            entered.countDown();
            if (!release.await(3, java.util.concurrent.TimeUnit.SECONDS)) {
                throw new IllegalStateException("placeOrder was not released");
            }
            return null;
        }).when(socket).placeOrder(anyInt(), any(Contract.class), any(Order.class));

        java.util.concurrent.atomic.AtomicReference<PlacementResult> first = new java.util.concurrent.atomic.AtomicReference<>();
        Thread placer = new Thread(() -> first.set(placement.placeOneShareBuy(order("MSFT"))));
        placer.start();
        assertTrue(entered.await(2, java.util.concurrent.TimeUnit.SECONDS));

        Thread disabler = new Thread(control::disable);
        disabler.start();
        long deadline = System.currentTimeMillis() + 2000;
        while (runtime.isAutoExecutionEnabled() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertFalse(runtime.isAutoExecutionEnabled());
        assertFalse(runtime.isKillSwitchActive());

        PlacementResult second = placement.placeOneShareBuy(order("IBM"));
        assertFalse(second.success());
        assertTrue(second.error().contains("not explicitly enabled"));

        release.countDown();
        placer.join(3000);
        disabler.join(3000);
        assertFalse(placer.isAlive());
        assertFalse(disabler.isAlive());
        assertTrue(first.get().success());
        assertBothOff();
        assertFalse(runtime.isKillSwitchActive());
        verify(socket).cancelOrder(org.mockito.ArgumentMatchers.eq(44), any());
        verify(bearishAssist, never()).setMode(any());
    }

    @Test
    void killSwitchClearsBothStoresAndPutAssistAndResetDoesNotRestoreExecution() {
        connectedPaperPort();
        when(ibkr.managedAccountList()).thenReturn("DU12345");
        control.enablePaperResearch();
        control.enablePaperResearch();
        gate.markSubmitted(55);

        when(repository.findByStatusInOrderBySubmittedAtDesc(anyList())).thenAnswer(invocation -> {
            List<PaperExecutionStatus> statuses = invocation.getArgument(0);
            if (statuses.contains(PaperExecutionStatus.SUBMITTED)) {
                return List.of(orderWith(42, PaperExecutionStatus.SUBMITTED, null, null));
            }
            return List.of(
                    orderWith(77, PaperExecutionStatus.FILLED, null, null),
                    orderWith(null, PaperExecutionStatus.OPEN, 99, OrderLifecycleStatus.SUBMITTED.name())
            );
        });
        when(placementLike().cancelOrder(anyInt())).thenReturn(new PlacementResult(true, null, 1, 0L));
        ExecutionSafetyService safety = killSwitchService();

        safety.activateKillSwitch();

        assertBothOff();
        assertEquals(PaperExecutionMode.OFF, control.sharedMode());
        verify(bearishAssist).setMode(BearishAssistMode.LONG_ONLY);
        verify(placementLike()).cancelOrder(55);
        verify(placementLike()).cancelOrder(42);
        verify(placementLike()).cancelOrder(99);
        verify(placementLike(), never()).cancelOrder(77);

        safety.resetKillSwitch();
        assertBothOff();
        assertFalse(runtime.isKillSwitchActive());
        assertEquals(PaperExecutionMode.OFF, control.sharedMode());
    }

    @Test
    void entryAndExitPathsRejectWhileKillSwitchIsActive() {
        connectedPaperPort();
        when(ibkr.managedAccountList()).thenReturn("DU12345");
        control.enablePaperResearch();
        control.engageKillSwitch();

        assertFalse(placement.placeOneShareBuy(order("AAPL")).success());
        assertFalse(placement.placeMarketSell(order("AAPL"), 1).success());
        assertFalse(placement.placeLimitSell(order("AAPL"), 1, java.math.BigDecimal.ONE).success());
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void statusViewsAgreeAcrossEnableDisableKillAndReset() {
        connectedPaperPort();
        when(ibkr.managedAccountList()).thenReturn("DU12345");
        assertEquals(PaperExecutionMode.OFF, control.sharedMode());

        control.enablePaperResearch();
        assertAgreement(PaperExecutionMode.PAPER_RESEARCH);
        control.disable();
        control.disable();
        assertAgreement(PaperExecutionMode.OFF);
        control.engageKillSwitch();
        assertAgreement(PaperExecutionMode.OFF);
        control.releaseKillSwitch();
        assertAgreement(PaperExecutionMode.OFF);
    }

    @Test
    void liveProfileActivationLeavesBothStoresOff() {
        when(profile.isLiveRuntime()).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> control.enablePaperResearch());
        assertBothOff();
        assertEquals(PaperExecutionMode.OFF, control.sharedMode());
    }

    @Test
    void aggregateRuntimeUpdateStillCannotEnableExecution() {
        runtime.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                null, null, true, PaperExecutionMode.PAPER_RESEARCH, null, null));

        assertBothOff();
        assertFalse(placement.placeOneShareBuy(order("AAPL")).success());
        verify(socket, never()).placeOrder(anyInt(), any(Contract.class), any(Order.class));
    }

    @Test
    void accountCodesDoNotTreatAPaperPortAsIdentity() {
        assertEquals(IbkrAccountIdentity.Environment.VERIFIED_PAPER, IbkrAccountIdentity.classify("DU1"));
        assertEquals(IbkrAccountIdentity.Environment.LIVE_ACCOUNT, IbkrAccountIdentity.classify("DU1,U2"));
        assertEquals(IbkrAccountIdentity.Environment.UNVERIFIED, IbkrAccountIdentity.classify("  "));
        assertEquals(IbkrAccountIdentity.Environment.UNVERIFIED, IbkrAccountIdentity.classify(null));
    }

    private void assertAgreement(PaperExecutionMode expected) {
        assertEquals(expected, runtime.getExecutionMode());
        assertEquals(expected, paperState.getMode());
        assertEquals(expected, control.sharedMode());
    }

    private void assertBothOff() {
        assertEquals(PaperExecutionMode.OFF, runtime.getExecutionMode());
        assertFalse(runtime.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.OFF, paperState.getMode());
    }

    private void connectedPaperPort() {
        when(ibkr.isConnected()).thenReturn(true);
    }

    private IbkrGatewaySafetyService gateWay() {
        IBKRProperties ibkrProperties = new IBKRProperties();
        ibkrProperties.setPort(7497);
        return new IbkrGatewaySafetyService(ibkrProperties, ibkr);
    }

    private PaperExecutionResearchService research(PaperOrderPlacementService orders) {
        return new PaperExecutionResearchService(
                paperState,
                properties,
                gateWay(),
                orders,
                repository,
                mock(PaperExecutionMetricsService.class),
                telemetry,
                mock(ExecutionSafetyService.class),
                simulatedFills,
                profile,
                policy,
                gate
        );
    }

    private PaperExecutionRecord order(String symbol) {
        return PaperExecutionRecord.builder().symbol(symbol).quantity(1).build();
    }

    private PaperExecutionRecord orderWith(Integer entryId, PaperExecutionStatus status, Integer exitId, String exitStatus) {
        return PaperExecutionRecord.builder()
                .symbol("AAPL")
                .ibkrOrderId(entryId)
                .status(status)
                .exitIbkrOrderId(exitId)
                .exitOrderStatus(exitStatus)
                .build();
    }

    private PaperOrderPlacementService placementDelegate;

    private PaperOrderPlacementService placementLike() {
        if (placementDelegate == null) {
            placementDelegate = mock(PaperOrderPlacementService.class);
        }
        return placementDelegate;
    }

    private ExecutionSafetyService killSwitchService() {
        return new ExecutionSafetyService(
                runtime,
                ibkr,
                researchProvider,
                repository,
                dataIntegrity,
                properties,
                control,
                placementLike()
        );
    }
}
