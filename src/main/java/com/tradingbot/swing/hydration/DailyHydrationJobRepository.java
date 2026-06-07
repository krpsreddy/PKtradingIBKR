package com.tradingbot.swing.hydration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DailyHydrationJobRepository extends JpaRepository<DailyHydrationJob, String> {

    @Query("""
            SELECT j FROM DailyHydrationJob j
            WHERE j.status IN ('PENDING', 'RUNNING')
            ORDER BY j.startedAt DESC NULLS LAST, j.updatedAt DESC
            """)
    List<DailyHydrationJob> findActiveJobs();

}
