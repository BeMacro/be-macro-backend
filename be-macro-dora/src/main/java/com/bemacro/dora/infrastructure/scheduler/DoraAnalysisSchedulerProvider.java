package com.bemacro.dora.infrastructure.scheduler;

import com.bemacro.dora.application.service.DoraAnalysisService;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
import com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Registers DORA Analysis with the shared scheduler.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DoraAnalysisSchedulerProvider implements SchedulableAnalysisProvider {

    private final DoraAnalysisRepository repository;
    private final DoraAnalysisService doraAnalysisService;

    @Override
    public String getType() {
        return "DORA";
    }

    @Override
    public List<UUID> findReadyForSync(Instant now) {
        return repository.findReadyForSync(now).stream()
                .map(DoraAnalysis::getId)
                .toList();
    }

    @Override
    public void triggerSync(UUID analysisId) {
        try {
            doraAnalysisService.triggerSync(analysisId);
        } catch (RuntimeException e) {
            log.warn("DORA analysis sync trigger failed for {}: {}", analysisId, e.getMessage());
            throw e;
        }
    }

    @Override
    public void triggerReanalysis(UUID analysisId) {
        try {
            doraAnalysisService.recalculateMetrics(analysisId);
        } catch (RuntimeException e) {
            log.warn("DORA analysis reanalysis trigger failed for {}: {}", analysisId, e.getMessage());
        }
    }

    @Override
    public List<UUID> findStaleRunning(Instant staleThreshold) {
        return repository.findStaleRunning(staleThreshold).stream()
                .map(DoraAnalysis::getId)
                .toList();
    }

    @Override
    public void resetStaleRunning(UUID analysisId) {
        repository.findById(analysisId).ifPresent(analysis -> {
            log.info("Resetting stale RUNNING DORA analysis {} to IDLE", analysisId);
            analysis.resetToIdle("Reset by scheduler: stuck in RUNNING state");
            repository.save(analysis);
        });
    }

    @Override
    public int resetAllRunningOnShutdown() {
        List<DoraAnalysis> running = repository.findByStatus(DoraAnalysisStatus.RUNNING);
        for (DoraAnalysis analysis : running) {
            analysis.resetToIdle("Reset on shutdown: server restarting");
            repository.save(analysis);
        }
        return running.size();
    }
}
