package com.tradingbot.swing.daily.trend;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_relative_strength", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"symbol", "as_of_date"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyRelativeStrength {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Column(name = "as_of_date", nullable = false)
    private LocalDate asOfDate;

    @Column(name = "rs_vs_spy", precision = 10, scale = 6)
    private BigDecimal rsVsSpy;

    @Column(name = "rs_vs_qqq", precision = 10, scale = 6)
    private BigDecimal rsVsQqq;

    @Column(name = "return_20d", precision = 10, scale = 6)
    private BigDecimal return20d;

    @Column(name = "spy_return_20d", precision = 10, scale = 6)
    private BigDecimal spyReturn20d;

    @Column(name = "qqq_return_20d", precision = 10, scale = 6)
    private BigDecimal qqqReturn20d;

    @Column(name = "computed_at", nullable = false)
    private LocalDateTime computedAt;
}
