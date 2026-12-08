package com.tradingbot.strategy.pkj025;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** PKJ-025 configuration ({@code strategy.pkj025.*}). Defaults are the researched paper-trading setup. */
@Data
@Component
@ConfigurationProperties(prefix = "strategy.pkj025")
public class Pkj025Properties {

    private int rsiLength = 2;
    private double rsiEntryBelow = 15.0;
    private int trendSmaLength = 200;
    private int exitSmaLength = 5;
    private int maxHoldSessions = 10;

    private String benchmarkSymbol = "SPY";
    private int benchmarkSmaLength = 50;
    private int benchmarkSlopeLookback = 10;

    private double positionPctOfEquity = 10.0;
    private int maxOpenPositions = 10;
    private double initialEquity = 100_000.0;
    /** Per side, percent of notional (matches the Pine reference: 0.04%). */
    private double commissionPct = 0.04;
    /** Per share, applied against the fill (matches the Pine reference: 2 ticks). */
    private double slippagePerShare = 0.02;

    /** Explicit universe. Empty = every symbol with at least {@link #minHistoryBars} daily candles. */
    private List<String> universe = new ArrayList<>();
    private int minHistoryBars = 210;
    /** Energy-sector names excluded initially (PKJ-001 research: weakest sector). */
    private Set<String> excludedSymbols = new LinkedHashSet<>(List.of(
            "XLE", "XOP", "OIH", "VDE", "XOM", "CVX", "COP", "EOG", "OXY", "SLB", "HAL", "BKR", "PSX", "MPC",
            "VLO", "DVN", "FANG", "HES", "APA", "MRO", "CTRA", "EQT", "KMI", "WMB", "OKE", "TRGP", "PXD",
            "CHK", "AR", "RRC", "SM", "MTDR", "OVV", "PR", "CNX", "NOV", "FTI", "LNG", "ET", "EPD"));

    private boolean schedulerEnabled = true;
    /** Historical replay (time advance over past sessions). Off by default; simulator only. */
    private boolean replayEnabled = false;
    private int maxReplaySessions = 400;
}