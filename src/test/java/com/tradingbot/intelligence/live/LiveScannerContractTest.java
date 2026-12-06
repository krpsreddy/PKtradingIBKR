package com.tradingbot.intelligence.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingbot.intelligence.snapshot.IntelligenceSignalContext;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerSnapshotDto;
import com.tradingbot.scanner.contract.ScannerVersions;
import com.tradingbot.scanner.session.QuoteObservation;
import com.tradingbot.scanner.session.ScannerBar;
import com.tradingbot.scanner.session.ScannerProvenance;
import com.tradingbot.scanner.session.UsEquityCalendar;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiveScannerContractTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void legacySnapshotKeepsMeasuredValuesAndDoesNotParseTheLabel() throws Exception {
        IntelligenceSignalContext context = new IntelligenceSignalContext(
                "live-AAPL", "AAPL", "2026-12-05", 0L, 0,
                "CHOP", "LIVE_SCAN", null, null, null, null, null, null, 324.27, 0, 0);
        ScannerOpportunityDto row = ScannerOpportunityDto.base(
                "AAPL", "COMPRESSION_RELEASE", "WATCH", "GREEN", "badge",
                70, 10, 10, 10, 10, 10, 10,
                "—", "LOW", List.of("live"), "CLOSED", "missing"
        ).withMeasured(context.entryPrice(), context.rvol())
                .withPriceProvenance(null, "LAST_COMPLETED_BAR");

        JsonNode node = json.valueToTree(row);
        assertEquals(324.27, node.get("evaluationPrice").asDouble());
        assertTrue(node.get("rvol").isNull());
        assertTrue(node.get("rvolStatus").isNull());
        assertTrue(node.get("dataFreshness").isNull());
        assertTrue(node.get("rankingAlgorithmId").isNull());
        assertTrue(node.get("contractVersion").isNull());
        assertEquals("CLOSED", node.get("windowLabel").asText());
        assertEquals("missing", node.get("rvolLabel").asText());
        assertEquals("LAST_COMPLETED_BAR", node.get("priceSource").asText());
        assertTrue(node.get("priceAsOf").isNull());

        ScannerSnapshotDto snapshot = new ScannerSnapshotDto(
                true, 1L, List.of("AAPL"), List.of(row), List.of("legacy"));
        assertEquals(ScannerSnapshotDto.LEGACY_SCHEMA, snapshot.snapshotSchema());
        assertEquals("scanner-opportunity-legacy", json.valueToTree(snapshot).get("snapshotSchema").asText());
    }

    @Test
    void numericRvolIsCopiedAndTheLabelIsNotParsed() {
        ScannerOpportunityDto row = ScannerOpportunityDto.base(
                "NVDA", "COMPRESSION_RELEASE", "WATCH", "GREEN", "badge",
                10, 10, 10, 10, 10, 10, 10,
                "—", "LOW", List.of(), "CLOSED", "9.9x"
        ).withMeasured(100.0, 1.5);

        assertEquals(1.5, row.rvol());
        assertEquals(100.0, row.evaluationPrice());
        assertEquals("9.9x", row.rvolLabel());
        assertNull(row.rvolStatus());
        assertNull(row.dataFreshness());
        assertNull(row.rankingAlgorithmId());
    }

    @Test
    void sessionFactsAreAdditiveAndDoNotReplaceAMeasuredRvolOrTheRankContract() throws Exception {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        List<ScannerBar> bars = new ArrayList<>();
        LocalTime cursor = UsEquityCalendar.OPEN;
        while (cursor.isBefore(UsEquityCalendar.sessionClose(friday))) {
            bars.add(new ScannerBar(LocalDateTime.of(friday, cursor), 11, 9, 10, 100L));
            cursor = cursor.plusMinutes(5);
        }
        ZonedDateTime saturday = ZonedDateTime.of(
                LocalDate.of(2026, 12, 5), LocalTime.of(19, 40), UsEquityCalendar.ET);
        ScannerProvenance.Facts facts = ScannerProvenance.assess(
                bars,
                new QuoteObservation(109.48, saturday.toInstant(), false, true),
                saturday);

        ScannerOpportunityDto row = ScannerOpportunityDto.base(
                "AAPL", "COMPRESSION_RELEASE", "WATCH", "GREEN", "badge",
                70, 10, 10, 10, 10, 10, 10,
                "—", "LOW", List.of("live"), "CLOSED", "9.9x"
        ).withMeasured(324.27, 1.5)
                .withPriceProvenance("2026-12-04T15:55:00-05:00", "LAST_COMPLETED_BAR")
                .withSessionFacts(facts, false, "OK", "STALE");

        assertEquals(1.5, row.rvol());
        assertEquals("OK", row.rvolStatus());
        assertEquals("9.9x", row.rvolLabel());
        assertEquals(324.27, row.evaluationPrice());
        assertEquals("LAST_COMPLETED_BAR", row.priceSource());
        assertEquals("LAST_SESSION_CLOSE", row.displayFreshness());
        assertEquals("STALE", row.executionFreshness());
        assertEquals("STALE", row.dataFreshness());
        assertEquals("DELAYED", row.quoteFreshness());
        assertEquals(10.0, row.vwap());
        assertEquals("AVAILABLE", row.vwapStatus());
        assertNull(row.vwapReason());
        assertEquals(true, row.marketClosed());
        assertEquals(70, row.convictionScore());
        assertNull(row.rankingAlgorithmId());
        assertNull(row.contractVersion());

        JsonNode node = json.valueToTree(row);
        assertEquals("LAST_SESSION_CLOSE", node.get("displayFreshness").asText());
        assertEquals("STALE", node.get("executionFreshness").asText());
        assertEquals("STALE", node.get("dataFreshness").asText());
        assertEquals("DELAYED", node.get("quoteFreshness").asText());
        assertEquals(10.0, node.get("vwap").asDouble());
        assertEquals("AVAILABLE", node.get("vwapStatus").asText());
        assertTrue(node.get("vwapReason").isNull());
        assertEquals(1.5, node.get("rvol").asDouble());
        assertEquals("OK", node.get("rvolStatus").asText());
        assertEquals("LAST_COMPLETED_BAR", node.get("priceSource").asText());
        assertEquals("2026-12-04T15:55:00-05:00", node.get("priceAsOf").asText());
        assertEquals("scanner-opportunity-legacy", ScannerSnapshotDto.LEGACY_SCHEMA);
        assertEquals("dominance-v1", ScannerVersions.RANKING_ALGORITHM);
        assertEquals("ranked-opportunity-v1", ScannerVersions.RANKED_CONTRACT);
    }

    @Test
    void rankedContractRemainsTheSeparateProductionIdentity() {
        assertEquals("dominance-v1", ScannerVersions.RANKING_ALGORITHM);
        assertEquals("ranked-opportunity-v1", ScannerVersions.RANKED_CONTRACT);
        assertEquals("scanner-opportunity-legacy", ScannerSnapshotDto.LEGACY_SCHEMA);
    }
}
