package com.tradingbot.paper;

import com.ib.client.Contract;
import com.ib.client.Decimal;
import com.ib.client.EClientSocket;
import com.ib.client.Order;
import com.ib.client.OrderCancel;
import com.ib.client.Types;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.models.PaperExecutionRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaperOrderPlacementService {

    private final IBKRClientService ibkrClientService;
    private final PaperExecutionProperties properties;
    private final BrokerOrderGate brokerOrderGate;

    public PlacementResult placeMarketSell(PaperExecutionRecord record, int quantity) {
        return placeSell(record, quantity, null);
    }

    public PlacementResult placeLimitSell(PaperExecutionRecord record, int quantity, BigDecimal limitPrice) {
        if (limitPrice == null || limitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return PlacementResult.failed("Invalid limit price");
        }
        return placeSell(record, quantity, limitPrice);
    }

    public PlacementResult cancelOrder(int orderId) {
        if (!ibkrClientService.isReadyForOrders()) {
            return PlacementResult.failed("IBKR API not ready (awaiting nextValidId)");
        }
        EClientSocket client = ibkrClientService.getApiClient();
        if (client == null || !client.isConnected()) {
            return PlacementResult.failed("IBKR client disconnected");
        }
        client.cancelOrder(orderId, new OrderCancel());
        log.info("Paper order cancel requested orderId={}", orderId);
        return PlacementResult.submitted(orderId, 0L);
    }

    public PlacementResult placeOneShareBuy(PaperExecutionRecord record) {
        PlacementResult result = submit(
                record.getSymbol(),
                marketBuyOrder(properties.getFixedQuantity()),
                "entry");
        if (result.success()) {
            log.info("Paper research order placed symbol={} orderId={} qty={}",
                    record.getSymbol(), result.orderId(), properties.getFixedQuantity());
        }
        return result;
    }

    private Contract stockContract(String symbol) {
        Contract c = new Contract();
        c.symbol(symbol.toUpperCase());
        c.secType(Types.SecType.STK.name());
        c.currency("USD");
        c.exchange("SMART");
        c.primaryExch("NASDAQ");
        return c;
    }

    private PlacementResult placeSell(PaperExecutionRecord record, int quantity, BigDecimal limitPrice) {
        if (quantity <= 0) {
            return PlacementResult.failed("Invalid sell quantity");
        }
        Order order = limitPrice != null
                ? limitSellOrder(quantity, limitPrice)
                : marketSellOrder(quantity);
        PlacementResult result = submit(record.getSymbol(), order, "exit");
        if (result.success()) {
            log.info("Paper exit order placed symbol={} orderId={} qty={} type={}",
                    record.getSymbol(), result.orderId(), quantity, limitPrice != null ? "LMT" : "MKT");
        }
        return result;
    }

    /**
     * Admission and the in-flight count share {@link BrokerOrderGate}'s boundary lock
     * with kill activation. {@code placeOrder} runs only after that count is raised.
     * Kill activation waits for this call to return, then cancels the tracked id.
     * A fill IBKR has already accepted is not reversed by that cancel.
     */
    private PlacementResult submit(String symbol, Order order, String kind) {
        BrokerOrderGate.Decision admitted = brokerOrderGate.beginBrokerSubmission();
        if (!admitted.allowed()) {
            return PlacementResult.failed(admitted.reason());
        }
        boolean sent = false;
        Integer orderId = null;
        try {
            if (!ibkrClientService.isReadyForOrders()) {
                return PlacementResult.failed("IBKR API not ready (awaiting nextValidId)");
            }
            EClientSocket client = ibkrClientService.getApiClient();
            if (client == null || !client.isConnected()) {
                return PlacementResult.failed("IBKR client disconnected");
            }
            orderId = ibkrClientService.allocateOrderId();
            long t0 = System.currentTimeMillis();
            client.placeOrder(orderId, stockContract(symbol), order);
            sent = true;
            log.debug("Broker {} order submitted symbol={} orderId={}", kind, symbol, orderId);
            return PlacementResult.submitted(orderId, System.currentTimeMillis() - t0);
        } finally {
            brokerOrderGate.finishBrokerSubmission(sent ? orderId : null, sent);
        }
    }

    private Order marketBuyOrder(int qty) {
        return buyOrder(qty, properties.getOrderType(), null);
    }

    private Order marketSellOrder(int qty) {
        return sellOrder(qty, "MKT", null);
    }

    private Order limitSellOrder(int qty, BigDecimal limitPrice) {
        return sellOrder(qty, "LMT", limitPrice);
    }

    private Order buyOrder(int qty, String orderType, BigDecimal limit) {
        Order order = new Order();
        order.action(Types.Action.BUY.name());
        order.orderType(orderType);
        order.totalQuantity(Decimal.get(qty));
        if (limit != null) {
            order.lmtPrice(limit.doubleValue());
        }
        order.tif("DAY");
        order.transmit(true);
        return order;
    }

    private Order sellOrder(int qty, String orderType, BigDecimal limit) {
        Order order = new Order();
        order.action(Types.Action.SELL.name());
        order.orderType(orderType);
        order.totalQuantity(Decimal.get(qty));
        if (limit != null) {
            order.lmtPrice(limit.doubleValue());
        }
        order.tif("DAY");
        order.transmit(true);
        return order;
    }

    public record PlacementResult(
            boolean success,
            String error,
            Integer orderId,
            Long latencyMs
    ) {
        static PlacementResult submitted(int orderId, long latencyMs) {
            return new PlacementResult(true, null, orderId, latencyMs);
        }

        static PlacementResult failed(String error) {
            return new PlacementResult(false, error, null, null);
        }
    }
}
