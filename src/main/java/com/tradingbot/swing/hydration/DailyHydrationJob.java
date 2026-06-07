package com.tradingbot.swing.hydration;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "daily_hydration_job")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyHydrationJob {

    @Id
    @Column(name = "job_id", length = 36, nullable = false)
    private String jobId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DailyHydrationJobStatus status;

    @Column(name = "total_symbols", nullable = false)
    private int totalSymbols;

    @Column(name = "completed_symbols", nullable = false)
    private int completedSymbols;

    @Column(name = "failed_symbols", nullable = false)
    private int failedSymbols;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "current_symbol", length = 16)
    private String currentSymbol;

    @Column(name = "progress_pct", nullable = false)
    private double progressPct;

    /** JSON array of symbols in processing order (recovery). */
    @Column(name = "symbol_queue", columnDefinition = "TEXT", nullable = false)
    private String symbolQueue;

    @Column(name = "queue_index", nullable = false)
    private int queueIndex;

    @Column(name = "cancel_requested", nullable = false)
    private boolean cancelRequested;

    @Column(name = "last_error", length = 512)
    private String lastError;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
