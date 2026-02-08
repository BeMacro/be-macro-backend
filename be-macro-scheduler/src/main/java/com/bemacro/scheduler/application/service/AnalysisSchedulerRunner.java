package com.bemacro.scheduler.application.service;

import com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider;
import com.bemacro.scheduler.application.port.input.SchedulerRunIntervalProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Central scheduler: runs sync and reanalysis for due analyses on a fixed interval.
 * Run interval comes from {@link SchedulerRunIntervalProvider} if present, else
 * {@code bemacro.scheduler.run-interval-minutes}. Disable with {@code bemacro.scheduler.enabled=false}.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "bemacro.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class AnalysisSchedulerRunner {

    private final List<SchedulableAnalysisProvider> providers;
    private final Optional<SchedulerRunIntervalProvider> runIntervalProvider;

    @Value("${bemacro.scheduler.run-interval-minutes:60}")
    private int fallbackRunIntervalMinutes;

    private final AtomicLong lastRunMillis = new AtomicLong(0);

    public AnalysisSchedulerRunner(
            List<SchedulableAnalysisProvider> providers,
            Optional<SchedulerRunIntervalProvider> runIntervalProvider) {
        this.providers = providers != null ? providers : List.of();
        this.runIntervalProvider = runIntervalProvider != null ? runIntervalProvider : Optional.empty();
    }

    @Scheduled(fixedDelayString = "${bemacro.scheduler.wake-up-interval-ms:60000}")
    public void runDueAnalyses() {
        if (providers.isEmpty() || !shouldRunThisTick()) return;

        Instant now = Instant.now();
        providers.forEach(provider -> runForProvider(provider, now));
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
        } catch (Exception e) {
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
        } catch (Exception e) {
            log.warn("Sync failed for {} {}: {}", provider.getType(), analysisId, e.getMessage());
        }
    }

    private void triggerReanalysisSafe(SchedulableAnalysisProvider provider, UUID analysisId) {
        try {
            log.debug("Scheduler triggering reanalysis for {} analysis: {}", provider.getType(), analysisId);
            provider.triggerReanalysis(analysisId);
        } catch (Exception e) {
            log.warn("Reanalysis failed for {} {}: {}", provider.getType(), analysisId, e.getMessage());
        }
    }
}
