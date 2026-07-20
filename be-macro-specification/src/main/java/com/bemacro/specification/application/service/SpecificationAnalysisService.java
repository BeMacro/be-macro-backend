package com.bemacro.specification.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.application.mapper.SpecificationAnalysisMapper;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.application.port.output.SpecificationBottleneckDetectionResultRepository;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.model.dto.SpecificationAnalysisRequest;
import com.bemacro.specification.model.dto.SpecificationAnalysisResponse;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for managing Specification Analysis configurations.
 */
@Service
@Transactional
@Slf4j
public class SpecificationAnalysisService {

    private final SpecificationAnalysisRepository repository;
    private final SpecificationItemRepository specificationItemRepository;
    private final SpecificationBottleneckDetectionResultRepository bottleneckResultRepository;
    private final SpecificationAnalysisMapper mapper;
    private final SpecificationSyncService syncService;

    public SpecificationAnalysisService(
            SpecificationAnalysisRepository repository,
            SpecificationItemRepository specificationItemRepository,
            SpecificationBottleneckDetectionResultRepository bottleneckResultRepository,
            SpecificationAnalysisMapper mapper,
            @Lazy SpecificationSyncService syncService) {
        this.repository = repository;
        this.specificationItemRepository = specificationItemRepository;
        this.bottleneckResultRepository = bottleneckResultRepository;
        this.mapper = mapper;
        this.syncService = syncService;
    }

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
        
        // Auto-trigger sync on creation after commit
        scheduleSyncAfterCommit(saved.getId(), false);

        return mapper.toResponse(saved);
    }

    /**
     * Updates an existing specification analysis.
     */
    public SpecificationAnalysisResponse updateAnalysis(UUID id, SpecificationAnalysisRequest request) {
        log.info("Updating specification analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        // doneStatuses/ignoredStatuses are plain mutable lists; clearing them here is
        // redundant too (mapper.updateEntity() below replaces them wholesale via their
        // setters) but harmless. backlogPhases/inProgressPhases used to be cleared here
        // as well — they are read-only Stream.toList() views derived from `phases`, so
        // .clear() always threw UnsupportedOperationException and updateAnalysis() could
        // never succeed. mapper.updateEntity() already replaces `phases` wholesale via
        // setPhases(), which now also invalidates the derived-view cache (see
        // SpecificationAnalysis.setPhases) — no manual clearing needed.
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

    /**
     * Hard-resets a specification analysis: clears accumulated data but preserves configuration.
     * Automatically triggers a fresh sync after reset.
     */
    public SpecificationAnalysisResponse resetAnalysis(UUID id) {
        log.info("Hard-resetting specification analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        // Clear accumulated data
        specificationItemRepository.deleteByAnalysisId(id);
        bottleneckResultRepository.deleteByAnalysisId(id);

        // Reset entity state and set to RUNNING for auto-sync
        entity.setStatus(AnalysisStatus.RUNNING);
        entity.setLastSyncAt(null);
        entity.setLastReanalysisAt(null);
        entity.setNextSyncAt(null);
        entity.setTotalIssues(0);
        entity.setActiveIssues(0);
        entity.setLastError(null);

        SpecificationAnalysis saved = repository.save(entity);
        log.info("Hard-reset complete for specification analysis: {}, triggering sync", id);

        // Auto-trigger sync after commit
        scheduleSyncAfterCommit(saved.getId(), false);

        return mapper.toResponse(saved);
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
    public TriggerResult triggerSync(UUID id) {
        log.info("Triggering sync for analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        // Allow retry if FAILED
        if (entity.getStatus() == AnalysisStatus.RUNNING) {
            return TriggerResult.alreadyRunning(id);
        }

        entity.setStatus(AnalysisStatus.RUNNING);
        entity.setLastError(null);

        repository.save(entity);

        // Async execution after commit
        scheduleSyncAfterCommit(id, false);

        return TriggerResult.success(id, "Sync triggered");
    }

    /**
     * Triggers a reanalysis (recalculate metrics without refetching data).
     */
    public TriggerResult triggerReanalysis(UUID id) {
        log.info("Triggering reanalysis for analysis: {}", id);

        SpecificationAnalysis entity = findEntityById(id);

        if (entity.getStatus() == AnalysisStatus.RUNNING) {
            return TriggerResult.alreadyRunning(id);
        }

        entity.setStatus(AnalysisStatus.RUNNING);
        entity.setLastError(null);
        repository.save(entity);

        // Async execution after commit
        scheduleSyncAfterCommit(id, true);

        return TriggerResult.success(id, "Reanalysis triggered");
    }

    /**
     * Schedules sync to run after the current transaction commits.
     */
    private void scheduleSyncAfterCommit(UUID analysisId, boolean reanalysisOnly) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    log.debug("Transaction committed, triggering sync for analysis: {}", analysisId);
                    try {
                        if (reanalysisOnly) {
                            syncService.performReanalysisAsync(analysisId);
                        } else {
                            syncService.performSyncAsync(analysisId);
                        }
                    } catch (RuntimeException e) {
                        log.error("Failed to trigger sync after commit for analysis: {}", analysisId, e);
                    }
                }
            });
        } else {
            // No active transaction, trigger sync immediately
            if (reanalysisOnly) {
                syncService.performReanalysisAsync(analysisId);
            } else {
                syncService.performSyncAsync(analysisId);
            }
        }
    }

    public record TriggerResult(UUID analysisId, String status, String message) {
        public static TriggerResult success(UUID id, String message) {
            return new TriggerResult(id, "SUCCESS", message);
        }

        public static TriggerResult alreadyRunning(UUID id) {
            return new TriggerResult(id, "ALREADY_RUNNING", "Analysis is already running");
        }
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
    @Transactional(propagation = Propagation.REQUIRES_NEW)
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
