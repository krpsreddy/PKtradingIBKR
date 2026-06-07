package com.tradingbot.paper;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.quotes.LiveQuoteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivePositionViewServiceTest {

    @Mock
    LiveQuoteService liveQuoteService;
    @Mock
    IBKRClientService ibkrClientService;

    @InjectMocks
    ActivePositionViewService service;

    @Test
    void enrich_usesFillForDisplayEntryAndPnL() {
        PaperExecutionRecord record = PaperExecutionRecord.builder()
                .id(1L)
                .symbol("AAPL")
                .regime("COMPRESSION_RELEASE")
                .status(PaperExecutionStatus.OPEN)
                .entryPrice(new BigDecimal("324.27"))
                .limitEntryPrice(new BigDecimal("324.27"))
                .fillPrice(new BigDecimal("324.10"))
                .quantity(1)
                .filledAt(Instant.parse("2026-05-01T14:00:00Z"))
                .build();

        when(ibkrClientService.getLastPrice("AAPL")).thenReturn(307.11);

        PaperExecutionDtos.PaperExecutionRecordDto dto = service.enrich(record);

        assertEquals(0, new BigDecimal("324.10").compareTo(dto.getEntryPrice()));
        assertEquals("FILL", dto.getEntryPriceSource());
        assertEquals(0, new BigDecimal("307.11").compareTo(dto.getCurrentPrice()));
        assertNotNull(dto.getUnrealizedPnL());
        assertEquals(0, new BigDecimal("-16.99").compareTo(dto.getUnrealizedPnL()));
        assertNotNull(dto.getUnrealizedPnLPercent());
        assertEquals(0, new BigDecimal("-5.24").compareTo(dto.getUnrealizedPnLPercent()));
        assertNotNull(dto.getEntryTimestamp());
    }
}
