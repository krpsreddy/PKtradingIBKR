package com.tradingbot.swing.daily.trend;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_regime", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"symbol", "as_of_date"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyRegime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Column(name = "as_of_date", nullable = false)
    private LocalDate asOfDate;

    @Column(nullable = false, length = 32)
    private String regime;

    @Column(length = 512)
    private String summary;

    @Column(name = "computed_at", nullable = false)
    private LocalDateTime computedAt;
}
