package com.tradingbot.swing.hydration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.swing.dto.DailyHydrationDtos;
import com.tradingbot.swing.storage.DailyCandleStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DailyHydrationJobPresenter {

    private final SwingDailyProperties properties;
    private final DailyCandleStorageService storageService;
    private final DailyHydrationJobRepository jobRepository;
    private final ObjectMapper objectMapper;

    public Optional<DailyHydrationDtos.DailyHydrationJobDto> activeOrLatestJob() {
        Optional<DailyHydrationJob> job = jobRepository.findActiveJobs().stream().findFirst();
        if (job.isEmpty()) {
            job = jobRepository.findAll().stream()
                    .max((a, b) -> a.getUpdatedAt().compareTo(b.getUpdatedAt()));
        }
        return job.map(this::toDto);
    }

    public DailyHydrationDtos.DailyHydrationJobDto toDto(DailyHydrationJob job) {
        List<String> queue = deserializeQueue(job.getSymbolQueue());
        int remaining = Math.max(0, job.getTotalSymbols() - job.getCompletedSymbols() - job.getFailedSymbols());
        if (job.getStatus() == DailyHydrationJobStatus.RUNNING || job.getStatus() == DailyHydrationJobStatus.PENDING) {
            remaining = Math.max(0, queue.size() - job.getQueueIndex());
        }
        long currentCandles = 0;
        int target = properties.getTargetTradingDays();
        if (job.getCurrentSymbol() != null) {
            currentCandles = storageService.countForSymbol(job.getCurrentSymbol());
        }
        return new DailyHydrationDtos.DailyHydrationJobDto(
                job.getJobId(),
                job.getStatus().name(),
                job.getTotalSymbols(),
                job.getCompletedSymbols(),
                job.getFailedSymbols(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getCurrentSymbol(),
                currentCandles,
                target,
                job.getProgressPct(),
                remaining,
                job.isCancelRequested(),
                job.getLastError()
        );
    }

    private List<String> deserializeQueue(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
