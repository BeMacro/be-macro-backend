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
        } catch (Exception e) {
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
        } catch (Exception e) {
            log.warn("Development analysis reanalysis trigger failed for {}: {}", analysisId, e.getMessage());
        }
    }
}
