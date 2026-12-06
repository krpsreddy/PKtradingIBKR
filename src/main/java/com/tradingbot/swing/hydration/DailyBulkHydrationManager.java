package com.tradingbot.swing.hydration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.swing.dto.DailyHydrationDtos;
import com.tradingbot.swing.loader.DailyHistoryHydrationService;
import com.tradingbot.swing.daily.DailyHydrationStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * User-controlled sequential bulk daily hydration (IBKR-safe pacing).
 */
@Slf4j
@Service
public class DailyBulkHydrationManager {

    private static final long SYMBOL_TIMEOUT_MINUTES = 20;

    private final SwingDailyProperties properties;
    private final DailyHistoryHydrationService hydrationService;
    private final DailyHydrationJobRepository jobRepository;
    private final ObjectMapper objectMapper;
    private final DailyHydrationJobPresenter jobPresenter;

    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "daily-bulk-hydration");
        t.setDaemon(true);
        return t;
    });
    private final AtomicBoolean workerRunning = new AtomicBoolean(false);

    public DailyBulkHydrationManager(SwingDailyProperties properties,
                                       DailyHistoryHydrationService hydrationService,
                                       DailyHydrationJobRepository jobRepository,
                                       ObjectMapper objectMapper,
                                       DailyHydrationJobPresenter jobPresenter) {
        this.properties = properties;
        this.hydrationService = hydrationService;
        this.jobRepository = jobRepository;
        this.objectMapper = objectMapper;
        this.jobPresenter = jobPresenter;
    }

    public boolean isJobActive() {
        return jobRepository.findActiveJobs().stream()
                .anyMatch(j -> j.getStatus() == DailyHydrationJobStatus.RUNNING
                        || j.getStatus() == DailyHydrationJobStatus.PENDING);
    }

    public Optional<DailyHydrationDtos.DailyHydrationJobDto> currentJob() {
        return jobPresenter.activeOrLatestJob();
    }

    @Transactional
    public DailyHydrationDtos.DailyBulkStartResultDto startLoadSelected(List<String> symbols) {
        List<String> queue = normalizeQueue(symbols);
        if (queue.isEmpty()) {
            return new DailyHydrationDtos.DailyBulkStartResultDto(false, "No symbols to load", null);
        }
        return startJob(queue, "load-selected");
    }

    @Transactional
    public DailyHydrationDtos.DailyBulkStartResultDto startLoadAll() {
        List<String> queue = hydrationService.watchlistSymbols().stream()
                .filter(s -> !isBenchmark(s))
                .filter(s -> !hydrationService.isSymbolAtTarget(s))
                .collect(Collectors.toCollection(ArrayList::new));
        if (queue.isEmpty()) {
            queue = hydrationService.watchlistSymbols().stream()
                    .filter(s -> !isBenchmark(s))
                    .toList();
        }
        return startJob(new ArrayList<>(queue), "load-all");
    }

    @Transactional
    public DailyHydrationDtos.DailyBulkCancelResultDto cancel() {
        List<DailyHydrationJob> active = jobRepository.findActiveJobs();
        if (active.isEmpty()) {
            return new DailyHydrationDtos.DailyBulkCancelResultDto(false, "No active job");
        }
        for (DailyHydrationJob job : active) {
            job.setCancelRequested(true);
            job.setUpdatedAt(LocalDateTime.now());
            jobRepository.save(job);
        }
        return new DailyHydrationDtos.DailyBulkCancelResultDto(true, "Cancel requested — stops after current symbol");
    }

    @Value("${app.runtime-workers.enabled:true}")
    private boolean runtimeWorkersEnabled = true;

    @EventListener(ApplicationReadyEvent.class)
    public void recoverIncompleteJobs() {
        if (!runtimeWorkersEnabled || !properties.isEnabled()) {
            return;
        }
        List<DailyHydrationJob> active = jobRepository.findActiveJobs();
        if (active.isEmpty()) {
            return;
        }
        DailyHydrationJob job = active.get(0);
        log.info("Resuming daily hydration job {} at index {} ({})",
                job.getJobId(), job.getQueueIndex(), job.getCurrentSymbol());
        if (job.getStatus() == DailyHydrationJobStatus.PENDING) {
            job.setStatus(DailyHydrationJobStatus.RUNNING);
            if (job.getStartedAt() == null) {
                job.setStartedAt(LocalDateTime.now());
            }
            jobRepository.save(job);
        }
        scheduleWorker(job.getJobId());
    }

    private DailyHydrationDtos.DailyBulkStartResultDto startJob(List<String> queue, String mode) {
        if (!properties.isEnabled()) {
            return new DailyHydrationDtos.DailyBulkStartResultDto(false, "Daily swing disabled", null);
        }
        if (queue.isEmpty()) {
            return new DailyHydrationDtos.DailyBulkStartResultDto(false, "All symbols already at target", null);
        }
        if (hydrationService.isHydrationInProgress() || isJobActive()) {
            return new DailyHydrationDtos.DailyBulkStartResultDto(false, "Hydration already in progress", null);
        }

        String jobId = UUID.randomUUID().toString();
        DailyHydrationJob job = DailyHydrationJob.builder()
                .jobId(jobId)
                .status(DailyHydrationJobStatus.PENDING)
                .totalSymbols(queue.size())
                .completedSymbols(0)
                .failedSymbols(0)
                .progressPct(0.0)
                .symbolQueue(serializeQueue(queue))
                .queueIndex(0)
                .cancelRequested(false)
                .updatedAt(LocalDateTime.now())
                .build();
        jobRepository.save(job);
        log.info("Started daily bulk hydration job {} ({} symbols, mode={})", jobId, queue.size(), mode);
        scheduleWorker(jobId);
        return new DailyHydrationDtos.DailyBulkStartResultDto(true, "Bulk hydration started", jobId);
    }

    private void scheduleWorker(String jobId) {
        if (!workerRunning.compareAndSet(false, true)) {
            return;
        }
        worker.submit(() -> {
            try {
                runJob(jobId);
            } finally {
                workerRunning.set(false);
                jobRepository.findActiveJobs().stream()
                        .filter(j -> j.getStatus() == DailyHydrationJobStatus.RUNNING)
                        .findFirst()
                        .ifPresent(j -> scheduleWorker(j.getJobId()));
            }
        });
    }

    private void runJob(String jobId) {
        DailyHydrationJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null) {
            return;
        }
        if (job.getStatus() == DailyHydrationJobStatus.CANCELLED
                || job.getStatus() == DailyHydrationJobStatus.COMPLETED
                || job.getStatus() == DailyHydrationJobStatus.FAILED) {
            return;
        }

        job.setStatus(DailyHydrationJobStatus.RUNNING);
        if (job.getStartedAt() == null) {
            job.setStartedAt(LocalDateTime.now());
        }
        jobRepository.save(job);

        List<String> queue = deserializeQueue(job.getSymbolQueue());
        int target = properties.getTargetTradingDays();
        long pacingMs = Math.max(200L, properties.getIbkrPacingMs());

        for (int i = job.getQueueIndex(); i < queue.size(); i++) {
            job = jobRepository.findById(jobId).orElse(null);
            if (job == null) {
                return;
            }
            if (job.isCancelRequested()) {
                finalizeJob(job, DailyHydrationJobStatus.CANCELLED);
                return;
            }

            String sym = queue.get(i);
            job.setQueueIndex(i);
            job.setCurrentSymbol(sym);
            updateProgress(job);
            jobRepository.save(job);

            if (isBenchmark(sym)) {
                job.setCompletedSymbols(job.getCompletedSymbols() + 1);
                job.setQueueIndex(i + 1);
                updateProgress(job);
                jobRepository.save(job);
                continue;
            }

            if (hydrationService.isSymbolAtTarget(sym)) {
                job.setCompletedSymbols(job.getCompletedSymbols() + 1);
                job.setQueueIndex(i + 1);
                updateProgress(job);
                jobRepository.save(job);
                continue;
            }

            boolean success = processSymbol(sym, target);
            job = jobRepository.findById(jobId).orElse(null);
            if (job == null) {
                return;
            }
            if (success) {
                job.setCompletedSymbols(job.getCompletedSymbols() + 1);
            } else {
                job.setFailedSymbols(job.getFailedSymbols() + 1);
            }
            job.setQueueIndex(i + 1);
            updateProgress(job);
            jobRepository.save(job);

            if (job.isCancelRequested()) {
                finalizeJob(job, DailyHydrationJobStatus.CANCELLED);
                return;
            }
            sleepQuiet(pacingMs);
        }

        job = jobRepository.findById(jobId).orElse(null);
        if (job != null) {
            job.setCurrentSymbol(null);
            finalizeJob(job, DailyHydrationJobStatus.COMPLETED);
        }
    }

    private boolean processSymbol(String sym, int target) {
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean success = new AtomicBoolean(false);
        try {
            DailyHydrationDtos.DailyHydrationLoadResultDto result =
                    hydrationService.hydrateSymbolForBulk(sym, () -> done.countDown());
            if (!result.accepted()) {
                return false;
            }
            if (DailyHydrationStatus.READY.name().equals(result.status())) {
                success.set(true);
                return true;
            }
            boolean finished = done.await(SYMBOL_TIMEOUT_MINUTES, TimeUnit.MINUTES);
            if (!finished) {
                log.warn("Daily bulk hydration timeout for {}", sym);
                hydrationService.forceReleaseLoading(sym);
                return false;
            }
            long count = hydrationService.candleCount(sym);
            success.set(count >= target || count >= properties.getDiscoveryReadyMinCandles());
            return success.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            hydrationService.forceReleaseLoading(sym);
            return false;
        } finally {
            if (done.getCount() > 0) {
                done.countDown();
            }
        }
    }

    private void finalizeJob(DailyHydrationJob job, DailyHydrationJobStatus status) {
        job.setStatus(status);
        job.setCurrentSymbol(null);
        job.setCompletedAt(LocalDateTime.now());
        job.setUpdatedAt(LocalDateTime.now());
        updateProgress(job);
        jobRepository.save(job);
        log.info("Daily bulk hydration job {} finished as {} ({}/{} completed, {} failed)",
                job.getJobId(), status, job.getCompletedSymbols(), job.getTotalSymbols(), job.getFailedSymbols());
    }

    private void updateProgress(DailyHydrationJob job) {
        int processed = job.getCompletedSymbols() + job.getFailedSymbols();
        int total = Math.max(1, job.getTotalSymbols());
        job.setProgressPct(Math.round(1000.0 * processed / total) / 10.0);
        job.setUpdatedAt(LocalDateTime.now());
    }

    private List<String> normalizeQueue(List<String> symbols) {
        if (symbols == null) {
            return List.of();
        }
        return symbols.stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(String::toUpperCase)
                .filter(s -> !isBenchmark(s))
                .distinct()
                .toList();
    }

    private static boolean isBenchmark(String sym) {
        return "SPY".equals(sym) || "QQQ".equals(sym);
    }

    private String serializeQueue(List<String> queue) {
        try {
            return objectMapper.writeValueAsString(queue);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private List<String> deserializeQueue(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            log.warn("Invalid symbol_queue JSON: {}", e.getMessage());
            return List.of();
        }
    }

    private static void sleepQuiet(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
