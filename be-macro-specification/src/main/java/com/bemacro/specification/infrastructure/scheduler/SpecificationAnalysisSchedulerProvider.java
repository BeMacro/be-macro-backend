package com.bemacro.specification.infrastructure.scheduler;

import com.bemacro.specification.application.service.SpecificationAnalysisService;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Registers Specification Analysis with the shared scheduler.
 * The central {@link com.bemacro.scheduler.application.service.AnalysisSchedulerRunner}
 * will call {@link #findReadyForSync(Instant)} and {@link #triggerSync(UUID)}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpecificationAnalysisSchedulerProvider implements SchedulableAnalysisProvider {

    private final SpecificationAnalysisRepository repository;
    private final SpecificationAnalysisService specificationAnalysisService;

    @Override
    public String getType() {
        return "SPECIFICATION";
    }

    @Override
    public List<UUID> findReadyForSync(Instant now) {
        List<SpecificationAnalysis> due = repository.findAnalysesDueForSync(now);
        return due.stream().map(SpecificationAnalysis::getId).toList();
    }

    @Override
    public void triggerSync(UUID analysisId) {
        try {
            specificationAnalysisService.triggerSync(analysisId);
        } catch (RuntimeException e) {
            log.warn("Specification analysis sync trigger failed for {}: {}", analysisId, e.getMessage());
            throw e;
        }
    }

    @Override
    public List<UUID> findReadyForReanalysis(Instant threshold) {
        List<SpecificationAnalysis> due = repository.findAnalysesDueForReanalysis(threshold);
        return due.stream().map(SpecificationAnalysis::getId).toList();
    }

    @Override
    public void triggerReanalysis(UUID analysisId) {
        try {
            specificationAnalysisService.triggerReanalysis(analysisId);
        } catch (RuntimeException e) {
            log.warn("Specification analysis reanalysis trigger failed for {}: {}", analysisId, e.getMessage());
        }
    }
}
