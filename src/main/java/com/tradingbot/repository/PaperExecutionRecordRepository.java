package com.tradingbot.repository;

import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.paper.PaperExecutionStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaperExecutionRecordRepository extends JpaRepository<PaperExecutionRecord, Long> {

    List<PaperExecutionRecord> findByStatusInOrderBySubmittedAtDesc(List<PaperExecutionStatus> statuses, Pageable pageable);

    default List<PaperExecutionRecord> findByStatusInOrderBySubmittedAtDesc(List<PaperExecutionStatus> statuses) {
        return findByStatusInOrderBySubmittedAtDesc(statuses, Pageable.ofSize(500));
    }

    List<PaperExecutionRecord> findAllByOrderBySubmittedAtDesc(Pageable pageable);

    default List<PaperExecutionRecord> findAllByOrderBySubmittedAtDesc() {
        return findAllByOrderBySubmittedAtDesc(Pageable.ofSize(2000));
    }

    Optional<PaperExecutionRecord> findTopBySymbolAndRegimeAndSubmittedAtAfterOrderBySubmittedAtDesc(
            String symbol, String regime, Instant after);

    List<PaperExecutionRecord> findBySymbolAndStatus(String symbol, PaperExecutionStatus status);

    Optional<PaperExecutionRecord> findByIbkrOrderId(Integer ibkrOrderId);

    Optional<PaperExecutionRecord> findByExitIbkrOrderId(Integer exitIbkrOrderId);

    Optional<PaperExecutionRecord> findTopBySymbolAndStatusInOrderByUpdatedAtDesc(
            String symbol, List<PaperExecutionStatus> statuses);
}
