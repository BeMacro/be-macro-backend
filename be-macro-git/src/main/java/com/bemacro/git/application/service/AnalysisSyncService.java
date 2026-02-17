package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.CommitCollectionUseCase;
import com.bemacro.git.application.port.input.PullRequestCollectionUseCase;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.bottleneck.application.service.BottleneckDetectionOrchestrationService;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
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
    private final ScmIntegrationPort scmIntegrationPort;
    private final BottleneckDetectionOrchestrationService bottleneckDetectionOrchestrationService;
    private final CommitMetricsPersistenceService commitMetricsPersistenceService;
    private final AnalysisSyncService self;

    public AnalysisSyncService(
            DevelopmentAnalysisRepository repository,
            CommitCollectionUseCase commitCollectionUseCase,
            PullRequestCollectionUseCase pullRequestCollectionUseCase,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            ScmIntegrationPort scmIntegrationPort,
            BottleneckDetectionOrchestrationService bottleneckDetectionOrchestrationService,
            CommitMetricsPersistenceService commitMetricsPersistenceService,
            @Lazy AnalysisSyncService self) {
        this.repository = repository;
        this.commitCollectionUseCase = commitCollectionUseCase;
        this.pullRequestCollectionUseCase = pullRequestCollectionUseCase;
        this.developmentAnalysisSettingsService = developmentAnalysisSettingsService;
        this.commitRepository = commitRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.scmIntegrationPort = scmIntegrationPort;
        this.bottleneckDetectionOrchestrationService = bottleneckDetectionOrchestrationService;
        this.commitMetricsPersistenceService = commitMetricsPersistenceService;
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

            DevelopmentAnalysis analysis = repository.findById(analysisId)
                    .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

            developmentAnalysisSettingsService.getSettings(analysisId);

            // Calculate date range
            Instant endDate = Instant.now();
            java.time.LocalDate effectiveStartDate = analysis.getSchedulerConfig().getEffectiveStartDate();
            Instant startDate = effectiveStartDate.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();

            log.info("Sync date range: {} to {} ({} days)", startDate, endDate,
                    java.time.Duration.between(startDate, endDate).toDays());

            String selectionMode = analysis.getSelectionMode();
            int newCommitCount = 0;
            int newPrCount = 0;

            // Get repositories to sync based on selection mode
            List<RepositoryResponse> repositoriesToSync = getRepositoriesToSync(analysis, token);

            log.info("Syncing {} repositories for analysis: {} (mode: {})",
                    repositoriesToSync.size(), analysisId, selectionMode);

            // Sync each repository
            for (RepositoryResponse repo : repositoriesToSync) {
                try {
                    String repoFullName = repo.fullName();
                    String[] parts = repoFullName.split("/");
                    String owner = parts[0];
                    String repoName = parts.length > 1 ? parts[1] : repoFullName;
                    String repoUrl = repo.cloneUrl() != null ? repo.cloneUrl()
                            : "https://github.com/" + repoFullName;

                    log.debug("Syncing repository: {}", repoFullName);

                    // Collect commits for this repo
                    try {
                        var commitCommand = new CommitCollectionUseCase.CollectCommitsCommand(
                                analysisId,
                                analysis.getDatasourceId(),
                                repoFullName,
                                repoUrl,
                                token,
                                startDate,
                                endDate);
                        var commits = commitCollectionUseCase.collectCommits(commitCommand);
                        int repoCommits = commits != null ? commits.size() : 0;
                        newCommitCount += repoCommits;
                        log.debug("Collected {} commits from {}", repoCommits, repoFullName);
                    } catch (Exception e) {
                        log.error("Failed to collect commits for repo: {}", repoFullName, e);
                    }

                    // Collect PRs for this repo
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
                        int repoPrs = prResult != null ? prResult.getTotalPullRequests() : 0;
                        newPrCount += repoPrs;
                        log.debug("Collected {} PRs from {}", repoPrs, repoFullName);
                    } catch (Exception e) {
                        log.error("Failed to collect PRs for repo: {}", repoFullName, e);
                    }

                } catch (Exception e) {
                    log.error("Failed to sync repository: {}", repo.fullName(), e);
                }
            }

            self.completeSyncInTransaction(analysisId, selectionMode, repositoriesToSync.size(),
                    newCommitCount, newPrCount, startDate, endDate);

        } catch (Exception e) {
            log.error("Sync failed for analysis: {}", analysisId, e);
            self.markSyncFailedInTransaction(analysisId, e.getMessage() != null ? e.getMessage() : "Sync failed");
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeSyncInTransaction(UUID analysisId, String selectionMode, int repoCount,
            int newCommitCount, int newPrCount, Instant startDate, Instant endDate) {
        DevelopmentAnalysis analysis = repository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));
        UUID analysisUuid = analysis.getId();

        long totalCommitCount = 0;
        long totalPrCount = 0;

        switch (selectionMode) {
            case "ALL_ACCESSIBLE" -> {
                totalCommitCount = commitRepository.count(CommitFilterCriteria.builder().developmentAnalysisId(analysisUuid).build());
                totalPrCount = pullRequestRepository.count(PullRequestFilterCriteria.builder().developmentAnalysisId(analysisUuid).build());
            }
            case "FILTER_BY_ORG" -> {
                String org = analysis.getOrganization();
                String prefix = org + "/";
                totalCommitCount = commitRepository.count(CommitFilterCriteria.builder()
                        .developmentAnalysisId(analysisUuid)
                        .repositoryFullNamePrefix(prefix)
                        .build());
                totalPrCount = pullRequestRepository.count(PullRequestFilterCriteria.builder()
                        .developmentAnalysisId(analysisUuid)
                        .targetRepoFullNamePrefix(prefix)
                        .build());
            }
            case "SINGLE_REPO" -> {
                String repoName = analysis.getRepositoryFullName();
                totalCommitCount = commitRepository.count(CommitFilterCriteria.builder()
                        .developmentAnalysisId(analysisUuid)
                        .repositoryFullName(repoName)
                        .build());
                totalPrCount = pullRequestRepository.count(PullRequestFilterCriteria.builder()
                        .developmentAnalysisId(analysisUuid)
                        .targetRepoFullName(repoName)
                        .build());
            }
            default -> {
                String repoName = analysis.getRepositoryFullName();
                String org = analysis.getOrganization();

                if (repoName != null && !repoName.equals("*") && !repoName.contains("*")) {
                    log.warn("Unknown selectionMode '{}' for analysis {}, inferring SINGLE_REPO for {}",
                            selectionMode, analysisId, repoName);
                    totalCommitCount = commitRepository.count(CommitFilterCriteria.builder()
                            .developmentAnalysisId(analysisUuid)
                            .repositoryFullName(repoName)
                            .build());
                    totalPrCount = pullRequestRepository.count(PullRequestFilterCriteria.builder()
                            .developmentAnalysisId(analysisUuid)
                            .targetRepoFullName(repoName)
                            .build());
                } else if (org != null && !org.equals("*")
                        && (repoName == null || repoName.equals("*") || repoName.startsWith(org + "/*"))) {
                    log.warn("Unknown selectionMode '{}' for analysis {}, inferring FILTER_BY_ORG for {}",
                            selectionMode, analysisId, org);
                    String prefix = org + "/";
                    totalCommitCount = commitRepository.count(CommitFilterCriteria.builder()
                            .developmentAnalysisId(analysisUuid)
                            .repositoryFullNamePrefix(prefix)
                            .build());
                    totalPrCount = pullRequestRepository.count(PullRequestFilterCriteria.builder()
                            .developmentAnalysisId(analysisUuid)
                            .targetRepoFullNamePrefix(prefix)
                            .build());
                } else {
                    log.warn("Unknown selectionMode '{}' for analysis {}, falling back to ALL count", selectionMode,
                            analysisId);
                    totalCommitCount = commitRepository.count(CommitFilterCriteria.builder().developmentAnalysisId(analysisUuid).build());
                    totalPrCount = pullRequestRepository.count(PullRequestFilterCriteria.builder().developmentAnalysisId(analysisUuid).build());
                }
            }
        }

        analysis.completeAnalysis((int) totalCommitCount, (int) totalPrCount);
        repository.save(analysis);

        log.info(
                "Sync completed for analysis: {} - Repos: {}, New Commits: {}, Total Commits: {}, New PRs: {}, Total PRs: {}",
                analysisId, repoCount, newCommitCount, totalCommitCount, newPrCount, totalPrCount);

        // Calculate and persist commit metrics (contribution score, work type breakdown)
        try {
            int metricsCalculated = commitMetricsPersistenceService.calculateAndPersistMetrics(analysisId);
            log.info("Calculated metrics for {} commits in analysis: {}", metricsCalculated, analysisId);
        } catch (Exception ex) {
            log.warn("Commit metrics calculation failed for analysis {}: {}", analysisId, ex.getMessage());
        }

        try {
            bottleneckDetectionOrchestrationService.runDetection(analysisId, startDate, endDate);
        } catch (Exception ex) {
            log.warn("Bottleneck detection after sync failed for analysis {}: {}", analysisId, ex.getMessage());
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

    /**
     * Gets the list of repositories to sync based on selection mode.
     */
    private List<RepositoryResponse> getRepositoriesToSync(DevelopmentAnalysis analysis, String token) {
        String selectionMode = analysis.getSelectionMode();
        String platform = analysis.getPlatform().name();

        switch (selectionMode) {
            case "ALL_ACCESSIBLE":
                // Get all repositories accessible with the token
                log.info("Fetching all accessible repositories for platform: {}", platform);
                return scmIntegrationPort.listAccessibleRepositories(token, platform);

            case "FILTER_BY_ORG":
                // Get all repositories in the organization
                String org = analysis.getOrganization();
                log.info("Fetching repositories for organization: {} on platform: {}", org, platform);
                // Determine if personal based on org name (simple heuristic)
                boolean isPersonal = org != null && org.toLowerCase().contains("personal");
                return scmIntegrationPort.listRepositories(token, platform, org, isPersonal);

            case "SINGLE_REPO":
            default:
                // Single repository - create a mock RepositoryResponse
                String repoFullName = analysis.getRepositoryFullName();
                String repoUrl = analysis.getRepositoryUrl();

                if (repoFullName == null || repoFullName.equals("*")) {
                    log.warn("SINGLE_REPO mode but no valid repositoryFullName");
                    return List.of();
                }

                return List.of(RepositoryResponse.builder()
                        .id("single")
                        .name(repoFullName.contains("/") ? repoFullName.split("/")[1] : repoFullName)
                        .fullName(repoFullName)
                        .cloneUrl(repoUrl)
                        .build());
        }
    }
}
