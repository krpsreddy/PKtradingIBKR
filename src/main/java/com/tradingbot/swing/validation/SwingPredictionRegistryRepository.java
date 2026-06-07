package com.tradingbot.swing.validation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SwingPredictionRegistryRepository extends JpaRepository<SwingPredictionRegistry, Long> {

    Optional<SwingPredictionRegistry> findBySymbolAndPredictionDateAndSideAndOperationalAction(
            String symbol, LocalDate predictionDate, String side, String operationalAction
    );

    List<SwingPredictionRegistry> findByOutcomeStatus(SwingPredictionOutcomeStatus status);

    @Query("""
            SELECT p FROM SwingPredictionRegistry p
            WHERE p.generatedAt >= :since
            ORDER BY p.generatedAt DESC
            """)
    List<SwingPredictionRegistry> findSince(@Param("since") Instant since);

    long countByOutcomeStatus(SwingPredictionOutcomeStatus status);
}
