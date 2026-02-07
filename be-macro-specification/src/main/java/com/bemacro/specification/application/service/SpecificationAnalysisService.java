package com.bemacro.specification.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.infrastructure.mapper.SpecificationAnalysisMapper;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.model.dto.SpecificationAnalysisRequest;
import com.bemacro.specification.model.dto.SpecificationAnalysisResponse;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service for managing Specification Analysis configurations.
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SpecificationAnalysisService {

    private final SpecificationAnalysisRepository repository;
    private final SpecificationAnalysisMapper mapper;
    private final WorkItemCollectorService collectorService;
    private final WorkItemProcessorService processorService;

    // ═══════════════════════════════════════════════════════════════
    // CRUD OPERATIONS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Creates a new specification analysis.
     */
    public SpecificationAnalysisResponse createAnalysis(SpecificationAnalysisRequest request) {
        log.info("Creating specification analysis: {}", request.getName());

        SpecificationAnalysis entity = mapper.toEntity(request);
        entity.setStatus(AnalysisStatus.PENDING);

        SpecificationAnalysis saved = repository.save(entity);
        log.info("Created specification analysis with ID: {}", saved.getId());
        
        // Auto-trigger sync on creation
        triggerSync(saved.getId());

        return mapper.toResponse(saved);
    }

    /**
     * Updates an existing specification analysis.
     */
    public SpecificationAnalysisResponse updateAnalysis(UUID id, SpecificationAnalysisRequest request) {
        log.info("Updating specification analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        // Clear existing collections before update
        entity.getBacklogPhases().clear();
        entity.getInProgressPhases().clear();
        entity.getDoneStatuses().clear();
        entity.getIgnoredStatuses().clear();

        mapper.updateEntity(request, entity);
        SpecificationAnalysis saved = repository.save(entity);

        log.info("Updated specification analysis: {}", id);
        return mapper.toResponse(saved);
    }

    /**
     * Gets a specification analysis by ID.
     */
    @Transactional(readOnly = true)
    public SpecificationAnalysisResponse getAnalysis(UUID id) {
        SpecificationAnalysis entity = findEntityById(id);
        return mapper.toResponse(entity);
    }

    /**
     * Deletes a specification analysis.
     */
    public void deleteAnalysis(UUID id) {
        log.info("Deleting specification analysis: {}", id);

        Assert.requireState(
                repository.existsById(id),
                ErrorCode.NOT_FOUND,
                "error.specificationAnalysisNotFound",
                id
        );
        repository.deleteById(id);

        log.info("Deleted specification analysis: {}", id);
    }

    // ═══════════════════════════════════════════════════════════════
    // QUERY OPERATIONS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Gets all specification analyses.
     */
    @Transactional(readOnly = true)
    public List<SpecificationAnalysisResponse> getAllAnalyses() {
        List<SpecificationAnalysis> entities = repository.findAll();
        return mapper.toResponseList(entities);
    }

    /**
     * Gets all specification analyses for a datasource.
     */
    @Transactional(readOnly = true)
    public List<SpecificationAnalysisResponse> getAnalysesByDatasource(UUID datasourceId) {
        List<SpecificationAnalysis> entities = repository.findByDatasourceId(datasourceId);
        return mapper.toResponseList(entities);
    }

    /**
     * Gets all specification analyses with a specific status.
     */
    @Transactional(readOnly = true)
    public List<SpecificationAnalysisResponse> getAnalysesByStatus(AnalysisStatus status) {
        List<SpecificationAnalysis> entities = repository.findByStatus(status);
        return mapper.toResponseList(entities);
    }

    /**
     * Gets all specification analyses for a specific platform.
     */
    @Transactional(readOnly = true)
    public List<SpecificationAnalysisResponse> getAnalysesByPlatform(AnalysisPlatform platform) {
        List<SpecificationAnalysis> entities = repository.findByPlatform(platform);
        return mapper.toResponseList(entities);
    }

    // ═══════════════════════════════════════════════════════════════
    // SYNC OPERATIONS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Triggers a manual sync for an analysis.
     */
    public SpecificationAnalysisResponse triggerSync(UUID id) {
        log.info("Triggering sync for analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        // Allow retry if FAILED
        if (entity.getStatus() == AnalysisStatus.RUNNING) {
            throw new com.bemacro.exception.BusinessException(ErrorCode.CONFLICT, "Analysis is already running");
        }

        entity.setStatus(AnalysisStatus.RUNNING);
        entity.setLastError(null);

        SpecificationAnalysis saved = repository.save(entity);

        // Async execution
        CompletableFuture.runAsync(() -> collectorService.syncAnalysis(id));

        return mapper.toResponse(saved);
    }

    /**
     * Triggers a reanalysis (recalculate metrics without refetching data).
     */
    public SpecificationAnalysisResponse triggerReanalysis(UUID id) {
        log.info("Triggering reanalysis for analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        if (entity.getStatus() == AnalysisStatus.RUNNING) {
            throw new com.bemacro.exception.BusinessException(ErrorCode.CONFLICT, "Analysis is already running");
        }

        entity.setStatus(AnalysisStatus.RUNNING);
        entity.setLastError(null);
        SpecificationAnalysis saved = repository.save(entity);

        // Async execution
        CompletableFuture.runAsync(() -> processorService.processAnalysis(id));

        return mapper.toResponse(saved);
    }

    // ═══════════════════════════════════════════════════════════════
    // SCHEDULER CONTROL
    // ═══════════════════════════════════════════════════════════════

    /**
     * Pauses the scheduler for an analysis.
     */
    public SpecificationAnalysisResponse pauseAnalysis(UUID id) {
        log.info("Pausing analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);
        entity.setStatus(AnalysisStatus.PAUSED);

        SpecificationAnalysis saved = repository.save(entity);
        return mapper.toResponse(saved);
    }

    /**
     * Resumes the scheduler for an analysis.
     */
    public SpecificationAnalysisResponse resumeAnalysis(UUID id) {
        log.info("Resuming analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        Assert.requireState(entity.getStatus() == AnalysisStatus.PAUSED, ErrorCode.BAD_REQUEST, "error.analysisNotPaused");

        entity.setStatus(AnalysisStatus.IDLE);

        SpecificationAnalysis saved = repository.save(entity);
        return mapper.toResponse(saved);
    }

    // ═══════════════════════════════════════════════════════════════
    // SYNC STATUS UPDATES (Called by sync jobs)
    // ═══════════════════════════════════════════════════════════════

    /**
     * Updates analysis after successful sync.
     */
    public void updateSyncSuccess(UUID id, int totalIssues, int activeIssues) {
        SpecificationAnalysis entity = findEntityById(id);

        entity.setStatus(AnalysisStatus.IDLE);
        entity.setLastSyncAt(Instant.now());
        entity.setLastError(null);
        entity.setTotalIssues(totalIssues);
        entity.setActiveIssues(activeIssues);

        // Calculate next sync time
        int intervalMinutes = entity.getSchedulerConfig().getSyncIntervalMinutes();
        entity.setNextSyncAt(Instant.now().plusSeconds(intervalMinutes * 60L));

        repository.save(entity);
    }

    /**
     * Updates analysis after failed sync.
     */
    public void updateSyncFailure(UUID id, String errorMessage) {
        SpecificationAnalysis entity = findEntityById(id);

        entity.setStatus(AnalysisStatus.FAILED);
        entity.setLastError(errorMessage);

        repository.save(entity);
    }

    // ═══════════════════════════════════════════════════════════════
    // HELPER METHODS
    // ═══════════════════════════════════════════════════════════════

    private SpecificationAnalysis findEntityById(UUID id) {
        return Assert.requirePresent(
                repository.findById(id),
                ErrorCode.NOT_FOUND,
                "error.specificationAnalysisNotFound",
                id
        );
    }
}
