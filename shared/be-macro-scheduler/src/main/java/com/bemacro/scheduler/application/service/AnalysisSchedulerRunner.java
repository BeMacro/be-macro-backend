package com.bemacro.scheduler.application.service;

import com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider;
import com.bemacro.scheduler.application.port.input.SchedulerRunIntervalProvider;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Central scheduler: runs sync and reanalysis for due analyses on a fixed interval.
 * Run interval comes from {@link SchedulerRunIntervalProvider} if present, else
 * {@code bemacro.scheduler.run-interval-minutes}. Disable with {@code bemacro.scheduler.enabled=false}.
 *
 * Also handles:
 * - Stale RUNNING detection: resets analyses stuck in RUNNING for too long
 * - Graceful shutdown: resets all RUNNING analyses on application shutdown
 *
 * Multi-instance note: shouldRunThisTick()/lastRunMillis is an in-JVM guard only —
 * it does not coordinate across multiple application instances. If this service is
 * ever horizontally scaled, two instances could both pass this check and the
 * provider's own findReadyForSync()/triggerSync() around the same moment. Providers
 * that persist an entity with @Version (e.g. DoraAnalysis) will have the losing
 * instance's save() fail with an optimistic-lock exception (caught and logged, safe,
 * retried next tick); providers without a versioned entity behind them do not have
 * that safety net and should add one before this scheduler runs on more than one
 * instance at a time.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "bemacro.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class AnalysisSchedulerRunner {

    private final List<SchedulableAnalysisProvider> providers;
    private final Optional<SchedulerRunIntervalProvider> runIntervalProvider;

    @Value("${bemacro.scheduler.run-interval-minutes:60}")
    private int fallbackRunIntervalMinutes;

    @Value("${bemacro.scheduler.stale-running-threshold-minutes:30}")
    private int staleRunningThresholdMinutes;

    private final AtomicLong lastRunMillis = new AtomicLong(0);
    private final AtomicLong lastStaleCheckMillis = new AtomicLong(0);

    public AnalysisSchedulerRunner(
            List<SchedulableAnalysisProvider> providers,
            Optional<SchedulerRunIntervalProvider> runIntervalProvider) {
        this.providers = providers != null ? providers : List.of();
        this.runIntervalProvider = runIntervalProvider != null ? runIntervalProvider : Optional.empty();
    }

    /**
     * Called on application shutdown to reset all RUNNING analyses.
     * This prevents analyses from being stuck after restart.
     */
    @PreDestroy
    public void onShutdown() {
        log.info("Scheduler shutting down, resetting RUNNING analyses...");
        for (SchedulableAnalysisProvider provider : providers) {
            try {
                int count = provider.resetAllRunningOnShutdown();
                if (count > 0) {
                    log.info("Reset {} RUNNING {} analyses on shutdown", count, provider.getType());
                }
            } catch (RuntimeException e) {
                log.warn("Failed to reset RUNNING analyses for {} on shutdown: {}",
                        provider.getType(), e.getMessage());
            }
        }
    }

    @Scheduled(fixedDelayString = "${bemacro.scheduler.wake-up-interval-ms:60000}")
    public void runDueAnalyses() {
        if (providers.isEmpty()) return;

        Instant now = Instant.now();

        // Always check for stale RUNNING analyses (every wake-up)
        resetStaleRunningAnalyses(now);

        // Only run sync/reanalysis on the configured interval
        if (!shouldRunThisTick()) return;

        providers.forEach(provider -> runForProvider(provider, now));
    }

    /**
     * Checks for and resets analyses that have been stuck in RUNNING state for too long.
     * This handles cases where the server was restarted while analyses were running.
     */
    private void resetStaleRunningAnalyses(Instant now) {
        // Only check every 5 minutes to avoid too frequent DB queries
        long nowMs = System.currentTimeMillis();
        long lastCheck = lastStaleCheckMillis.get();
        if (lastCheck != 0 && (nowMs - lastCheck) < 5 * 60 * 1000) return;
        lastStaleCheckMillis.set(nowMs);

        Instant staleThreshold = now.minus(Duration.ofMinutes(staleRunningThresholdMinutes));

        for (SchedulableAnalysisProvider provider : providers) {
            try {
                List<UUID> staleIds = provider.findStaleRunning(staleThreshold);
                for (UUID id : staleIds) {
                    try {
                        log.warn("Resetting stale RUNNING {} analysis: {}", provider.getType(), id);
                        provider.resetStaleRunning(id);
                    } catch (RuntimeException e) {
                        log.error("Failed to reset stale {} analysis {}: {}",
                                provider.getType(), id, e.getMessage());
                    }
                }
            } catch (RuntimeException e) {
                log.warn("Failed to check stale RUNNING for {}: {}", provider.getType(), e.getMessage());
            }
        }
    }

    private boolean shouldRunThisTick() {
        long nowMs = System.currentTimeMillis();
        long last = lastRunMillis.get();
        long intervalMs = getIntervalMs();
        if (last != 0 && (nowMs - last) < intervalMs) return false;
        lastRunMillis.set(nowMs);
        return true;
    }

    private long getIntervalMs() {
        int minutes = runIntervalProvider
                .map(SchedulerRunIntervalProvider::getRunIntervalMinutes)
                .orElse(fallbackRunIntervalMinutes);
        return (long) Math.max(1, minutes) * 60 * 1000;
    }

    private void runForProvider(SchedulableAnalysisProvider provider, Instant now) {
        try {
            runSync(provider, now);
            runReanalysis(provider, now);
        } catch (RuntimeException e) {
            log.warn("Scheduler failed for provider {}: {}", provider.getType(), e.getMessage());
        }
    }

    private void runSync(SchedulableAnalysisProvider provider, Instant now) {
        for (UUID id : provider.findReadyForSync(now)) {
            triggerSyncSafe(provider, id);
        }
    }

    private void runReanalysis(SchedulableAnalysisProvider provider, Instant now) {
        for (UUID id : provider.findReadyForReanalysis(now)) {
            triggerReanalysisSafe(provider, id);
        }
    }

    private void triggerSyncSafe(SchedulableAnalysisProvider provider, UUID analysisId) {
        try {
            log.debug("Scheduler triggering sync for {} analysis: {}", provider.getType(), analysisId);
            provider.triggerSync(analysisId);
        } catch (RuntimeException e) {
            log.warn("Sync failed for {} {}: {}", provider.getType(), analysisId, e.getMessage());
        }
    }

    private void triggerReanalysisSafe(SchedulableAnalysisProvider provider, UUID analysisId) {
        try {
            log.debug("Scheduler triggering reanalysis for {} analysis: {}", provider.getType(), analysisId);
            provider.triggerReanalysis(analysisId);
        } catch (RuntimeException e) {
            log.warn("Reanalysis failed for {} {}: {}", provider.getType(), analysisId, e.getMessage());
        }
    }
}
