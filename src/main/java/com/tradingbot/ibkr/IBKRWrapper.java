package com.tradingbot.ibkr;

import com.ib.client.Bar;
import com.ib.client.Decimal;
import com.ib.client.DefaultEWrapper;
import com.ib.client.TickAttrib;
import com.ib.client.Util;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class IBKRWrapper extends DefaultEWrapper {

    private final IBKRClientService clientService;
    private final HistoricalDataService historicalDataService;
    private final AtomicInteger marketDataSubscriptionNotes = new AtomicInteger(0);
    private final AtomicBoolean marketDataSubscriptionNoteLogged = new AtomicBoolean(false);
    private final AtomicBoolean tickerCapNoteLogged = new AtomicBoolean(false);
    private final AtomicBoolean competingSessionNoteLogged = new AtomicBoolean(false);

    public IBKRWrapper(IBKRClientService clientService, HistoricalDataService historicalDataService) {
        this.clientService = clientService;
        this.historicalDataService = historicalDataService;
    }

    @Override
    public void connectAck() {
        clientService.onConnected();
    }

    @Override
    public void connectionClosed() {
        log.warn("IBKR connection closed");
        clientService.onDisconnected();
    }

    @Override
    public void nextValidId(int orderId) {
        log.info("IBKR nextValidId={}", orderId);
        clientService.onNextValidId(orderId);
    }

    @Override
    public void managedAccounts(String accountsList) {
        log.info("IBKR managedAccounts received");
        clientService.onManagedAccounts(accountsList);
    }

    @Override
    public void orderStatus(int orderId, String status, Decimal filled, Decimal remaining,
                            double avgFillPrice, long permId, int parentId, double lastFillPrice,
                            int clientId, String whyHeld, double mktCapPrice) {
        clientService.onOrderStatus(orderId, status);
        if ("Filled".equalsIgnoreCase(status) && avgFillPrice > 0) {
            clientService.onOrderFilled(orderId, avgFillPrice, permId);
        }
    }

    @Override
    public void error(int id, long errorTime, int errorCode, String errorMsg, String advancedOrderRejectJson) {
        handleError(id, errorCode, errorMsg);
    }

    @Override
    public void error(Exception e) {
        log.error("IBKR exception", e);
    }

    @Override
    public void error(String str) {
        log.error("IBKR error: {}", str);
    }

    private void handleError(int id, int errorCode, String errorMsg) {
        if (errorCode == 2104 || errorCode == 2106 || errorCode == 2158) {
            log.debug("IBKR info [{}]: {}", errorCode, errorMsg);
            if (errorCode == 2104 || errorCode == 2106) {
                clientService.onMarketDataFarmHealthy();
            }
            return;
        }
        if (errorCode == 101 && errorMsg != null && errorMsg.toLowerCase().contains("max number of tickers")) {
            log.debug("IBKR ticker cap [{}] id={}: {}", errorCode, id, errorMsg);
            if (tickerCapNoteLogged.compareAndSet(false, true)) {
                log.warn(
                        "IBKR max concurrent tickers reached (code 101) — live streams capped; "
                                + "lower ibkr.max-live-streams or reduce subscribeLive symbols"
                );
            }
            clientService.onMaxTickersReached();
            return;
        }
        if (errorCode == 10089 || errorCode == 10167) {
            int n = marketDataSubscriptionNotes.incrementAndGet();
            log.debug("IBKR market data note [{}] id={} (#{}): {}", errorCode, id, n, errorMsg);
            if (marketDataSubscriptionNoteLogged.compareAndSet(false, true)) {
                log.info(
                        "IBKR: no live market-data subscription for some symbols — using delayed quotes "
                                + "(codes 10089/10167). Evolution uses ibkr.market-data-type=3; enable "
                                + "'Delayed market data' in TWS API settings, or set type=1 with live subs."
                );
            }
            return;
        }
        if (errorCode == 10168) {
            clientService.onMarketDataEntitlementError(id, errorMsg);
            return;
        }
        if (errorCode == 10197 || isSessionIpConflict(errorCode, errorMsg)) {
            log.debug("IBKR session conflict [{}] id={}: {}", errorCode, id, errorMsg);
            if (competingSessionNoteLogged.compareAndSet(false, true)) {
                log.warn(
                        "IBKR historical/session conflict (code {}): {} — this is NOT multiple API clients; "
                                + "IBKR allows many API connections to one TWS. It usually means a second brokerage "
                                + "login (TWS and Gateway both open, IBKR mobile, Client Portal, or saved profile "
                                + "paper-gateway on :4002 while TWS runs on :7497). Use one login only; align "
                                + "ibkr.port and data/broker-last-profile.txt with that process.",
                        errorCode, errorMsg
                );
            }
            if (clientService.isDailyHistoricalRequest(id) || historicalDataService.isHistoricalRequest(id)) {
                clientService.onHistoricalFailed(id);
            }
            return;
        }
        if (clientService.isDailyHistoricalRequest(id) || historicalDataService.isHistoricalRequest(id)) {
            log.warn("IBKR historical data error [{}]: {}", errorCode, errorMsg);
            clientService.onHistoricalFailed(id);
            return;
        }
        if (errorCode == 326) {
            log.warn("IBKR error id={} code={}: {}", id, errorCode, errorMsg);
            clientService.onClientIdInUse();
            return;
        }
        if (errorCode == 502) {
            log.warn("IBKR not connected (TWS/Gateway offline?): {}", errorMsg);
            clientService.onDisconnected();
            return;
        }
        // Harmless: cancel/unsubscribe for a tickerId IBKR no longer tracks (stream rotation / reconnect)
        if (errorCode == 300 && errorMsg != null && errorMsg.contains("Can't find EId")) {
            log.debug("IBKR stale ticker id={}: {}", id, errorMsg);
            return;
        }
        log.warn("IBKR error id={} code={}: {}", id, errorCode, errorMsg);
    }

    private static boolean isSessionIpConflict(int errorCode, String errorMsg) {
        if (errorMsg == null) {
            return false;
        }
        String lower = errorMsg.toLowerCase();
        return errorCode == 162
                || lower.contains("different ip address")
                || lower.contains("competing live session");
    }

    @Override
    public void historicalData(int reqId, Bar bar) {
        clientService.onHistoricalBar(reqId, bar);
    }

    @Override
    public void historicalDataEnd(int reqId, String startDateStr, String endDateStr) {
        log.info("IBKR historicalDataEnd reqId={} start={} end={}", reqId, startDateStr, endDateStr);
        clientService.onHistoricalDataEnd(reqId);
    }

    @Override
    public void tickPrice(int tickerId, int field, double price, TickAttrib attribs) {
        clientService.onTickPrice(tickerId, field, price);
    }

    @Override
    public void tickSize(int tickerId, int field, Decimal size) {
        if (size != null && !Util.StringIsEmpty(size.toString())) {
            clientService.onTickSize(tickerId, field, size.value().doubleValue());
        }
    }
}
