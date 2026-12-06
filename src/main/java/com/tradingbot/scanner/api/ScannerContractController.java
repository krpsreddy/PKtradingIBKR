package com.tradingbot.scanner.api;

import com.tradingbot.scanner.contract.ScannerVersions;
import com.tradingbot.scanner.pattern.PatternRegistry;
import com.tradingbot.scanner.ranking.RankingRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Read-only contract. Does not change ranking or execution. */
@RestController
@RequestMapping("/api/scanner")
public class ScannerContractController {

    private final RankingRegistry rankings;
    private final PatternRegistry patterns;

    public ScannerContractController(RankingRegistry rankings, PatternRegistry patterns) {
        this.rankings = rankings;
        this.patterns = patterns;
    }

    @GetMapping("/contract")
    public Map<String, Object> contract() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("rankingAlgorithm", ScannerVersions.RANKING_ALGORITHM);
        body.put("rankingVersion", ScannerVersions.RANKING_VERSION);
        body.put("rankedContract", ScannerVersions.RANKED_CONTRACT);
        body.put("rvolFeature", ScannerVersions.RVOL_FEATURE);
        body.put("rvolFeatureVersion", ScannerVersions.RVOL_FEATURE_VERSION);
        body.put("priceFeature", ScannerVersions.PRICE_FEATURE);
        body.put("priceFeatureVersion", ScannerVersions.PRICE_FEATURE_VERSION);
        body.put("rankingAlgorithms", rankings.algorithms().keySet());
        body.put("patterns", patterns.patterns().keySet());
        return body;
    }
}
