package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.DevelopmentSettingsUseCase;
import com.bemacro.git.application.port.output.DatasourcePort;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PrBottleneckRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.port.output.PullRequestSyncStateRepository;
import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.git.domain.port.output.CommitRepository;

import com.bemacro.exception.BusinessException;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.infrastructure.adapter.web.dto.BatchAnalysisCreationResult;
import com.bemacro.git.application.port.output.BottleneckDetectionResultRepository;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRuleConfigRepository;
import com.bemacro.bottleneck.application.service.BottleneckDetectionOrchestrationService;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.infrastructure.adapter.web.dto.BottleneckRuleOverride;
import com.bemacro.git.infrastructure.adapter.web.dto.CreateDevelopmentAnalysisRequest;
import com.bemacro.git.infrastructure.adapter.web.dto.SourceDisplayDto;
import com.bemacro.git.infrastructure.adapter.web.dto.UpdateDevelopmentAnalysisRequest;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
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
    private final PullRequestSyncStateRepository pullRequestSyncStateRepository;
    private final PrBottleneckRepository prBottleneckRepository;
    private final BottleneckDetectionResultRepository bottleneckDetectionResultRepository;
    private final BottleneckDetectionOrchestrationService bottleneckDetectionOrchestrationService;
    private final DevelopmentSettingsUseCase developmentSettingsUseCase;
    private final DevelopmentAnalysisRuleConfigRepository ruleConfigRepository;
    private final com.bemacro.settings.application.service.WorkScheduleService workScheduleService;
    private final CommitMetricsPersistenceService commitMetricsPersistenceService;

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
     * Creates a single analysis (COMBINED mode or single repo).
     */
    private DevelopmentAnalysis createSingleAnalysis(CreateDevelopmentAnalysisRequest request, String selectionMode) {
        String organization = request.organization();
        String repositoryFullName = request.repositoryFullName();
        String repositoryUrl = request.repositoryUrl();

        log.debug("createSingleAnalysis - Input: selectionMode={}, organization={}, repositoryFullName={}, repositoryUrl={}",
                selectionMode, organization, repositoryFullName, repositoryUrl);

        if ("ALL_ACCESSIBLE".equals(selectionMode)) {
            organization = organization != null ? organization : "*";
            repositoryFullName = "*";
            repositoryUrl = null;
            log.info("Creating COMBINED ALL_ACCESSIBLE analysis for datasource: {}", request.datasourceId());
        } else if ("FILTER_BY_ORG".equals(selectionMode)) {
            repositoryFullName = organization != null ? organization + "/*" : "*";
            repositoryUrl = null;
            log.info("Creating COMBINED FILTER_BY_ORG analysis for org: {}, repositoryFullName: {}",
                    organization, repositoryFullName);
        } else {
            // Single repo: repositoryFullName already set from request
            log.info("Creating SINGLE_REPO analysis for repo: {}", repositoryFullName);
        }

        // Duplicate check: datasource + repository_full_name must be unique
        // Different repository selections (different orgs, different repos) are allowed
        Optional<DevelopmentAnalysis> existing = repository.findByDatasourceIdAndRepositoryFullName(
                request.datasourceId(), repositoryFullName);
        if (existing.isPresent()) {
            DevelopmentAnalysis existingAnalysis = existing.get();
            log.warn("Duplicate analysis detected. Existing: id={}, name={}, repositoryFullName={}, selectionMode={}. " +
                            "New request: repositoryFullName={}, selectionMode={}",
                    existingAnalysis.getId(), existingAnalysis.getName(),
                    existingAnalysis.getRepositoryFullName(), existingAnalysis.getSelectionMode(),
                    repositoryFullName, selectionMode);

            String message = String.format(
                    "An analysis with the same scope already exists: '%s' (id: %s, scope: %s). " +
                    "To create a new analysis, select a different organization or repository.",
                    existingAnalysis.getName(),
                    existingAnalysis.getId(),
                    existingAnalysis.getRepositoryFullName()
            );
            throw new BusinessException(GitErrorCode.ANALYSIS_ALREADY_EXISTS, message)
                    .addMetadata("existingAnalysisId", existingAnalysis.getId().toString())
                    .addMetadata("existingAnalysisName", existingAnalysis.getName())
                    .addMetadata("existingScope", existingAnalysis.getRepositoryFullName());
        }

        DevelopmentAnalysis analysis = buildAnalysis(request, selectionMode, organization, repositoryFullName,
                repositoryUrl, request.name());
        List<SourceDisplayDto> sourceDisplays = computeSourceDisplays(request, selectionMode, organization,
                repositoryFullName);
        if (CollectionUtils.isNotEmpty(sourceDisplays)) {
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

        // Fetch the analysis to get the datasource ID
        DevelopmentAnalysis analysis = repository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

        // Get the valid token from the datasource
        String token = datasourcePort.getToken(analysis.getDatasourceId());

        analysisSyncService.performSyncAsync(analysisId, token);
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
                String repoFullName = org.id() + "/*";
                if (repository.existsByDatasourceIdAndRepositoryFullName(request.datasourceId(), repoFullName)) {
                    log.info("Skipping organization {} - analysis already exists", org.id());
                    continue;
                }
                String analysisName = org.name() + " - All Repositories";

                DevelopmentAnalysis analysis = buildAnalysis(
                        request,
                        "FILTER_BY_ORG",
                        org.id(),
                        repoFullName,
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
     * <p>
     * Settings, exclusionConfig and schedulerConfig are optional. When null, defaults
     * from global (migration-seeded) are used so the UI does not have to send them.
     */
    private DevelopmentAnalysis buildAnalysis(CreateDevelopmentAnalysisRequest request,
            String selectionMode,
            String organization,
            String repositoryFullName,
            String repositoryUrl,
            String name) {
        var global = developmentSettingsUseCase.getGlobalSettings();
        var settings = request.settings() != null ? request.settings() : global.toAnalysisSettings();
        var exclusionConfig = request.exclusionConfig() != null ? request.exclusionConfig() : global.toExclusionConfig();
        var schedulerConfig = request.schedulerConfig() != null ? request.schedulerConfig() : global.toSchedulerConfig();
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
                .settings(settings)
                .exclusionConfig(exclusionConfig)
                .schedulerConfig(schedulerConfig)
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
        if (CollectionUtils.isEmpty(orgs)) {
            return List.of();
        }
        if ("ALL_ACCESSIBLE".equals(selectionMode)) {
            return orgs.stream()
                    .filter(o -> o.name() != null && !o.name().contains("(personal)"))
                    .limit(10)
                    .map(o -> new SourceDisplayDto(o.id(), o.avatarUrl(), false))
                    .toList();
        }
        if ("FILTER_BY_ORG".equals(selectionMode) && StringUtils.isNotBlank(organization)) {
            Optional<OrganizationResponse> match = orgs.stream()
                    .filter(o -> organization.equals(o.id()) || organization.equals(o.name()))
                    .findFirst();
            return match
                    .map(o -> List.of(new SourceDisplayDto(o.id(), o.avatarUrl(),
                            o.name() != null && o.name().contains("(personal)"))))
                    .orElse(List.of(new SourceDisplayDto(organization, null, true)));
        }
        if ("SINGLE_REPO".equals(selectionMode) && repositoryFullName != null && repositoryFullName.contains("/")) {
            String owner = repositoryFullName.split("/")[0].trim();
            Optional<OrganizationResponse> match = orgs.stream()
                    .filter(o -> owner.equals(o.id()))
                    .findFirst();
            boolean personal = match
                    .map(o -> o.name() != null && o.name().contains("(personal)") || o.avatarUrl() == null
                            || o.avatarUrl().isBlank())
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

    /**
     * Analiz güncelleme. Gönderilen ayarlar aynen kaydedilir; backend global ile merge yapmaz.
     * Hangi alanların düzenlenebileceği global'daki override yetkilerine göre UI'da gösterilir.
     */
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

        if (CollectionUtils.isEmpty(overrides)) {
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

    /** Status string (path) ile liste; geçersiz değer için exception atar. */
    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listByStatus(String status) {
        return listByStatus(AnalysisStatus.valueOf(status.toUpperCase()));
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

        // Recalculate commit metrics (contribution score, work type breakdown)
        try {
            int metricsCalculated = commitMetricsPersistenceService.calculateAndPersistMetrics(id);
            log.info("Recalculated metrics for {} commits during reanalysis: {}", metricsCalculated, id);
        } catch (Exception ex) {
            log.warn("Commit metrics calculation during reanalysis failed for {}: {}", id, ex.getMessage());
        }

        try {
            var start = analysis.getSchedulerConfig().getEffectiveStartDate().atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
            var end = java.time.Instant.now();
            bottleneckDetectionOrchestrationService.runDetection(id, start, end);
        } catch (Exception ex) {
            log.warn("Bottleneck detection during reanalysis failed for {}: {}", id, ex.getMessage());
        }

        // Mark analysis as complete after reanalysis
        long totalCommits = commitRepository.count(com.bemacro.git.domain.query.CommitFilterCriteria.byAnalysis(id));
        long totalPrs = pullRequestRepository.count(com.bemacro.git.domain.query.PullRequestFilterCriteria.builder()
                .developmentAnalysisId(id).build());
        analysis.completeAnalysis((int) totalCommits, (int) totalPrs);
        repository.save(analysis);

        log.info("Reanalysis completed for: {}", id);
        return TriggerResult.success(id, (int) totalCommits, (int) totalPrs);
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
     * Deletes a development analysis and all associated data by development analysis id:
     * bottlenecks, commits (and file changes), PRs (and reviews), sync state, rule config, then the analysis.
     */
    @Transactional
    public void delete(UUID id) {
        log.info("Deleting analysis: {}", id);

        DevelopmentAnalysis analysis = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + id));

        UUID analysisId = analysis.getId();
        long commitCount = commitRepository.count(com.bemacro.git.domain.query.CommitFilterCriteria.byAnalysis(analysisId));
        long prCount = pullRequestRepository.count(com.bemacro.git.domain.query.PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .build());

        log.info("Deleting associated data for analysis: {} ({} commits, {} PRs)", id, commitCount, prCount);

        prBottleneckRepository.deleteByDevelopmentAnalysisId(analysisId);
        bottleneckDetectionResultRepository.deleteByDevelopmentAnalysisId(analysisId);
        commitRepository.deleteByDevelopmentAnalysisId(analysisId);
        pullRequestRepository.deleteByDevelopmentAnalysisId(analysisId);
        pullRequestSyncStateRepository.deleteByDevelopmentAnalysisId(analysisId);
        ruleConfigRepository.deleteByDevelopmentAnalysisId(analysisId);

        repository.deleteById(id);
        log.info("Deleted analysis: {} (removed {} commits, {} PRs)", id, commitCount, prCount);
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
