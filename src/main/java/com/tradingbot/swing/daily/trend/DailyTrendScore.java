package com.tradingbot.swing.daily.trend;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_trend_score", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"symbol", "as_of_date"})
}, indexes = {
        @Index(name = "idx_daily_trend_as_of_date", columnList = "asOfDate"),
        @Index(name = "idx_daily_trend_as_of_score", columnList = "asOfDate, trendScore")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyTrendScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Column(name = "as_of_date", nullable = false)
    private LocalDate asOfDate;

    @Column(name = "trend_score", nullable = false)
    private int trendScore;

    @Column(name = "ema_alignment_score")
    private int emaAlignmentScore;

    @Column(name = "rs_score")
    private int rsScore;

    @Column(name = "atr_quality_score")
    private int atrQualityScore;

    @Column(name = "persistence_score")
    private int persistenceScore;

    @Column(precision = 18, scale = 6)
    private BigDecimal ema20;

    @Column(precision = 18, scale = 6)
    private BigDecimal ema50;

    @Column(precision = 18, scale = 6)
    private BigDecimal ema200;

    @Column(precision = 18, scale = 6)
    private BigDecimal atr;

    @Column(name = "atr_pct", precision = 8, scale = 4)
    private BigDecimal atrPct;

    @Column(name = "week52_position", precision = 8, scale = 4)
    private BigDecimal week52Position;

    @Column(name = "close_price", precision = 18, scale = 6)
    private BigDecimal closePrice;

    @Column(name = "computed_at", nullable = false)
    private LocalDateTime computedAt;
}
