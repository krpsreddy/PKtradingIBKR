package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.storage.DailyRegimeRepository;
import com.tradingbot.swing.storage.DailyRelativeStrengthRepository;
import com.tradingbot.swing.storage.DailyTrendScoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DailyTrendPersistenceService {

    private final DailyTrendScoreRepository trendScoreRepository;
    private final DailyRegimeRepository regimeRepository;
    private final DailyRelativeStrengthRepository relativeStrengthRepository;

    @Transactional
    public void persist(DailyTrendMetrics m) {
        if (m == null || m.asOfDate() == null) {
            return;
        }
        if (!m.valid()) {
            // Stock-level metrics without full scores (short history or SPY/QQQ unavailable):
            // keep the regime label + warning; score/RS rows need every score, so they are not written.
            persistRegimeOnly(m);
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String sym = m.symbol().toUpperCase();

        trendScoreRepository.findBySymbolAndAsOfDate(sym, m.asOfDate())
                .ifPresentOrElse(
                        existing -> updateScore(existing, m, now),
                        () -> trendScoreRepository.save(DailyTrendScore.builder()
                                .symbol(sym)
                                .asOfDate(m.asOfDate())
                                .trendScore(m.trendScore())
                                .emaAlignmentScore(m.emaAlignmentScore())
                                .rsScore(m.rsScore())
                                .atrQualityScore(m.atrQualityScore())
                                .persistenceScore(m.persistenceScore())
                                .ema20(m.ema20())
                                .ema50(m.ema50())
                                .ema200(m.ema200())
                                .atr(m.atr())
                                .atrPct(m.atrPct())
                                .week52Position(m.week52Position())
                                .closePrice(m.close())
                                .computedAt(now)
                                .build())
                );

        regimeRepository.findBySymbolAndAsOfDate(sym, m.asOfDate())
                .ifPresentOrElse(
                        existing -> {
                            existing.setRegime(m.regime().name());
                            existing.setSummary(m.regimeSummary());
                            existing.setComputedAt(now);
                            regimeRepository.save(existing);
                        },
                        () -> regimeRepository.save(DailyRegime.builder()
                                .symbol(sym)
                                .asOfDate(m.asOfDate())
                                .regime(m.regime().name())
                                .summary(m.regimeSummary())
                                .computedAt(now)
                                .build())
                );

        relativeStrengthRepository.findBySymbolAndAsOfDate(sym, m.asOfDate())
                .ifPresentOrElse(
                        existing -> {
                            existing.setRsVsSpy(m.rsVsSpy());
                            existing.setRsVsQqq(m.rsVsQqq());
                            existing.setReturn20d(m.return20d());
                            existing.setSpyReturn20d(m.spyReturn20d());
                            existing.setQqqReturn20d(m.qqqReturn20d());
                            existing.setComputedAt(now);
                            relativeStrengthRepository.save(existing);
                        },
                        () -> relativeStrengthRepository.save(DailyRelativeStrength.builder()
                                .symbol(sym)
                                .asOfDate(m.asOfDate())
                                .rsVsSpy(m.rsVsSpy())
                                .rsVsQqq(m.rsVsQqq())
                                .return20d(m.return20d())
                                .spyReturn20d(m.spyReturn20d())
                                .qqqReturn20d(m.qqqReturn20d())
                                .computedAt(now)
                                .build())
                );
    }

    @Transactional
    public void persistRegimeOnly(DailyTrendMetrics m) {
        if (m == null || m.asOfDate() == null || !m.stockMetricsAvailable()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String sym = m.symbol().toUpperCase();
        String summary = truncate(m.regimeSummary(), 512);
        regimeRepository.findBySymbolAndAsOfDate(sym, m.asOfDate())
                .ifPresentOrElse(
                        existing -> {
                            existing.setRegime(m.regime().name());
                            existing.setSummary(summary);
                            existing.setComputedAt(now);
                            regimeRepository.save(existing);
                        },
                        () -> regimeRepository.save(DailyRegime.builder()
                                .symbol(sym)
                                .asOfDate(m.asOfDate())
                                .regime(m.regime().name())
                                .summary(summary)
                                .computedAt(now)
                                .build())
                );
    }

    private static String truncate(String s, int max) {
        if (s == null || s.length() <= max) return s;
        return s.substring(0, max);
    }

    private void updateScore(DailyTrendScore existing, DailyTrendMetrics m, LocalDateTime now) {
        existing.setTrendScore(m.trendScore());
        existing.setEmaAlignmentScore(m.emaAlignmentScore());
        existing.setRsScore(m.rsScore());
        existing.setAtrQualityScore(m.atrQualityScore());
        existing.setPersistenceScore(m.persistenceScore());
        existing.setEma20(m.ema20());
        existing.setEma50(m.ema50());
        existing.setEma200(m.ema200());
        existing.setAtr(m.atr());
        existing.setAtrPct(m.atrPct());
        existing.setWeek52Position(m.week52Position());
        existing.setClosePrice(m.close());
        existing.setComputedAt(now);
        trendScoreRepository.save(existing);
    }
}
