package com.bemacro.git.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.git.application.port.input.command.BottleneckOverrideCommand;
import com.bemacro.git.application.port.input.command.CreateAnalysisCommand;
import com.bemacro.datasource.application.port.output.DatasourceQueryPort;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRuleConfigRepository;
import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.git.application.service.AnalysisSyncService;
import com.bemacro.git.application.service.ScmPlatformKeys;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.application.dto.DiscoveryResult;
import com.bemacro.git.application.dto.SourceDisplayDto;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.settings.application.service.WorkScheduleService;
import com.fasterxml.jackson.core.JsonProcessingException;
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
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisCreationService {

    private final DevelopmentAnalysisRepository repository;
    private final AnalysisSyncService analysisSyncService;
    private final DatasourceQueryPort datasourceQueryPort;
    private final Map<String, ScmIntegrationPort> scmAdapters;
    private final DevelopmentAnalysisRuleConfigRepository ruleConfigRepository;
    private final com.bemacro.git.application.port.input.DevelopmentSettingsUseCase developmentSettingsUseCase;
    private final WorkScheduleService workScheduleService;
    private final ObjectMapper objectMapper;

    @Transactional
    public DevelopmentAnalysis createAnalysis(CreateAnalysisCommand command) {
        log.info("Creating development analysis: {} for repo: {}", command.name(), command.repositoryFullName());

        String repositoryFullName = command.repositoryFullName();
        String organization = command.organization();

        Optional<DevelopmentAnalysis> existing = repository.findByDatasourceIdAndRepositoryFullName(
                command.datasourceId(), repositoryFullName);
        if (existing.isPresent()) {
            DevelopmentAnalysis existingAnalysis = existing.orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", repositoryFullName));
            log.warn("Duplicate analysis detected. Existing: id={}, name={}, repositoryFullName={}",
                    existingAnalysis.getId(), existingAnalysis.getName(),
                    existingAnalysis.getRepositoryFullName());

            String message = String.format(
                    "An analysis with the same repository already exists: '%s' (id: %s, repo: %s).",
                    existingAnalysis.getName(),
                    existingAnalysis.getId(),
                    existingAnalysis.getRepositoryFullName()
            );
            throw new BusinessException(GitErrorCode.ANALYSIS_ALREADY_EXISTS, message)
                    .addMetadata("existingAnalysisId", existingAnalysis.getId().toString())
                    .addMetadata("existingAnalysisName", existingAnalysis.getName())
                    .addMetadata("existingScope", existingAnalysis.getRepositoryFullName());
        }

        DevelopmentAnalysis analysis = buildAnalysis(command, organization, repositoryFullName,
                command.repositoryUrl(), command.name());

        List<SourceDisplayDto> sourceDisplays = computeSourceDisplays(command, organization, repositoryFullName);
        if (CollectionUtils.isNotEmpty(sourceDisplays)) {
            try {
                analysis.setSourceDisplays(objectMapper.writeValueAsString(sourceDisplays));
            } catch (JsonProcessingException e) {
                log.warn("Could not serialize source displays for analysis", e);
            }
        }

        DevelopmentAnalysis saved = repository.save(analysis);
        log.info("Created development analysis with ID: {}", saved.getId());

        handleBottleneckOverrides(saved.getId(), command.bottleneckOverrides());

        if (command.workScheduleOverride() != null) {
            String contextName = "analysis:" + saved.getId();
            log.info("Applying Work Schedule override for analysis: {}", saved.getId());
            workScheduleService.updateWorkSchedule(contextName, command.workScheduleOverride());
        }

        scheduleSyncAfterCommit(saved.getId());

        return saved;
    }

    @Transactional
    public DiscoveryResult discoverAndCreateAnalyses(UUID datasourceId, String organization, String createdBy) {
        String token = datasourceQueryPort.getToken(datasourceId);
        SCMType scmType = datasourceQueryPort.getScmType(datasourceId);
        String platform = scmType.name();
        ScmIntegrationPort adapter = resolveAdapter(datasourceId);

        List<RepositoryResponse> repositories;
        if (StringUtils.isBlank(organization)) {
            repositories = adapter.listAccessibleRepositories(token);
        } else {
            boolean isPersonal = organization.toLowerCase().contains("personal");
            repositories = adapter.listRepositories(token, organization, isPersonal);
        }

        Assert.notEmpty(repositories, ErrorCode.BAD_REQUEST, "error.noRepositoriesFound");

        List<DiscoveryResult.DiscoveredAnalysisSummary> created = new ArrayList<>();
        List<DiscoveryResult.SkippedRepository> skipped = new ArrayList<>();

        var global = developmentSettingsUseCase.getGlobalSettings();

        for (RepositoryResponse repo : repositories) {
            if (repository.existsByDatasourceIdAndRepositoryFullName(datasourceId, repo.fullName())) {
                skipped.add(DiscoveryResult.SkippedRepository.builder()
                        .repositoryFullName(repo.fullName())
                        .reason("already_exists")
                        .build());
                continue;
            }

            String[] parts = repo.fullName().split("/");
            String org = parts.length > 1 ? parts[0] : null;

            DevelopmentAnalysis analysis = DevelopmentAnalysis.builder()
                    .datasourceId(datasourceId)
                    .name(repo.fullName())
                    .platform(SCMPlatform.valueOf(platform.toUpperCase()))
                    .organization(org)
                    .repositoryFullName(repo.fullName())
                    .repositoryUrl(repo.cloneUrl())
                    .status(AnalysisStatus.PENDING)
                    .settings(global.toAnalysisSettings())
                    .exclusionConfig(global.toExclusionConfig())
                    .schedulerConfig(global.toSchedulerConfig())
                    .createdBy(createdBy)
                    .build();

            DevelopmentAnalysis saved = repository.save(analysis);
            scheduleSyncAfterCommit(saved.getId());

            created.add(DiscoveryResult.DiscoveredAnalysisSummary.builder()
                    .id(saved.getId())
                    .name(saved.getName())
                    .repositoryFullName(repo.fullName())
                    .organization(org)
                    .build());
        }

        log.info("Discovery complete: {} discovered, {} created, {} skipped",
                repositories.size(), created.size(), skipped.size());

        return DiscoveryResult.builder()
                .totalDiscovered(repositories.size())
                .totalCreated(created.size())
                .totalSkipped(skipped.size())
                .created(created)
                .skipped(skipped)
                .build();
    }

    private DevelopmentAnalysis buildAnalysis(CreateAnalysisCommand command,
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
                .organization(organization)
                .repositoryFullName(repositoryFullName)
                .repositoryUrl(repositoryUrl)
                .status(AnalysisStatus.PENDING)
                .settings(settings)
                .exclusionConfig(exclusionConfig)
                .schedulerConfig(schedulerConfig)
                .createdBy(command.createdBy())
                .build();
    }

    private List<SourceDisplayDto> computeSourceDisplays(CreateAnalysisCommand command,
            String organization, String repositoryFullName) {
        String platform = command.platform() != null ? command.platform().toUpperCase() : "";
        if (!"GITHUB".equals(platform) && !"GITLAB".equals(platform)) {
            return List.of();
        }
        String token;
        try {
            token = datasourceQueryPort.getToken(command.datasourceId());
        } catch (Exception e) {
            log.debug("Could not get token for source displays: {}", e.getMessage());
            return List.of();
        }
        List<OrganizationResponse> orgs;
        try {
            ScmIntegrationPort adapter = resolveAdapter(platform);
            orgs = adapter.listOrganizations(token);
        } catch (Exception e) {
            log.warn("Could not list organizations for source displays", e);
            return List.of();
        }
        if (CollectionUtils.isEmpty(orgs)) {
            return List.of();
        }
        if (repositoryFullName != null && repositoryFullName.contains("/")) {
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
                .toList();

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
        String token = datasourceQueryPort.getToken(analysis.getDatasourceId());
        analysisSyncService.performSyncAsync(analysisId, token);
    }

    private ScmIntegrationPort resolveAdapter(UUID datasourceId) {
        SCMType scmType = datasourceQueryPort.getScmType(datasourceId);
        return resolveAdapter(scmType.name());
    }

    private ScmIntegrationPort resolveAdapter(String platform) {
        String key = ScmPlatformKeys.toAdapterKey(platform);
        ScmIntegrationPort adapter = scmAdapters.get(key);
        Assert.notNull(adapter, ErrorCode.BAD_REQUEST, "error.scmAdapterNotFound");
        return adapter;
    }
}
