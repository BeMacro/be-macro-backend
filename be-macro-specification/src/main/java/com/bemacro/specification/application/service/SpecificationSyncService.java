package com.bemacro.specification.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static com.bemacro.exception.Assert.requirePresent;
import com.bemacro.exception.ErrorCode;

/**
 * Service to handle asynchronous synchronization of specification data.
 * Ensures proper transaction handling and isolation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpecificationSyncService {

    private final WorkItemCollectorService collectorService;
    private final WorkItemProcessorService processorService;
    private final SpecificationAnalysisService analysisService;

    /**
     * Performs the actual sync operation (Collector + Processor).
     * Runs in a new transaction to avoid affecting the caller's transaction.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void performSyncAsync(UUID analysisId) {
        try {
            log.info("Starting async sync for specification analysis: {}", analysisId);
            collectorService.syncAnalysis(analysisId);
            log.info("Async sync completed for specification analysis: {}", analysisId);
        } catch (RuntimeException e) {
            log.error("Async sync failed for specification analysis: {}", analysisId, e);
            analysisService.updateSyncFailure(analysisId, e.getMessage());
        }
    }

    /**
     * Performs reanalysis only (Processor).
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void performReanalysisAsync(UUID analysisId) {
        try {
            log.info("Starting async reanalysis for specification analysis: {}", analysisId);
            processorService.processAnalysis(analysisId);
            log.info("Async reanalysis completed for specification analysis: {}", analysisId);
        } catch (RuntimeException e) {
            log.error("Async reanalysis failed for specification analysis: {}", analysisId, e);
            analysisService.updateSyncFailure(analysisId, e.getMessage());
        }
    }
}
