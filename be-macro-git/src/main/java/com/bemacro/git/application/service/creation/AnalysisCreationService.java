package com.bemacro.git.application.service.creation;

import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.git.application.port.input.command.BottleneckOverrideCommand;
import com.bemacro.git.application.port.input.command.CreateAnalysisCommand;
import com.bemacro.git.application.port.output.DatasourcePort;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRuleConfigRepository;
import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.git.application.service.AnalysisSyncService;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.infrastructure.adapter.web.dto.BatchAnalysisCreationResult;
import com.bemacro.git.infrastructure.adapter.web.dto.SourceDisplayDto;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.settings.application.service.WorkScheduleService;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisCreationService {

    private final DevelopmentAnalysisRepository repository;
    private final AnalysisSyncService analysisSyncService;
    private final DatasourcePort datasourcePort;
    private final ScmIntegrationPort scmIntegrationPort;
    private final DevelopmentAnalysisRuleConfigRepository ruleConfigRepository;
    private final com.bemacro.git.application.port.input.DevelopmentSettingsUseCase developmentSettingsUseCase;
    private final WorkScheduleService workScheduleService;
    private final ObjectMapper objectMapper;

    @Transactional
    public BatchAnalysisCreationResult createAnalyses(CreateAnalysisCommand command) {
        log.info("Creating development analysis: {}, analysisMode: {}", command.name(), command.analysisMode());

        String rawSelectionMode = command.selectionMode() != null ? command.selectionMode() : "SINGLE_REPO";
        String selectionMode = normalizeSelectionMode(rawSelectionMode, command.filterMode());

        boolean isSeparateMode = command.isSeparateMode();
        boolean isMultiRepoSelection = "ALL_ACCESSIBLE".equals(selectionMode) || "FILTER_BY_ORG".equals(selectionMode);

        if (isSeparateMode && isMultiRepoSelection) {
            return createSeparateAnalyses(command, selectionMode);
        } else {
            DevelopmentAnalysis analysis = createSingleAnalysis(command, selectionMode);
            return BatchAnalysisCreationResult.single(analysis.getId(), analysis.getName());
        }
    }

    private DevelopmentAnalysis createSingleAnalysis(CreateAnalysisCommand command, String selectionMode) {
        String organization = command.organization();
        String repositoryFullName = command.repositoryFullName();
        String repositoryUrl = command.repositoryUrl();

        log.debug("createSingleAnalysis - Input: selectionMode={}, organization={}, repositoryFullName={}, repositoryUrl={}",
                selectionMode, organization, repositoryFullName, repositoryUrl);

        if ("ALL_ACCESSIBLE".equals(selectionMode)) {
            organization = organization != null ? organization : "*";
            repositoryFullName = "*";
            repositoryUrl = null;
            log.info("Creating COMBINED ALL_ACCESSIBLE analysis for datasource: {}", command.datasourceId());
        } else if ("FILTER_BY_ORG".equals(selectionMode)) {
            repositoryFullName = organization != null ? organization + "/*" : "*";
            repositoryUrl = null;
            log.info("Creating COMBINED FILTER_BY_ORG analysis for org: {}, repositoryFullName: {}",
                    organization, repositoryFullName);
        } else {
            log.info("Creating SINGLE_REPO analysis for repo: {}", repositoryFullName);
        }

        Optional<DevelopmentAnalysis> existing = repository.findByDatasourceIdAndRepositoryFullName(
                command.datasourceId(), repositoryFullName);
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

        DevelopmentAnalysis analysis = buildAnalysis(command, selectionMode, organization, repositoryFullName,
                repositoryUrl, command.name());
        List<SourceDisplayDto> sourceDisplays = computeSourceDisplays(command, selectionMode, organization,
                repositoryFullName);
        if (CollectionUtils.isNotEmpty(sourceDisplays)) {
            try {
                analysis.setSourceDisplays(objectMapper.writeValueAsString(sourceDisplays));
            } catch (Exception e) {
                log.warn("Could not serialize source displays for analysis", e);
            }
        }
        DevelopmentAnalysis saved = repository.save(analysis);
        log.info("Created development analysis with ID: {}, selectionMode: {}", saved.getId(), selectionMode);

        handleBottleneckOverrides(saved.getId(), command.bottleneckOverrides());

        if (command.workScheduleOverride() != null) {
            String contextName = "analysis:" + saved.getId();
            log.info("Applying Work Schedule override for analysis: {}", saved.getId());
            workScheduleService.updateWorkSchedule(contextName, command.workScheduleOverride());
        }

        scheduleSyncAfterCommit(saved.getId());

        return saved;
    }

    private BatchAnalysisCreationResult createSeparateAnalyses(CreateAnalysisCommand command, String selectionMode) {
        String platform = command.platform().toUpperCase();
        String token = datasourcePort.getToken(command.datasourceId());

        List<BatchAnalysisCreationResult.CreatedAnalysisSummary> createdAnalyses = new ArrayList<>();
        String separateBy = command.isSeparateByOrganizations() ? "ORGANIZATIONS" : "REPOSITORIES";

        if (command.isSeparateByOrganizations() && "ALL_ACCESSIBLE".equals(selectionMode)) {
            List<OrganizationResponse> organizations = scmIntegrationPort.listOrganizations(token, platform);
            Assert.notEmpty(organizations, ErrorCode.BAD_REQUEST, "error.noOrganizationsFound");

            log.info("Creating {} separate analyses (by organizations) for datasource: {}",
                    organizations.size(), command.datasourceId());

            for (OrganizationResponse org : organizations) {
                String repoFullName = org.id() + "/*";
                if (repository.existsByDatasourceIdAndRepositoryFullName(command.datasourceId(), repoFullName)) {
                    log.info("Skipping organization {} - analysis already exists", org.id());
                    continue;
                }
                String analysisName = org.name() + " - All Repositories";

                DevelopmentAnalysis analysis = buildAnalysis(command, "FILTER_BY_ORG", org.id(), repoFullName, null, analysisName);
                boolean personal = org.name() != null && org.name().contains("(personal)");
                List<SourceDisplayDto> displayList = List.of(new SourceDisplayDto(org.id(), org.avatarUrl(), personal));
                try {
                    analysis.setSourceDisplays(objectMapper.writeValueAsString(displayList));
                } catch (Exception e) {
                    log.warn("Could not serialize source displays for org {}", org.id(), e);
                }
                DevelopmentAnalysis saved = repository.save(analysis);

                handleBottleneckOverrides(saved.getId(), command.bottleneckOverrides());

                if (command.workScheduleOverride() != null) {
                    String contextName = "analysis:" + saved.getId();
                    workScheduleService.updateWorkSchedule(contextName, command.workScheduleOverride());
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
            List<RepositoryResponse> repositories;

            if ("ALL_ACCESSIBLE".equals(selectionMode)) {
                repositories = scmIntegrationPort.listAccessibleRepositories(token, platform);
            } else if ("FILTER_BY_ORG".equals(selectionMode)) {
                String org = command.organization();
                boolean isPersonal = org != null && org.contains("(personal)");
                repositories = scmIntegrationPort.listRepositories(token, platform, org, isPersonal);
            } else {
                throw new BusinessException(ErrorCode.BAD_REQUEST,
                        "SEPARATE mode requires ALL_ACCESSIBLE or FILTER_BY_ORG selection mode");
            }

            Assert.notEmpty(repositories, ErrorCode.BAD_REQUEST, "error.noRepositoriesFound");

            log.info("Creating {} separate analyses (by repositories) for datasource: {}",
                    repositories.size(), command.datasourceId());

            for (RepositoryResponse repo : repositories) {
                if (repository.existsByDatasourceIdAndRepositoryFullName(command.datasourceId(), repo.fullName())) {
                    log.info("Skipping repository {} - analysis already exists", repo.fullName());
                    continue;
                }

                String[] parts = repo.fullName().split("/");
                String org = parts.length > 1 ? parts[0] : null;

                DevelopmentAnalysis analysis = buildAnalysis(command, "SINGLE_REPO", org, repo.fullName(), repo.cloneUrl(), repo.fullName());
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

    private DevelopmentAnalysis buildAnalysis(CreateAnalysisCommand command, String selectionMode,
            String organization, String repositoryFullName, String repositoryUrl, String name) {
        var global = developmentSettingsUseCase.getGlobalSettings();
        var settings = command.settings() != null ? command.settings() : global.toAnalysisSettings();
        var exclusionConfig = command.exclusionConfig() != null ? command.exclusionConfig() : global.toExclusionConfig();
        var schedulerConfig = command.schedulerConfig() != null ? command.schedulerConfig() : global.toSchedulerConfig();
        
        return DevelopmentAnalysis.builder()
                .datasourceId(command.datasourceId())
                .name(name)
                .description(command.description())
                .platform(SCMPlatform.valueOf(command.platform().toUpperCase()))
                .selectionMode(selectionMode)
                .organization(organization)
                .repositoryFullName(repositoryFullName)
                .repositoryUrl(repositoryUrl)
                .defaultBranch(command.defaultBranch() != null ? command.defaultBranch() : "main")
                .status(AnalysisStatus.PENDING)
                .settings(settings)
                .exclusionConfig(exclusionConfig)
                .schedulerConfig(schedulerConfig)
                .createdBy(command.createdBy())
                .build();
    }

    private List<SourceDisplayDto> computeSourceDisplays(CreateAnalysisCommand command,
            String selectionMode, String organization, String repositoryFullName) {
        String platform = command.platform() != null ? command.platform().toUpperCase() : "";
        if (!"GITHUB".equals(platform) && !"GITLAB".equals(platform)) {
            return List.of();
        }
        String token;
        try {
            token = datasourcePort.getToken(command.datasourceId());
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

    private String normalizeSelectionMode(String rawSelectionMode, String filterMode) {
        if (rawSelectionMode == null) {
            return "SINGLE_REPO";
        }
        String normalized = rawSelectionMode.toLowerCase().replace("-", "_");

        return switch (normalized) {
            case "all_accessible" -> "ALL_ACCESSIBLE";
            case "filter_by" -> {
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

    private void handleBottleneckOverrides(UUID analysisId, List<BottleneckOverrideCommand> overrides) {
        ruleConfigRepository.deleteByDevelopmentAnalysisId(analysisId);

        if (CollectionUtils.isEmpty(overrides)) {
            return;
        }

        boolean isAllowed = developmentSettingsUseCase.getGlobalSettings().isBottleneckRulesOverrideAllowed();
        if (!isAllowed) {
            log.warn("Bottleneck rule overrides are disabled globally. Ignoring overrides for analysis: {}", analysisId);
            return;
        }

        DevelopmentAnalysis analysis = Assert.requirePresent(repository.findById(analysisId),
                GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");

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
}
