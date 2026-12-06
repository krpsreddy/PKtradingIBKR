package com.tradingbot.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Result of {@link BenchmarkFreshness#assessEastern} / {@link BenchmarkFreshness#classifyClosedSession}.
 *
 * @param status                null while {@code inProgress} is true. {@link SessionStatus#COMPLETE} does not mean every slot exists.
 * @param missingSlots          every expected 5-minute open that is absent, interior and final
 * @param missingInteriorSlots  absent slots strictly before the last present bar; these make a near-close session PARTIAL
 * @param missingFinalSlots     absent slots at or after the last present bar. A COMPLETE session may still list these.
 */
public record SessionAssessment(
        LocalDate sessionDate,
        SessionStatus status,
        boolean inProgress,
        List<LocalTime> missingSlots,
        List<LocalTime> missingInteriorSlots,
        List<LocalTime> missingFinalSlots
) {
    public SessionAssessment {
        missingSlots = missingSlots == null ? List.of() : List.copyOf(missingSlots);
        missingInteriorSlots = missingInteriorSlots == null ? List.of() : List.copyOf(missingInteriorSlots);
        missingFinalSlots = missingFinalSlots == null ? List.of() : List.copyOf(missingFinalSlots);
    }

    public static SessionAssessment inProgress(LocalDate sessionDate) {
        return new SessionAssessment(sessionDate, null, true, List.of(), List.of(), List.of());
    }

    /** COMPLETE and PARTIAL are usable. INCOMPLETE is not. An in-progress session is not a closed-session verdict. */
    public boolean usableClosedSession() {
        return !inProgress && (status == SessionStatus.COMPLETE || status == SessionStatus.PARTIAL);
    }

    /**
     * True only when the bar that opens five minutes before {@code sessionClose} is present.
     * A COMPLETE or PARTIAL session can still return false. Callers that need the official close
     * must use this and must not substitute the last present bar.
     */
    public boolean hasOfficialCloseBar(java.time.LocalTime sessionClose) {
        if (inProgress || status == null || status == SessionStatus.INCOMPLETE || sessionClose == null) {
            return false;
        }
        java.time.LocalTime officialOpen = sessionClose.minus(SessionCalendar.BAR);
        return !missingFinalSlots.contains(officialOpen) && !missingSlots.contains(officialOpen);
    }
}
