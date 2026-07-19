package com.bemacro.git.infrastructure.scheduler;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisService;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Registers Development Analysis with the shared scheduler.
 * The central {@link com.bemacro.scheduler.application.service.AnalysisSchedulerRunner}
 * will call {@link #findReadyForSync(Instant)} and {@link #triggerSync(UUID)}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DevelopmentAnalysisSchedulerProvider implements SchedulableAnalysisProvider {

    private final DevelopmentAnalysisRepository repository;
    private final DevelopmentAnalysisService developmentAnalysisService;

    @Override
    public String getType() {
        return "DEVELOPMENT";
    }

    @Override
    public List<UUID> findReadyForSync(Instant now) {
        List<DevelopmentAnalysis> due = repository.findReadyForSync(now);
        return due.stream().map(DevelopmentAnalysis::getId).toList();
    }

    @Override
    public void triggerSync(UUID analysisId) {
        try {
            developmentAnalysisService.triggerSync(analysisId);
        } catch (RuntimeException e) {
            log.warn("Development analysis sync trigger failed for {}: {}", analysisId, e.getMessage());
            throw e;
        }
    }

    @Override
    public List<UUID> findReadyForReanalysis(Instant threshold) {
        return repository.findReadyForReanalysis(threshold).stream()
                .map(DevelopmentAnalysis::getId)
                .toList();
    }

    @Override
    public void triggerReanalysis(UUID analysisId) {
        try {
            developmentAnalysisService.triggerReanalysis(analysisId);
        } catch (RuntimeException e) {
            log.warn("Development analysis reanalysis trigger failed for {}: {}", analysisId, e.getMessage());
        }
    }

    @Override
    public List<UUID> findStaleRunning(Instant staleThreshold) {
        return repository.findStaleRunning(staleThreshold).stream()
                .map(DevelopmentAnalysis::getId)
                .toList();
    }

    @Override
    public void resetStaleRunning(UUID analysisId) {
        repository.findById(analysisId).ifPresent(analysis -> {
            log.info("Resetting stale RUNNING analysis {} to IDLE", analysisId);
            analysis.resetToIdle("Reset by scheduler: stuck in RUNNING state");
            repository.save(analysis);
        });
    }

    @Override
    public int resetAllRunningOnShutdown() {
        List<DevelopmentAnalysis> running = repository.findByStatus(
                com.bemacro.git.domain.valueobject.constants.AnalysisStatus.RUNNING);
        for (DevelopmentAnalysis analysis : running) {
            analysis.resetToIdle("Reset on shutdown: server restarting");
            repository.save(analysis);
        }
        return running.size();
    }
}
