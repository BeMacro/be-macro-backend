package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.DevelopmentSettingsUseCase;
import com.bemacro.git.application.port.output.DatasourcePort;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.git.domain.port.output.CommitRepository;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.infrastructure.adapter.web.dto.BatchAnalysisCreationResult;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRuleConfigRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.infrastructure.adapter.web.dto.BottleneckRuleOverride;
import com.bemacro.git.infrastructure.adapter.web.dto.CreateDevelopmentAnalysisRequest;
import com.bemacro.git.infrastructure.adapter.web.dto.SourceDisplayDto;
import com.bemacro.git.infrastructure.adapter.web.dto.UpdateDevelopmentAnalysisRequest;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for managing DevelopmentAnalysis entities.
 *
 * @author Omer Karabas
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DevelopmentAnalysisService {

    private final DevelopmentAnalysisRepository repository;
    private final AnalysisSyncService analysisSyncService;
    private final DatasourcePort datasourcePort;
    private final ScmIntegrationPort scmIntegrationPort;
    private final CommitRepository commitRepository;
    private final PullRequestRepository pullRequestRepository;
    private final DevelopmentSettingsUseCase developmentSettingsUseCase;
    private final DevelopmentAnalysisRuleConfigRepository ruleConfigRepository;
    private final com.bemacro.settings.application.service.WorkScheduleService workScheduleService;

    /**
     * Creates development analysis/analyses based on request configuration.
     * 
     * For COMBINED mode or single repo: Creates single analysis
     * For SEPARATE mode: Creates multiple analyses (one per org/repo)
     * 
     * @return BatchAnalysisCreationResult with created analysis details
     */
    @Transactional
    public BatchAnalysisCreationResult createAnalyses(CreateDevelopmentAnalysisRequest request) {
        log.info("Creating development analysis: {}, analysisMode: {}", request.name(), request.analysisMode());

        // Determine selection mode
        String rawSelectionMode = request.selectionMode() != null ? request.selectionMode() : "SINGLE_REPO";
        String selectionMode = normalizeSelectionMode(rawSelectionMode, request.filterMode());

        // Check if SEPARATE mode with multi-repo selection
        boolean isSeparateMode = request.isSeparateMode();
        boolean isMultiRepoSelection = "ALL_ACCESSIBLE".equals(selectionMode) || "FILTER_BY_ORG".equals(selectionMode);

        if (isSeparateMode && isMultiRepoSelection) {
            return createSeparateAnalyses(request, selectionMode);
        } else {
            // COMBINED mode or single repo - create single analysis
            DevelopmentAnalysis analysis = createSingleAnalysis(request, selectionMode);
            return BatchAnalysisCreationResult.single(analysis.getId(), analysis.getName());
        }
    }

    /**
     * Legacy create method for backward compatibility.
     * Delegates to createAnalyses and returns the first created analysis.
     */
    @Transactional
    public DevelopmentAnalysis create(CreateDevelopmentAnalysisRequest request) {
        BatchAnalysisCreationResult result = createAnalyses(request);

        if (result.analyses().isEmpty()) {
            throw new IllegalStateException("No analyses were created");
        }

        // Return the first created analysis
        UUID firstAnalysisId = result.analyses().get(0).id();
        return getById(firstAnalysisId);
    }

    /**
     * Creates a single analysis (COMBINED mode or single repo).
     */
    private DevelopmentAnalysis createSingleAnalysis(CreateDevelopmentAnalysisRequest request, String selectionMode) {
        String organization = request.organization();
        String repositoryFullName = request.repositoryFullName();
        String repositoryUrl = request.repositoryUrl();

        if ("ALL_ACCESSIBLE".equals(selectionMode)) {
            organization = organization != null ? organization : "*";
            repositoryFullName = "*";
            repositoryUrl = null;
            log.info("Creating COMBINED ALL_ACCESSIBLE analysis for datasource: {}", request.datasourceId());
        } else if ("FILTER_BY_ORG".equals(selectionMode)) {
            repositoryFullName = organization != null ? organization + "/*" : "*";
            repositoryUrl = null;
            log.info("Creating COMBINED FILTER_BY_ORG analysis for org: {}", organization);
        } else {
            // Single repo mode - check for duplicate
            if (repositoryFullName != null && repository.existsByDatasourceIdAndRepositoryFullName(
                    request.datasourceId(), repositoryFullName)) {
                throw new IllegalArgumentException(
                        "Analysis already exists for this repository: " + repositoryFullName);
            }
        }

        DevelopmentAnalysis analysis = buildAnalysis(request, selectionMode, organization, repositoryFullName,
                repositoryUrl, request.name());
        List<SourceDisplayDto> sourceDisplays = computeSourceDisplays(request, selectionMode, organization, repositoryFullName);
        if (sourceDisplays != null && !sourceDisplays.isEmpty()) {
            try {
                analysis.setSourceDisplays(new ObjectMapper().writeValueAsString(sourceDisplays));
            } catch (Exception e) {
                log.warn("Could not serialize source displays for analysis", e);
            }
        }
        DevelopmentAnalysis saved = repository.save(analysis);
        log.info("Created development analysis with ID: {}, selectionMode: {}", saved.getId(), selectionMode);

        // Apply bottleneck overrides if present
        handleBottleneckOverrides(saved.getId(), request.bottleneckOverrides());

        // Apply Work Schedule override if present
        if (request.workScheduleOverride() != null) {
            String contextName = "analysis:" + saved.getId();
            log.info("Applying Work Schedule override for analysis: {}", saved.getId());
            workScheduleService.updateWorkSchedule(contextName, request.workScheduleOverride());
        }

        // Schedule sync to run after transaction commits
        scheduleSyncAfterCommit(saved.getId());

        return saved;
    }

    /**
     * Schedules sync to run after the current transaction commits.
     * This ensures the analysis is persisted before async sync starts.
     */
    private void scheduleSyncAfterCommit(UUID analysisId) {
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
            // No active transaction, trigger sync immediately
            triggerSyncInternal(analysisId);
        }
    }

    /**
     * Internal method to trigger sync without transaction annotation.
     */
    private void triggerSyncInternal(UUID analysisId) {
        log.info("Triggering sync for analysis: {}", analysisId);
        analysisSyncService.performSyncAsync(analysisId, null);
    }

    /**
     * Creates separate analyses based on separateBy configuration.
     * 
     * BY_ORGANIZATIONS: One analysis per organization
     * BY_REPOSITORIES: One analysis per repository
     */
    private BatchAnalysisCreationResult createSeparateAnalyses(CreateDevelopmentAnalysisRequest request,
            String selectionMode) {
        String platform = request.platform().toUpperCase();
        String token = datasourcePort.getToken(request.datasourceId());

        List<BatchAnalysisCreationResult.CreatedAnalysisSummary> createdAnalyses = new ArrayList<>();
        String separateBy = request.isSeparateByOrganizations() ? "ORGANIZATIONS" : "REPOSITORIES";

        if (request.isSeparateByOrganizations() && "ALL_ACCESSIBLE".equals(selectionMode)) {
            // SEPARATE BY ORGANIZATIONS - Create one analysis per organization
            List<OrganizationResponse> organizations = scmIntegrationPort.listOrganizations(token, platform);

            if (organizations.isEmpty()) {
                log.warn("No organizations found for datasource: {}", request.datasourceId());
                throw new IllegalArgumentException(
                        "No organizations found. Cannot create separate analyses by organizations.");
            }

            log.info("Creating {} separate analyses (by organizations) for datasource: {}",
                    organizations.size(), request.datasourceId());

            for (OrganizationResponse org : organizations) {
                String analysisName = org.name() + " - All Repositories";

                DevelopmentAnalysis analysis = buildAnalysis(
                        request,
                        "FILTER_BY_ORG",
                        org.id(),
                        org.id() + "/*",
                        null,
                        analysisName);
                boolean personal = org.name() != null && org.name().contains("(personal)");
                List<SourceDisplayDto> displayList = List.of(new SourceDisplayDto(org.id(), org.avatarUrl(), personal));
                try {
                    analysis.setSourceDisplays(new ObjectMapper().writeValueAsString(displayList));
                } catch (Exception e) {
                    log.warn("Could not serialize source displays for org {}", org.id(), e);
                }
                DevelopmentAnalysis saved = repository.save(analysis);

                // Apply bottleneck overrides if present
                handleBottleneckOverrides(saved.getId(), request.bottleneckOverrides());

                // Apply Work Schedule override if present
                if (request.workScheduleOverride() != null) {
                    String contextName = "analysis:" + saved.getId();
                    workScheduleService.updateWorkSchedule(contextName, request.workScheduleOverride());
                }

                scheduleSyncAfterCommit(saved.getId());

                createdAnalyses.add(BatchAnalysisCreationResult.CreatedAnalysisSummary.builder()
                        .id(saved.getId())
                        .name(saved.getName())
                        .organization(org.id())
                        .repositoryFullName("*")
                        .status(saved.getStatus().name())
                        .build());
            }
        } else {
            // SEPARATE BY REPOSITORIES - Create one analysis per repository
            List<RepositoryResponse> repositories;

            if ("ALL_ACCESSIBLE".equals(selectionMode)) {
                repositories = scmIntegrationPort.listAccessibleRepositories(token, platform);
            } else if ("FILTER_BY_ORG".equals(selectionMode)) {
                String org = request.organization();
                boolean isPersonal = org != null && org.contains("(personal)");
                repositories = scmIntegrationPort.listRepositories(token, platform, org, isPersonal);
            } else {
                throw new IllegalArgumentException(
                        "SEPARATE mode requires ALL_ACCESSIBLE or FILTER_BY_ORG selection mode");
            }

            if (repositories.isEmpty()) {
                log.warn("No repositories found for datasource: {}", request.datasourceId());
                throw new IllegalArgumentException("No repositories found. Cannot create separate analyses.");
            }

            log.info("Creating {} separate analyses (by repositories) for datasource: {}",
                    repositories.size(), request.datasourceId());

            for (RepositoryResponse repo : repositories) {
                // Skip if analysis already exists for this repo
                if (repository.existsByDatasourceIdAndRepositoryFullName(request.datasourceId(), repo.fullName())) {
                    log.info("Skipping repository {} - analysis already exists", repo.fullName());
                    continue;
                }

                String[] parts = repo.fullName().split("/");
                String org = parts.length > 1 ? parts[0] : null;

                DevelopmentAnalysis analysis = buildAnalysis(
                        request,
                        "SINGLE_REPO",
                        org,
                        repo.fullName(),
                        repo.cloneUrl(),
                        repo.fullName());

                DevelopmentAnalysis saved = repository.save(analysis);
                scheduleSyncAfterCommit(saved.getId());

                createdAnalyses.add(BatchAnalysisCreationResult.CreatedAnalysisSummary.builder()
                        .id(saved.getId())
                        .name(saved.getName())
                        .organization(org)
                        .repositoryFullName(repo.fullName())
                        .status(saved.getStatus().name())
                        .build());
            }
        }

        log.info("Created {} separate analyses", createdAnalyses.size());
        return BatchAnalysisCreationResult.batch(createdAnalyses, separateBy);
    }

    /**
     * Builds a DevelopmentAnalysis entity with common configuration.
     */
    private DevelopmentAnalysis buildAnalysis(CreateDevelopmentAnalysisRequest request,
            String selectionMode,
            String organization,
            String repositoryFullName,
            String repositoryUrl,
            String name) {
        return DevelopmentAnalysis.builder()
                .datasourceId(request.datasourceId())
                .name(name)
                .description(request.description())
                .platform(SCMPlatform.valueOf(request.platform().toUpperCase()))
                .selectionMode(selectionMode)
                .organization(organization)
                .repositoryFullName(repositoryFullName)
                .repositoryUrl(repositoryUrl)
                .defaultBranch(request.defaultBranch() != null ? request.defaultBranch() : "main")
                .status(AnalysisStatus.PENDING)
                .settings(request.settings() != null ? request.settings() : AnalysisSettings.empty())
                .exclusionConfig(
                        request.exclusionConfig() != null ? request.exclusionConfig() : ExclusionConfig.empty())
                .schedulerConfig(request.schedulerConfig() != null ? request.schedulerConfig()
                        : SchedulerConfig.defaultEnabled())
                .createdBy(request.createdBy())
                .build();
    }

    /**
     * Computes source display list (org/user avatars for card) from SCM.
     * Personal = do not show user avatar on frontend. Only GITHUB/GITLAB supported.
     */
    private List<SourceDisplayDto> computeSourceDisplays(CreateDevelopmentAnalysisRequest request,
            String selectionMode, String organization, String repositoryFullName) {
        String platform = request.platform() != null ? request.platform().toUpperCase() : "";
        if (!"GITHUB".equals(platform) && !"GITLAB".equals(platform)) {
            return List.of();
        }
        String token;
        try {
            token = datasourcePort.getToken(request.datasourceId());
        } catch (Exception e) {
            log.debug("Could not get token for source displays: {}", e.getMessage());
            return List.of();
        }
        List<OrganizationResponse> orgs;
        try {
            orgs = scmIntegrationPort.listOrganizations(token, platform);
        } catch (Exception e) {
            log.warn("Could not list organizations for source displays", e);
            return List.of();
        }
        if (orgs == null || orgs.isEmpty()) {
            return List.of();
        }
        if ("ALL_ACCESSIBLE".equals(selectionMode)) {
            return orgs.stream()
                    .filter(o -> o.name() != null && !o.name().contains("(personal)"))
                    .limit(10)
                    .map(o -> new SourceDisplayDto(o.id(), o.avatarUrl(), false))
                    .toList();
        }
        if ("FILTER_BY_ORG".equals(selectionMode) && organization != null && !organization.isBlank()) {
            Optional<OrganizationResponse> match = orgs.stream()
                    .filter(o -> organization.equals(o.id()) || organization.equals(o.name()))
                    .findFirst();
            return match.map(o -> List.of(new SourceDisplayDto(o.id(), o.avatarUrl(), o.name() != null && o.name().contains("(personal)"))))
                    .orElse(List.of(new SourceDisplayDto(organization, null, true)));
        }
        if ("SINGLE_REPO".equals(selectionMode) && repositoryFullName != null && repositoryFullName.contains("/")) {
            String owner = repositoryFullName.split("/")[0].trim();
            Optional<OrganizationResponse> match = orgs.stream()
                    .filter(o -> owner.equals(o.id()))
                    .findFirst();
            boolean personal = match.map(o -> o.name() != null && o.name().contains("(personal)") || o.avatarUrl() == null || o.avatarUrl().isBlank())
                    .orElse(true);
            String avatarUrl = (match.isPresent() && !personal) ? match.get().avatarUrl() : null;
            return List.of(new SourceDisplayDto(owner, avatarUrl, personal));
        }
        return List.of();
    }

    /**
     * Normalizes selection mode from frontend values to backend constants.
     * Frontend sends: 'all_accessible', 'filter_by' with filterMode
     * Backend expects: 'ALL_ACCESSIBLE', 'FILTER_BY_ORG', 'SINGLE_REPO'
     */
    private String normalizeSelectionMode(String rawSelectionMode, String filterMode) {
        if (rawSelectionMode == null) {
            return "SINGLE_REPO";
        }
        String normalized = rawSelectionMode.toLowerCase().replace("-", "_");

        // Map frontend values to backend constants
        return switch (normalized) {
            case "all_accessible" -> "ALL_ACCESSIBLE";
            case "filter_by" -> {
                // Use filterMode to determine actual mode
                if (filterMode == null) {
                    yield "SINGLE_REPO";
                }
                yield switch (filterMode.toLowerCase()) {
                    case "org_all" -> "FILTER_BY_ORG";
                    case "org_repo", "url" -> "SINGLE_REPO";
                    default -> "SINGLE_REPO";
                };
            }
            case "filter_by_org" -> "FILTER_BY_ORG";
            case "single_repo" -> "SINGLE_REPO";
            default -> "SINGLE_REPO";
        };
    }

    @Transactional
    public DevelopmentAnalysis update(UUID id, UpdateDevelopmentAnalysisRequest request) {
        log.info("Updating development analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (request.name() != null) {
            analysis.setName(request.name());
        }
        if (request.description() != null) {
            analysis.setDescription(request.description());
        }
        if (request.defaultBranch() != null) {
            analysis.setDefaultBranch(request.defaultBranch());
        }
        if (request.settings() != null) {
            analysis.setSettings(request.settings());
        }
        if (request.exclusionConfig() != null) {
            analysis.setExclusionConfig(request.exclusionConfig());
        }
        if (request.schedulerConfig() != null) {
            analysis.setSchedulerConfig(request.schedulerConfig());
        }

        // Apply bottleneck overrides if present
        if (request.bottleneckOverrides() != null) {
            handleBottleneckOverrides(analysis.getId(), request.bottleneckOverrides());
        }

        return repository.save(analysis);
    }

    /**
     * Handles the application of bottleneck rule overrides.
     * Checks global permission before applying.
     */
    private void handleBottleneckOverrides(UUID analysisId, List<BottleneckRuleOverride> overrides) {
        // Clear existing overrides first (for updates)
        ruleConfigRepository.deleteByDevelopmentAnalysisId(analysisId);

        if (overrides == null || overrides.isEmpty()) {
            return;
        }

        // Check if overrides are allowed globally
        boolean isAllowed = developmentSettingsUseCase.getGlobalSettings().isBottleneckRulesOverrideAllowed();
        if (!isAllowed) {
            log.warn("Bottleneck rule overrides are disabled globally. Ignoring overrides for analysis: {}",
                    analysisId);
            return;
        }

        DevelopmentAnalysis analysis = getById(analysisId);

        List<DevelopmentAnalysisRuleConfig> configs = overrides.stream()
                .map(o -> DevelopmentAnalysisRuleConfig.builder()
                        .developmentAnalysis(analysis)
                        .ruleCode(o.ruleCode())
                        .enabled(o.enabled())
                        .threshold(o.threshold())
                        .warningThreshold(o.warningThreshold())
                        .criticalThreshold(o.criticalThreshold())
                        .build())
                .collect(Collectors.toList());

        ruleConfigRepository.saveAll(configs);
    }

    @Transactional(readOnly = true)
    public DevelopmentAnalysis getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listByStatus(AnalysisStatus status) {
        return repository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listByDatasource(UUID datasourceId) {
        return repository.findByDatasourceId(datasourceId);
    }

    @Transactional
    public TriggerResult triggerSync(UUID id) {
        log.info("Triggering sync for analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (analysis.getStatus() == AnalysisStatus.RUNNING) {
            return TriggerResult.alreadyRunning(id);
        }

        analysis.startAnalysis();
        repository.save(analysis);

        // Schedule sync to run after transaction commits
        // This ensures the status change is persisted before async sync reads it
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

        // TODO: Actual reanalysis logic
        log.info("Reanalysis triggered for: {}", id);

        return TriggerResult.success(id, 0, 0);
    }

    @Transactional
    public DevelopmentAnalysis pause(UUID id) {
        log.info("Pausing analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);
        analysis.pauseScheduler();

        return repository.save(analysis);
    }

    @Transactional
    public DevelopmentAnalysis resume(UUID id) {
        log.info("Resuming analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);
        analysis.resumeScheduler();

        return repository.save(analysis);
    }

    /**
     * Deletes a development analysis and all associated commits and pull requests.
     * 
     * Deletion strategy based on selection mode:
     * - SINGLE_REPO: Deletes commits/PRs for that specific repository
     * - FILTER_BY_ORG: Deletes commits/PRs for all repositories in that
     * organization
     * - ALL_ACCESSIBLE: Deletes commits/PRs for all repositories accessible by the
     * datasource
     * 
     * Note: Only deletes data for this specific datasourceId to avoid affecting
     * other analyses.
     */
    @Transactional
    public void delete(UUID id) {
        log.info("Deleting analysis: {}", id);

        DevelopmentAnalysis analysis = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + id));

        UUID analysisId = analysis.getId();
        String selectionMode = analysis.getSelectionMode();

        log.info("Deleting associated data for analysis: {} (mode: {})", id, selectionMode);

        int deletedCommits = 0;
        int deletedPRs = 0;

        switch (selectionMode) {
            case "SINGLE_REPO":
                String repoFullName = analysis.getRepositoryFullName();
                if (repoFullName != null && !repoFullName.equals("*")) {
                    deletedCommits = deleteCommitsForRepository(analysisId, repoFullName);
                    deletedPRs = deletePRsForRepository(analysisId, repoFullName);
                    log.info("Deleted {} commits and {} PRs for repository: {}",
                            deletedCommits, deletedPRs, repoFullName);
                }
                break;

            case "FILTER_BY_ORG":
                String org = analysis.getOrganization();
                if (org != null && !org.equals("*")) {
                    deletedCommits = deleteCommitsForOrganization(analysisId, org);
                    deletedPRs = deletePRsForOrganization(analysisId, org);
                    log.info("Deleted {} commits and {} PRs for organization: {}",
                            deletedCommits, deletedPRs, org);
                }
                break;

            case "ALL_ACCESSIBLE":
                deletedCommits = deleteAllCommitsForAnalysis(analysisId);
                deletedPRs = deleteAllPRsForAnalysis(analysisId);
                log.warn("Deleted ALL commits ({}) and PRs ({}) for analysis: {} (ALL_ACCESSIBLE mode)",
                        deletedCommits, deletedPRs, analysisId);
                break;

            default:
                log.warn("Unknown selection mode: {}, skipping data deletion", selectionMode);
        }

        // Finally, delete the analysis itself
        repository.deleteById(id);
        log.info("Deleted analysis: {} (removed {} commits, {} PRs)", id, deletedCommits, deletedPRs);
    }

    private int deleteCommitsForRepository(UUID analysisId, String repositoryFullName) {
        com.bemacro.git.domain.query.CommitFilterCriteria criteria = com.bemacro.git.domain.query.CommitFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .repositoryFullName(repositoryFullName)
                .build();
        long count = commitRepository.count(criteria);
        commitRepository.deleteByDevelopmentAnalysisIdAndRepositoryFullName(analysisId, repositoryFullName);
        return (int) count;
    }

    private int deletePRsForRepository(UUID analysisId, String repositoryFullName) {
        com.bemacro.git.domain.query.PullRequestFilterCriteria criteria = com.bemacro.git.domain.query.PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .targetRepoFullName(repositoryFullName)
                .build();
        long count = pullRequestRepository.count(criteria);
        pullRequestRepository.deleteByDevelopmentAnalysisIdAndTargetRepoFullName(analysisId, repositoryFullName);
        return (int) count;
    }

    private int deleteCommitsForOrganization(UUID analysisId, String organization) {
        com.bemacro.git.domain.query.CommitFilterCriteria criteria = com.bemacro.git.domain.query.CommitFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .repositoryFullNamePrefix(organization + "/")
                .build();
        List<com.bemacro.git.domain.entity.Commit> orgCommits = commitRepository.find(criteria, org.springframework.data.domain.Pageable.unpaged()).getContent();
        int count = orgCommits.size();
        orgCommits.forEach(commit -> commitRepository.deleteBySha(commit.getId().value()));
        return count;
    }

    private int deletePRsForOrganization(UUID analysisId, String organization) {
        com.bemacro.git.domain.query.PullRequestFilterCriteria criteria = com.bemacro.git.domain.query.PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .targetRepoFullNamePrefix(organization + "/")
                .build();
        List<com.bemacro.git.domain.entity.PullRequest> orgPRs = pullRequestRepository.find(criteria, org.springframework.data.domain.Pageable.unpaged()).getContent();
        int count = orgPRs.size();
        if (count > 0) {
            pullRequestRepository.deleteAll(orgPRs);
        }
        return count;
    }

    private int deleteAllCommitsForAnalysis(UUID analysisId) {
        com.bemacro.git.domain.query.CommitFilterCriteria criteria = com.bemacro.git.domain.query.CommitFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .build();
        long count = commitRepository.count(criteria);
        commitRepository.deleteByDevelopmentAnalysisId(analysisId);
        return (int) count;
    }

    private int deleteAllPRsForAnalysis(UUID analysisId) {
        com.bemacro.git.domain.query.PullRequestFilterCriteria criteria = com.bemacro.git.domain.query.PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .build();
        long count = pullRequestRepository.count(criteria);
        pullRequestRepository.deleteByDevelopmentAnalysisId(analysisId);
        return (int) count;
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
