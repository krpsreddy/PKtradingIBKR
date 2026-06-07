package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.dto.DailyRegimeRowDto;
import com.tradingbot.swing.dto.DailyRegimesResponseDto;
import com.tradingbot.swing.dto.DailyTrendResponseDto;
import com.tradingbot.swing.dto.DailyTrendRowDto;
import com.tradingbot.swing.storage.DailyRegimeRepository;
import com.tradingbot.swing.storage.DailyRelativeStrengthRepository;
import com.tradingbot.swing.storage.DailyTrendScoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DailyTrendQueryService {

    private final DailyTrendScoreRepository trendScoreRepository;
    private final DailyRegimeRepository regimeRepository;
    private final DailyRelativeStrengthRepository relativeStrengthRepository;
    private final DailyTrendIntelligenceService intelligenceService;

    public DailyTrendResponseDto trends(Optional<String> symbolFilter) {
        LocalDate asOf = intelligenceService.latestAsOfDate();
        if (asOf == null) {
            return new DailyTrendResponseDto(null, 0, List.of());
        }
        List<DailyTrendRowDto> rows = trendScoreRepository.findByAsOfDateOrderByTrendScoreDesc(asOf).stream()
                .filter(t -> symbolFilter.map(s -> t.getSymbol().equalsIgnoreCase(s)).orElse(true))
                .map(this::toTrendRow)
                .toList();
        return new DailyTrendResponseDto(asOf, rows.size(), rows);
    }

    public DailyRegimesResponseDto regimes(Optional<String> symbolFilter) {
        LocalDate asOf = intelligenceService.latestAsOfDate();
        if (asOf == null) {
            return new DailyRegimesResponseDto(null, 0, Map.of(), List.of());
        }
        List<DailyRegimeRowDto> rows = regimeRepository.findByAsOfDate(asOf).stream()
                .filter(r -> symbolFilter.map(s -> r.getSymbol().equalsIgnoreCase(s)).orElse(true))
                .map(this::toRegimeRow)
                .sorted(Comparator.comparing(DailyRegimeRowDto::regime).thenComparing(DailyRegimeRowDto::symbol))
                .toList();
        Map<String, Long> counts = rows.stream()
                .collect(Collectors.groupingBy(DailyRegimeRowDto::regime, LinkedHashMap::new, Collectors.counting()));
        return new DailyRegimesResponseDto(asOf, rows.size(), counts, rows);
    }

    private DailyTrendRowDto toTrendRow(com.tradingbot.swing.daily.trend.DailyTrendScore t) {
        var rs = relativeStrengthRepository.findBySymbolAndAsOfDate(t.getSymbol(), t.getAsOfDate());
        var regime = regimeRepository.findBySymbolAndAsOfDate(t.getSymbol(), t.getAsOfDate());
        return new DailyTrendRowDto(
                t.getSymbol(),
                t.getAsOfDate(),
                t.getTrendScore(),
                t.getEmaAlignmentScore(),
                t.getRsScore(),
                t.getAtrQualityScore(),
                t.getPersistenceScore(),
                t.getEma20(),
                t.getEma50(),
                t.getEma200(),
                t.getAtr(),
                t.getAtrPct(),
                t.getWeek52Position(),
                t.getClosePrice(),
                rs.map(com.tradingbot.swing.daily.trend.DailyRelativeStrength::getRsVsSpy).orElse(null),
                rs.map(com.tradingbot.swing.daily.trend.DailyRelativeStrength::getRsVsQqq).orElse(null),
                regime.map(com.tradingbot.swing.daily.trend.DailyRegime::getRegime).orElse(null),
                regime.map(com.tradingbot.swing.daily.trend.DailyRegime::getSummary).orElse(null),
                t.getComputedAt()
        );
    }

    private DailyRegimeRowDto toRegimeRow(com.tradingbot.swing.daily.trend.DailyRegime r) {
        int score = trendScoreRepository.findBySymbolAndAsOfDate(r.getSymbol(), r.getAsOfDate())
                .map(com.tradingbot.swing.daily.trend.DailyTrendScore::getTrendScore)
                .orElse(0);
        return new DailyRegimeRowDto(
                r.getSymbol(),
                r.getAsOfDate(),
                r.getRegime(),
                r.getSummary(),
                score,
                r.getComputedAt()
        );
    }
}
