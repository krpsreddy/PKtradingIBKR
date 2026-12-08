package com.tradingbot.strategy.pkj025;

import com.tradingbot.strategy.daily.DailyBar;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Cross-checks the Java rules against the independent Python reference (src/test/resources/pkj025/
 * pkj025_reference.py, Pine semantics of PKR_PKJ001_Paper_Daily.pine). Signal, entry and exit dates must match.
 */
class Pkj025ReferenceCrossCheckTest {

    static List<String[]> csv(String name) throws Exception {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(Pkj025ReferenceCrossCheckTest.class.getResourceAsStream("/pkj025/" + name)),
                StandardCharsets.UTF_8))) {
            r.readLine();
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.isBlank()) {
                    rows.add(line.split(",", -1));
                }
            }
        }
        return rows;
    }

    static List<DailyBar> bars(String symbol) throws Exception {
        List<DailyBar> out = new ArrayList<>();
        for (String[] f : csv("fixture_" + symbol + ".csv")) {
            out.add(new DailyBar(LocalDate.parse(f[0]), Double.parseDouble(f[1]), Double.parseDouble(f[2]),
                    Double.parseDouble(f[3]), Double.parseDouble(f[4])));
        }
        return out;
    }

    @Test
    void javaTradesMatchPythonPineReference() throws Exception {
        Pkj025Strategy strategy = new Pkj025Strategy(new Pkj025Properties());
        List<DailyBar> spy = bars("SPY");
        List<String> expected = new ArrayList<>();
        for (String[] f : csv("expected_trades.csv")) {
            expected.add(String.join(",", f));
        }
        List<String> actual = new ArrayList<>();
        for (String sym : List.of("AAA", "BBB", "CCC")) {
            for (Pkj025Strategy.SimTrade t : strategy.simulateSingleSymbol(bars(sym), spy)) {
                actual.add(String.join(",", sym, s(t.entrySignalDate()), s(t.entryDate()), s(t.exitSignalDate()),
                        s(t.exitDate()), t.exitReason() == null ? "" : t.exitReason()));
            }
        }
        assertThat(expected).hasSizeGreaterThanOrEqualTo(10);
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    private static String s(LocalDate d) {
        return d == null ? "" : d.toString();
    }
}