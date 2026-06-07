package com.tradingbot.swing.validation;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "swing_prediction_registry", indexes = {
        @Index(name = "idx_swing_pred_symbol", columnList = "symbol"),
        @Index(name = "idx_swing_pred_generated", columnList = "generated_at"),
        @Index(name = "idx_swing_pred_status", columnList = "outcome_status"),
        @Index(name = "idx_swing_pred_status_generated", columnList = "outcome_status, generatedAt"),
        @Index(name = "idx_swing_pred_regime", columnList = "regime"),
        @Index(name = "idx_swing_pred_action", columnList = "operational_action")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_swing_pred_day", columnNames = {"symbol", "prediction_date", "side", "operational_action"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SwingPredictionRegistry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Column(name = "prediction_date", nullable = false)
    private LocalDate predictionDate;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    @Column(length = 8)
    private String side;

    @Column(name = "current_price", precision = 18, scale = 6)
    private BigDecimal currentPrice;

    @Column(name = "ideal_entry", length = 64)
    private String idealEntry;

    @Column(name = "aggressive_entry", length = 64)
    private String aggressiveEntry;

    @Column(name = "stop_price", precision = 18, scale = 6)
    private BigDecimal stopPrice;

    @Column(name = "target_price", precision = 18, scale = 6)
    private BigDecimal targetPrice;

    @Column(name = "entry_price", precision = 18, scale = 6)
    private BigDecimal entryPrice;

    @Column(name = "expected_move_min", precision = 10, scale = 4)
    private BigDecimal expectedMoveMin;

    @Column(name = "expected_move_max", precision = 10, scale = 4)
    private BigDecimal expectedMoveMax;

    @Column(name = "expected_hold_days")
    private Integer expectedHoldDays;

    @Column(name = "risk_reward", length = 16)
    private String riskReward;

    @Column(length = 48)
    private String regime;

    @Column(name = "trend_grade", length = 16)
    private String trendGrade;

    @Column(name = "entry_grade", length = 16)
    private String entryGrade;

    @Column(name = "operational_action", length = 32)
    private String operationalAction;

    @Column(name = "entry_quality")
    private Integer entryQuality;

    @Column(name = "trend_quality")
    private Integer trendQuality;

    @Column(name = "risk_quality")
    private Integer riskQuality;

    @Column(name = "scanner_rank")
    private Integer scannerRank;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome_status", nullable = false, length = 24)
    private SwingPredictionOutcomeStatus outcomeStatus;

    @Column(name = "current_return_pct", precision = 10, scale = 4)
    private BigDecimal currentReturnPct;

    @Column(name = "max_favorable_excursion_pct", precision = 10, scale = 4)
    private BigDecimal maxFavorableExcursionPct;

    @Column(name = "max_adverse_excursion_pct", precision = 10, scale = 4)
    private BigDecimal maxAdverseExcursionPct;

    @Column(name = "target_hit")
    private Boolean targetHit;

    @Column(name = "stop_hit")
    private Boolean stopHit;

    @Column(name = "days_to_target")
    private Integer daysToTarget;

    @Column(name = "days_to_stop")
    private Integer daysToStop;

    @Column(name = "days_held")
    private Integer daysHeld;

    @Column(name = "validation_window_days")
    private Integer validationWindowDays;

    @Column(name = "last_validated_at")
    private Instant lastValidatedAt;

    @Column(name = "closed_at")
    private Instant closedAt;
}
