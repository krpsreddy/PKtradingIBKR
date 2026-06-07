package com.tradingbot.swing.scanner;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OperationalRankingTest {

    @Test
    void buyNowSortsAboveWaitRegardlessOfTrendScore() {
        DailySwingOpportunity nvda = row("NVDA", EntryState.BUY_NOW, 85, 96, 74);
        DailySwingOpportunity crwd = row("CRWD", EntryState.WAIT, 74, 35, 95);

        List<DailySwingOpportunity> sorted = List.of(crwd, nvda).stream()
                .sorted(OperationalRanking.longComparator())
                .toList();

        assertEquals("NVDA", sorted.get(0).symbol());
        assertEquals("CRWD", sorted.get(1).symbol());
    }

    private static DailySwingOpportunity row(
            String sym, EntryState entry, int finalRank, int entryQ, int trendQ
    ) {
        return new DailySwingOpportunity(
                sym, "SECOND_LEG", "", DailyLongGrade.A, DailyShortGrade.NONE,
                70, 80, "MID", 60, 4, 20, 60, 80,
                50, 50, 30, 55, 25, 20, "", "—", LocalDate.now(),
                entry, EntryGrade.ENTRY_A, PutEntryState.NONE, EntryGrade.ENTRY_D,
                trendQ, entryQ, 70, finalRank,
                1.4, 3.2, "LOW", 4.0,
                SwingTradePlan.empty(), SwingTradePlan.empty()
        );
    }

    @Test
    void withinBuyNowEntryGradeSortsBeforeFinalScore() {
        DailySwingOpportunity aPlus = row("NVDA", EntryState.BUY_NOW, 80, 96, 70,
                EntryGrade.ENTRY_A_PLUS);
        DailySwingOpportunity trendA = row("KLAC", EntryState.BUY_NOW, 90, 70, 95,
                EntryGrade.ENTRY_B);

        List<DailySwingOpportunity> sorted = List.of(trendA, aPlus).stream()
                .sorted(OperationalRanking.longComparator())
                .toList();

        assertEquals("NVDA", sorted.get(0).symbol());
    }

    private static DailySwingOpportunity row(
            String sym, EntryState entry, int finalRank, int entryQ, int trendQ,
            EntryGrade longEntryGrade
    ) {
        return new DailySwingOpportunity(
                sym, "SECOND_LEG", "", DailyLongGrade.A, DailyShortGrade.NONE,
                70, 80, "MID", 60, 4, 20, 60, 80,
                50, 50, 30, 55, 25, 20, "", "—", LocalDate.now(),
                entry, longEntryGrade, PutEntryState.NONE, EntryGrade.ENTRY_D,
                trendQ, entryQ, 70, finalRank,
                1.4, 3.2, "LOW", 4.0,
                SwingTradePlan.empty(), SwingTradePlan.empty()
        );
    }
}
