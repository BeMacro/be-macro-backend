package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.CommitCollectionUseCase;
import com.bemacro.git.application.port.input.PullRequestCollectionUseCase;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;

import com.bemacro.bottleneck.application.service.BottleneckDetectionOrchestrationService;
import com.bemacro.exception.Assert;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.application.port.output.GitAnalysisConfigPort;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;

import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service to handle asynchronous synchronization of analysis data.
 * Separated from DevelopmentAnalysisService to ensure proper transaction
 * handling/isolation.
 */
@Slf4j
@Service
public class AnalysisSyncService {

    private final DevelopmentAnalysisRepository repository;
    private final CommitCollectionUseCase commitCollectionUseCase;
    private final PullRequestCollectionUseCase pullRequestCollectionUseCase;
    private final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;
    private final CommitRepository commitRepository;
    private final PullRequestRepository pullRequestRepository;
    private final BottleneckDetectionOrchestrationService bottleneckDetectionOrchestrationService;
    private final CommitMetricsPersistenceService commitMetricsPersistenceService;
    private final GitAnalysisConfigPort gitAnalysisConfigPort;
    private final AnalysisSyncService self;

    public AnalysisSyncService(
            DevelopmentAnalysisRepository repository,
            CommitCollectionUseCase commitCollectionUseCase,
            PullRequestCollectionUseCase pullRequestCollectionUseCase,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            BottleneckDetectionOrchestrationService bottleneckDetectionOrchestrationService,
            CommitMetricsPersistenceService commitMetricsPersistenceService,
            GitAnalysisConfigPort gitAnalysisConfigPort,
            @Lazy AnalysisSyncService self) {
        this.repository = repository;
        this.commitCollectionUseCase = commitCollectionUseCase;
        this.pullRequestCollectionUseCase = pullRequestCollectionUseCase;
        this.developmentAnalysisSettingsService = developmentAnalysisSettingsService;
        this.commitRepository = commitRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.bottleneckDetectionOrchestrationService = bottleneckDetectionOrchestrationService;
        this.commitMetricsPersistenceService = commitMetricsPersistenceService;
        this.gitAnalysisConfigPort = gitAnalysisConfigPort;
        this.self = self;
    }

    /**
     * Performs the actual sync operation without an outer transaction.
     * Each collection use case runs in its own REQUIRES_NEW transaction; completion is saved in a separate transaction
     * so that a failure in one repo does not mark the whole sync as rollback-only.
     */
    @Async
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void performSyncAsync(UUID analysisId, String token) {
        try {
            log.info("Starting sync for analysis: {}", analysisId);

            DevelopmentAnalysis analysis = Assert.requirePresent(
                    repository.findById(analysisId), GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");

            // Fail-fast: validate settings are configured before starting sync
            developmentAnalysisSettingsService.getSettings(analysisId);

            Instant startDate = toStartOfDayUtc(analysis.getSchedulerConfig().getEffectiveStartDate());
            Instant endDate = Instant.now();
            log.info("Sync date range: {} to {} ({} days)", startDate, endDate, Duration.between(startDate, endDate).toDays());

            List<RepositoryResponse> repositoriesToSync = getRepositoriesToSync(analysis);
            log.info("Syncing {} repositories for analysis: {}", repositoriesToSync.size(), analysisId);

            List<RepoSyncResult> results = new ArrayList<>();
            for (RepositoryResponse repo : repositoriesToSync) {
                results.add(syncSingleRepository(repo, analysis, token, startDate, endDate));
            }

            dispatchFinalStatus(analysis, results, startDate, endDate);
        } catch (Exception e) {
            log.error("Sync failed for analysis: {}", analysisId, e);
            self.markSyncFailedInTransaction(analysisId, e.getMessage() != null ? e.getMessage() : "Sync failed");
        }
    }

    /**
     * Syncs a single repository: collects commits and PRs independently so that a
     * failure in one phase does not skip the other. Any unexpected error (e.g. repo
     * name parsing) is captured as a commit-failure result so the rest of the sync
     * can continue.
     */
    private RepoSyncResult syncSingleRepository(RepositoryResponse repo, DevelopmentAnalysis analysis,
                                                String token, Instant startDate, Instant endDate) {
        RepoSyncResult.RepoSyncResultBuilder result = RepoSyncResult.builder().repoFullName(repo.fullName());
        try {
            String repoFullName = repo.fullName();
            String[] parts = repoFullName.split("/");
            String owner = parts[0];
            String repoName = parts.length > 1 ? parts[1] : repoFullName;
            String repoUrl = repo.cloneUrl() != null ? repo.cloneUrl()
                    : "https://github.com/" + repoFullName;

            log.debug("Syncing repository: {}", repoFullName);
            collectCommitsForRepo(result, repoFullName, repoUrl, analysis, token, startDate, endDate);
            collectPullRequestsForRepo(result, repoFullName, repoUrl, owner, repoName, analysis, token);
        } catch (Exception e) {
            log.error("Failed to sync repository: {}", repo.fullName(), e);
            result.commitFailure(true).commitFailureMessage("Failed to sync repository " + repo.fullName() + ": " + e.getMessage());
        }
        return result.build();
    }

    private void collectCommitsForRepo(RepoSyncResult.RepoSyncResultBuilder result, String repoFullName, String repoUrl,
                                        DevelopmentAnalysis analysis, String token, Instant startDate, Instant endDate) {
        try {
            var commitCommand = new CommitCollectionUseCase.CollectCommitsCommand(
                    analysis.getId(),
                    analysis.getDatasourceId(),
                    repoFullName,
                    repoUrl,
                    token,
                    startDate,
                    endDate);
            var commitResult = commitCollectionUseCase.collectCommits(commitCommand);
            int repoCommits = commitResult != null ? commitResult.commits().size() : 0;
            result.commitCount(repoCommits);
            log.debug("Collected {} commits from {}", repoCommits, repoFullName);

            // A commit-error ratio above the configured threshold means this repo's
            // sync must NOT be reported as a successful analysis, even though the
            // successfully analyzed commits were already saved.
            if (commitResult != null
                    && commitResult.commitErrorRatio() > gitAnalysisConfigPort.getProperties().analysisFailureRatioThreshold()) {
                String message = String.format(
                        "Commit analysis failure ratio %.1f%% exceeded threshold for repo %s (%d/%d commits failed)",
                        commitResult.commitErrorRatio() * 100, repoFullName,
                        commitResult.commitErrorCount(), commitResult.newCommitCount());
                log.warn(message);
                result.commitFailure(true).commitFailureMessage(message);
            } else if (commitResult != null
                    && (commitResult.commitErrorCount() > 0 || commitResult.fileErrorCount() > 0)) {
                log.warn("Commit collection for {} completed with errors below threshold: commitErrors={}, fileErrors={} (permanent={}, transient={})",
                        repoFullName, commitResult.commitErrorCount(), commitResult.fileErrorCount(),
                        commitResult.permanentFailureCount(), commitResult.transientFailureCount());
            }
        } catch (Exception e) {
            log.error("Failed to collect commits for repo: {}", repoFullName, e);
            result.commitFailure(true)
                    .commitFailureMessage("Failed to collect commits for repo " + repoFullName + ": " + e.getMessage());
        }
    }

    private void collectPullRequestsForRepo(RepoSyncResult.RepoSyncResultBuilder result, String repoFullName, String repoUrl,
                                            String owner, String repoName, DevelopmentAnalysis analysis, String token) {
        try {
            var prCommand = PullRequestCollectionUseCase.CollectCommand.builder()
                    .datasourceId(analysis.getDatasourceId())
                    .developmentAnalysisId(analysis.getId())
                    .provider(analysis.getPlatform().name().toLowerCase())
                    .repositoryUrl(repoUrl)
                    .owner(owner)
                    .repo(repoName)
                    .organization(owner)
                    .credentialsKey(token)
                    .build();

            var prResult = pullRequestCollectionUseCase.collectPullRequests(prCommand);
            if (prResult != null && !prResult.isSuccess()) {
                log.warn("PR collection returned failure for repo {}: {}", repoFullName, prResult.getErrorMessage());
                result.prFailure(true);
            }
            int repoPrs = prResult != null ? prResult.getTotalPullRequests() : 0;
            result.prCount(repoPrs);
            log.debug("Collected {} PRs from {}", repoPrs, repoFullName);
        } catch (Exception e) {
            log.error("Failed to collect PRs for repo: {}", repoFullName, e);
            result.prFailure(true);
        }
    }

    /**
     * Aggregates per-repo results and dispatches the final sync status via a
     * REQUIRES_NEW transaction so the persistence boundary is clean.
     */
    private void dispatchFinalStatus(DevelopmentAnalysis analysis, List<RepoSyncResult> results,
                                     Instant startDate, Instant endDate) {
        UUID analysisId = analysis.getId();
        int newCommitCount = results.stream().mapToInt(RepoSyncResult::getCommitCount).sum();
        int newPrCount = results.stream().mapToInt(RepoSyncResult::getPrCount).sum();
        boolean commitFailureThresholdExceeded = results.stream().anyMatch(RepoSyncResult::isCommitFailure);
        boolean prSyncFailed = results.stream().anyMatch(RepoSyncResult::isPrFailure);

        if (commitFailureThresholdExceeded) {
            String message = results.stream()
                    .map(RepoSyncResult::getCommitFailureMessage)
                    .filter(java.util.Objects::nonNull)
                    .findFirst()
                    .orElse("Commit synchronization failed for one or more repositories");
            self.markSyncFailedInTransaction(analysisId, message);
        } else if (prSyncFailed) {
            self.markSyncFailedInTransaction(analysisId, "PR synchronization failed for one or more repositories");
        } else {
            self.completeSyncInTransaction(analysisId, results.size(),
                    newCommitCount, newPrCount, startDate, endDate);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeSyncInTransaction(UUID analysisId, int repoCount,
            int newCommitCount, int newPrCount, Instant startDate, Instant endDate) {
        DevelopmentAnalysis analysis = Assert.requirePresent(
                repository.findById(analysisId), GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");
        UUID analysisUuid = analysis.getId();

        String repoName = analysis.getRepositoryFullName();
        long totalCommitCount = commitRepository.count(CommitFilterCriteria.builder()
                .developmentAnalysisId(analysisUuid)
                .repositoryFullName(repoName)
                .build());
        long totalPrCount = pullRequestRepository.count(PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisUuid)
                .targetRepoFullName(repoName)
                .build());

        analysis.completeAnalysis((int) totalCommitCount, (int) totalPrCount);
        repository.save(analysis);

        log.info(
                "Sync completed for analysis: {} - Repos: {}, New Commits: {}, Total Commits: {}, New PRs: {}, Total PRs: {}",
                analysisId, repoCount, newCommitCount, totalCommitCount, newPrCount, totalPrCount);

        runPostSyncSteps(analysisId, startDate, endDate);
    }

    /**
     * Post-sync fan-out: commit metrics calculation and bottleneck detection.
     * Failures here must NOT roll back the (already committed) sync completion.
     */
    private void runPostSyncSteps(UUID analysisId, Instant startDate, Instant endDate) {
        runStepSafely("Commit metrics calculation", analysisId,
                () -> {
                    int metricsCalculated = commitMetricsPersistenceService.calculateAndPersistMetrics(analysisId);
                    log.info("Calculated metrics for {} commits in analysis: {}", metricsCalculated, analysisId);
                });
        runStepSafely("Bottleneck detection after sync", analysisId,
                () -> bottleneckDetectionOrchestrationService.runDetection(analysisId, startDate, endDate));
    }

    private void runStepSafely(String stepName, UUID analysisId, Runnable step) {
        try {
            step.run();
        } catch (Exception ex) {
            log.warn("{} failed for analysis {}: {}", stepName, analysisId, ex.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSyncFailedInTransaction(UUID analysisId, String message) {
        try {
            DevelopmentAnalysis analysis = repository.findById(analysisId).orElse(null);
            if (analysis != null) {
                analysis.failAnalysis(message != null ? message : "Sync failed");
                repository.save(analysis);
            }
        } catch (Exception ex) {
            log.error("Failed to update analysis status after sync error", ex);
        }
    }

    private List<RepositoryResponse> getRepositoriesToSync(DevelopmentAnalysis analysis) {
        String repoFullName = analysis.getRepositoryFullName();
        return List.of(RepositoryResponse.builder()
                .id("single")
                .name(repoFullName.contains("/") ? repoFullName.split("/")[1] : repoFullName)
                .fullName(repoFullName)
                .cloneUrl(analysis.getRepositoryUrl())
                .build());
    }

    private static Instant toStartOfDayUtc(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    /**
     * Per-repo sync outcome aggregated to drive the final status dispatch.
     */
    @Builder
    private static final class RepoSyncResult {
        private final String repoFullName;
        @Builder.Default
        private int commitCount = 0;
        @Builder.Default
        private int prCount = 0;
        @Builder.Default
        private boolean commitFailure = false;
        @Builder.Default
        private boolean prFailure = false;
        private String commitFailureMessage;

        String getRepoFullName() {
            return repoFullName;
        }

        int getCommitCount() {
            return commitCount;
        }

        int getPrCount() {
            return prCount;
        }

        boolean isCommitFailure() {
            return commitFailure;
        }

        boolean isPrFailure() {
            return prFailure;
        }

        String getCommitFailureMessage() {
            return commitFailureMessage;
        }
    }
}