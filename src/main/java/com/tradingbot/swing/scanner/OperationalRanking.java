package com.tradingbot.swing.scanner;

import java.util.Comparator;

/** Phase 227.1 — bucket-first operational sort (action before score). */
public final class OperationalRanking {

    private OperationalRanking() {
    }

    public static Comparator<DailySwingOpportunity> longComparator() {
        return Comparator
                .comparingInt((DailySwingOpportunity o) ->
                        OperationalAction.from(o.longEntryState()).sortPriority())
                .thenComparingInt((DailySwingOpportunity o) -> entryGradeRank(o.longEntryGrade()))
                .thenComparing(Comparator.comparingInt(DailySwingOpportunity::finalRankScore).reversed())
                .thenComparing(Comparator.comparingInt(DailySwingOpportunity::entryQualityScore).reversed());
    }

    public static Comparator<DailySwingOpportunity> shortComparator() {
        return Comparator
                .comparingInt((DailySwingOpportunity o) ->
                        PutOperationalAction.from(o.putEntryState()).sortPriority())
                .thenComparingInt((DailySwingOpportunity o) -> entryGradeRank(o.putEntryGrade()))
                .thenComparing(Comparator.comparingInt(DailySwingOpportunity::finalRankScore).reversed())
                .thenComparing(Comparator.comparingInt(DailySwingOpportunity::entryQualityScore).reversed());
    }

    private static int entryGradeRank(EntryGrade grade) {
        return grade != null ? grade.sortRank() : EntryGrade.ENTRY_D.sortRank();
    }
}
