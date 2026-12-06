package com.tradingbot.quotes;

import com.tradingbot.historical.CandleHistoryService;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.ibkr.SubscriptionManagerService;
import com.tradingbot.ibkr.stream.DynamicLiveStreamOrchestrator;
import com.tradingbot.ibkr.stream.LiveStreamTier;
import com.tradingbot.quotes.LiveQuoteDtos.QuoteDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Lightweight batched last-price quotes for visible symbols only. */
@Slf4j
@Service
@RequiredArgsConstructor
public class LiveQuoteService {

    private final IBKRClientService ibkrClientService;
    private final SubscriptionManagerService subscriptionManager;
    private final CandleHistoryService candleHistoryService;
    private final ObjectProvider<DynamicLiveStreamOrchestrator> streamOrchestratorProvider;

    private final ConcurrentHashMap<String, Double> referenceCloseCache = new ConcurrentHashMap<>();

    public Map<String, QuoteDto> getQuotes(List<String> symbols) {
        Map<String, QuoteDto> out = new LinkedHashMap<>();
        boolean streaming = ibkrClientService.isConnectedAndStreaming();
        long now = System.currentTimeMillis();

        for (String raw : symbols) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String sym = raw.trim().toUpperCase();
            DynamicLiveStreamOrchestrator orchestrator = streamOrchestratorProvider.getIfAvailable();
            if (orchestrator != null && orchestrator.isDynamicEnabled()) {
                LiveStreamTier tier = orchestrator.tierFor(sym);
                if (tier == LiveStreamTier.REALTIME) {
                    subscriptionManager.subscribeIfNeeded(sym);
                }
            } else {
                subscriptionManager.subscribeIfNeeded(sym);
            }

            Double last = ibkrClientService.getLastPrice(sym);
            Long tickMs = ibkrClientService.getLastTickEpochMs(sym);
            Double candle = last == null || last <= 0 ? lastCandleClose(sym) : null;
            QuotePriceSelection.Selection selected = QuotePriceSelection.select(
                    last, tickMs, candle, streaming, now);
            if (selected == null) {
                continue;
            }

            Double ref = resolveReferenceClose(sym);
            Double change = null;
            Double changePct = null;
            if (ref != null && ref > 0) {
                change = selected.price() - ref;
                changePct = (change / ref) * 100.0;
            }

            long ts = selected.tickEpochMs() != null && selected.tickEpochMs() > 0
                    ? selected.tickEpochMs() / 1000L
                    : 0L;

            out.put(sym, new QuoteDto(
                    round(selected.price()),
                    change != null ? round(change) : null,
                    changePct != null ? round(changePct) : null,
                    ibkrClientService.getLastVolume(sym),
                    ts,
                    selected.stale(),
                    selected.priceSource(),
                    ibkrClientService.isConnected()
            ));
        }
        return out;
    }

    private Double resolveReferenceClose(String sym) {
        Double cached = referenceCloseCache.get(sym);
        if (cached != null) {
            return cached;
        }
        Double ibkrRef = ibkrClientService.getReferenceClose(sym);
        if (ibkrRef != null && ibkrRef > 0) {
            referenceCloseCache.put(sym, ibkrRef);
            return ibkrRef;
        }
        Double hist = candleHistoryService.priorSessionClosePrice(sym).orElse(null);
        if (hist != null && hist > 0) {
            referenceCloseCache.put(sym, hist);
        }
        return hist;
    }

    private Double lastCandleClose(String sym) {
        return candleHistoryService.latestClosePrice(sym).orElse(null);
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
