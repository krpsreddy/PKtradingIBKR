package com.tradingbot.scanner.ranking;

import com.tradingbot.scanner.contract.RankingAlgorithm;
import com.tradingbot.scanner.contract.RankingInput;
import com.tradingbot.scanner.contract.RankingResult;
import com.tradingbot.scanner.contract.ScannerVersions;

import java.util.List;

/**
 * The production ranking formula. Weights are unchanged:
 * conviction + max(0, velocity) * 2 + expansion / 4 + persistence / 5
 * + 12 when RVOL is at least 2.5, + 6 when RVOL is at least 1.5, otherwise 0.
 * A null RVOL adds 0 and is not treated as a measured 0 or 1.
 */
public final class DominanceRankingV1 implements RankingAlgorithm {

    public static final String ID = ScannerVersions.RANKING_ALGORITHM;
    public static final String VERSION = ScannerVersions.RANKING_VERSION;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String version() {
        return VERSION;
    }

    @Override
    public List<String> requiredFeatures() {
        return List.of("conviction", "conviction-velocity", "expansion", "persistence", ScannerVersions.RVOL_FEATURE);
    }

    @Override
    public String missingDataBehaviour() {
        return "Missing RVOL adds no bonus. A measured zero adds no bonus and stays 0.";
    }

    @Override
    public RankingResult score(RankingInput input) {
        int boost = rvolBoost(input.rvol());
        int score = input.conviction()
                + Math.max(0, input.convictionVelocity()) * 2
                + input.expansion() / 4
                + input.persistence() / 5
                + boost;
        String rvolText = input.rvol() == null ? "unavailable" : input.rvol().toString();
        return new RankingResult(ID, VERSION, score,
                "dominance-v1 conviction=" + input.conviction()
                        + " velocity=" + input.convictionVelocity()
                        + " expansion=" + input.expansion()
                        + " persistence=" + input.persistence()
                        + " rvol=" + rvolText
                        + " boost=" + boost);
    }

    static int rvolBoost(Double rvol) {
        if (rvol == null) {
            return 0;
        }
        if (rvol >= 2.5) {
            return 12;
        }
        if (rvol >= 1.5) {
            return 6;
        }
        return 0;
    }
}
