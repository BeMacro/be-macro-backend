package com.bemacro.git.application.service.sync;

import com.bemacro.bottleneck.application.service.BottleneckDetectionOrchestrationService;
import com.bemacro.exception.Assert;
import com.bemacro.git.application.port.output.BottleneckDetectionResultRepository;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.application.port.output.DatasourcePort;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PrBottleneckRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.port.output.PullRequestSyncStateRepository;
import com.bemacro.git.application.service.AnalysisSyncService;
import com.bemacro.git.application.service.CommitMetricsPersistenceService;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.ZoneOffset;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisSyncTriggerService {

    private final DevelopmentAnalysisRepository repository;
    private final AnalysisSyncService analysisSyncService;
    private final DatasourcePort datasourcePort;
    private final CommitRepository commitRepository;
    private final PullRequestRepository pullRequestRepository;
    private final PullRequestSyncStateRepository pullRequestSyncStateRepository;
    private final PrBottleneckRepository prBottleneckRepository;
    private final BottleneckDetectionResultRepository bottleneckDetectionResultRepository;
    private final BottleneckDetectionOrchestrationService bottleneckDetectionOrchestrationService;
    private final CommitMetricsPersistenceService commitMetricsPersistenceService;

    @Transactional
    public TriggerResult triggerSync(UUID id) {
        log.info("Triggering sync for analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (analysis.getStatus() == AnalysisStatus.RUNNING) {
            return TriggerResult.alreadyRunning(id);
        }

        analysis.startAnalysis();
        repository.save(analysis);

        scheduleSyncAfterCommit(id);

        log.info("Sync triggered for analysis: {}", id);
        return TriggerResult.success(id, 0, 0);
    }

    @Transactional
    public TriggerResult triggerReanalysis(UUID id) {
        log.info("Triggering reanalysis for: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (analysis.getStatus() == AnalysisStatus.RUNNING) {
            return TriggerResult.alreadyRunning(id);
        }

        analysis.startAnalysis();
        repository.save(analysis);

        try {
            int metricsCalculated = commitMetricsPersistenceService.calculateAndPersistMetrics(id);
            log.info("Recalculated metrics for {} commits during reanalysis: {}", metricsCalculated, id);
        } catch (Exception ex) {
            log.warn("Commit metrics calculation during reanalysis failed for {}: {}", id, ex.getMessage());
        }

        try {
            var start = analysis.getSchedulerConfig().getEffectiveStartDate().atStartOfDay(ZoneOffset.UTC).toInstant();
            var end = Instant.now();
            bottleneckDetectionOrchestrationService.runDetection(id, start, end);
        } catch (Exception ex) {
            log.warn("Bottleneck detection during reanalysis failed for {}: {}", id, ex.getMessage());
        }

        long totalCommits = commitRepository.count(com.bemacro.git.domain.query.CommitFilterCriteria.byAnalysis(id));
        long totalPrs = pullRequestRepository.count(com.bemacro.git.domain.query.PullRequestFilterCriteria.builder()
                .developmentAnalysisId(id).build());
        analysis.completeAnalysis((int) totalCommits, (int) totalPrs);
        repository.save(analysis);

        log.info("Reanalysis completed for: {}", id);
        return TriggerResult.success(id, (int) totalCommits, (int) totalPrs);
    }

    public void scheduleSyncAfterCommit(UUID analysisId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    log.debug("Transaction committed, triggering sync for analysis: {}", analysisId);
                    try {
                        triggerSyncInternal(analysisId);
                    } catch (Exception e) {
                        log.error("Failed to trigger sync after commit for analysis: {}", analysisId, e);
                    }
                }
            });
        } else {
            triggerSyncInternal(analysisId);
        }
    }

    private void triggerSyncInternal(UUID analysisId) {
        log.info("Triggering sync for analysis: {}", analysisId);
        DevelopmentAnalysis analysis = Assert.requirePresent(repository.findById(analysisId),
                GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");
        String token = datasourcePort.getToken(analysis.getDatasourceId());
        analysisSyncService.performSyncAsync(analysisId, token);
    }

    private DevelopmentAnalysis getById(UUID id) {
        return Assert.requirePresent(repository.findById(id),
                GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");
    }

    public record TriggerResult(UUID analysisId, int commits, int prs, String message) {
        public static TriggerResult success(UUID id, int commits, int prs) {
            return new TriggerResult(id, commits, prs, "Success");
        }

        public static TriggerResult alreadyRunning(UUID id) {
            return new TriggerResult(id, 0, 0, "Already running");
        }

        public static TriggerResult failure(UUID id, String message) {
            return new TriggerResult(id, 0, 0, message);
        }
    }
}
