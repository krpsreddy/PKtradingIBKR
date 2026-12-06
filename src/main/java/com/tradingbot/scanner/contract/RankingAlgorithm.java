package com.tradingbot.scanner.contract;

import java.util.List;

/** Signal generation does not know which implementation this is. */
public interface RankingAlgorithm {

    String id();

    String version();

    List<String> requiredFeatures();

    String missingDataBehaviour();

    RankingResult score(RankingInput input);
}
