package com.tradingbot.paper;

import com.tradingbot.alerts.TelegramAlertService;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionEntryAlertServiceTest {

    @Mock
    TelegramAlertService telegramAlertService;
    @Mock
    PaperExecutionRecordRepository repository;
    @Mock
    LiveTraderRuntimeState runtimeState;

    @InjectMocks
    ExecutionEntryAlertService service;

    @Test
    void formatEntryMessage_paperIncludesFillAndStrategy() {
        PaperExecutionRecord r = PaperExecutionRecord.builder()
                .symbol("TEAM")
                .regime("COMPRESSION_RELEASE")
                .executionMode(PaperExecutionMode.PAPER_RESEARCH)
                .quantity(10)
                .convictionScore(65)
                .build();

        String msg = ExecutionEntryAlertService.formatEntryMessage(r, new BigDecimal("51.23"), 65);

        assertTrue(msg.contains("🟢 PAPER ENTRY"));
        assertTrue(msg.contains("TEAM"));
        assertTrue(msg.contains("Qty 10"));
        assertTrue(msg.contains("51.23"));
        assertTrue(msg.contains("Conviction:\n65"));
        assertTrue(msg.contains("Persistence:\n65"));
        assertTrue(msg.contains("Compression release"));
    }

    @Test
    void onPositionOpened_sendsOnceAndMarksFlag() {
        PaperExecutionRecord record = PaperExecutionRecord.builder()
                .id(1L)
                .symbol("TEAM")
                .regime("COMPRESSION_RELEASE")
                .executionMode(PaperExecutionMode.PAPER_RESEARCH)
                .status(PaperExecutionStatus.OPEN)
                .quantity(10)
                .fillPrice(new BigDecimal("51.23"))
                .telegramEntryAlertSent(false)
                .build();

        when(runtimeState.isTelegramEnabled()).thenReturn(true);
        when(repository.findById(1L)).thenReturn(Optional.of(record));
        when(telegramAlertService.sendOperationalAlert(anyString())).thenReturn(true);

        service.onPositionOpened(record, null);

        verify(telegramAlertService).sendOperationalAlert(anyString());
        assertTrue(record.getTelegramEntryAlertSent());
    }

    @Test
    void onPositionOpened_skipsWhenAlreadySent() {
        PaperExecutionRecord record = PaperExecutionRecord.builder()
                .id(1L)
                .symbol("TEAM")
                .status(PaperExecutionStatus.OPEN)
                .fillPrice(new BigDecimal("51.23"))
                .telegramEntryAlertSent(true)
                .build();

        service.onPositionOpened(record, null);

        verify(telegramAlertService, never()).sendOperationalAlert(any());
    }

    @Test
    void effectiveFill_requiresFillPrice() {
        PaperExecutionRecord r = PaperExecutionRecord.builder()
                .entryPrice(new BigDecimal("100"))
                .build();
        assertEquals(null, ExecutionEntryAlertService.effectiveFill(r));

        r.setFillPrice(new BigDecimal("99.5"));
        assertEquals(0, new BigDecimal("99.5").compareTo(ExecutionEntryAlertService.effectiveFill(r)));
    }
}
