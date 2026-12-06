package com.tradingbot.scanner.contract;

/** Inputs for one ranking evaluation. Null RVOL is missing, not a measured ratio. */
public record RankingInput(
        int conviction,
        int convictionVelocity,
        int expansion,
        int persistence,
        Double rvol
) {
}
