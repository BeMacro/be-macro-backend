package com.bemacro.git.application.service.lifecycle;

import com.bemacro.exception.Assert;
import com.bemacro.git.application.port.input.command.BottleneckOverrideCommand;
import com.bemacro.git.application.port.input.command.UpdateAnalysisCommand;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRuleConfigRepository;
import com.bemacro.git.application.port.output.PrBottleneckRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.port.output.PullRequestSyncStateRepository;
import com.bemacro.git.application.port.output.BottleneckDetectionResultRepository;
import com.bemacro.git.infrastructure.adapter.persistence.ExcludedCommitRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.application.port.input.DevelopmentSettingsUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisLifecycleService {

    private final DevelopmentAnalysisRepository repository;
    private final CommitRepository commitRepository;
    private final PullRequestRepository pullRequestRepository;
    private final PullRequestSyncStateRepository pullRequestSyncStateRepository;
    private final PrBottleneckRepository prBottleneckRepository;
    private final BottleneckDetectionResultRepository bottleneckDetectionResultRepository;
    private final DevelopmentAnalysisRuleConfigRepository ruleConfigRepository;
    private final ExcludedCommitRepository excludedCommitRepository;
    private final DevelopmentSettingsUseCase developmentSettingsUseCase;

    @Transactional
    public DevelopmentAnalysis update(UUID id, UpdateAnalysisCommand command) {
        log.info("Updating development analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (command.name() != null) {
            analysis.setName(command.name());
        }
        if (command.description() != null) {
            analysis.setDescription(command.description());
        }
        if (command.defaultBranch() != null) {
            analysis.setDefaultBranch(command.defaultBranch());
        }
        if (command.settings() != null) {
            analysis.setSettings(command.settings());
        }
        if (command.exclusionConfig() != null) {
            analysis.setExclusionConfig(command.exclusionConfig());
        }
        if (command.schedulerConfig() != null) {
            analysis.setSchedulerConfig(command.schedulerConfig());
        }

        if (command.bottleneckOverrides() != null) {
            handleBottleneckOverrides(analysis.getId(), command.bottleneckOverrides());
        }

        return repository.save(analysis);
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

    @Transactional
    public DevelopmentAnalysis reset(UUID id) {
        log.info("Hard-resetting analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);
        UUID analysisId = analysis.getId();

        // Clear accumulated data (same as delete, but preserve ruleConfig and the entity itself)
        prBottleneckRepository.deleteByDevelopmentAnalysisId(analysisId);
        bottleneckDetectionResultRepository.deleteByDevelopmentAnalysisId(analysisId);
        commitRepository.deleteByDevelopmentAnalysisId(analysisId);
        pullRequestRepository.deleteByDevelopmentAnalysisId(analysisId);
        pullRequestSyncStateRepository.deleteByDevelopmentAnalysisId(analysisId);
        excludedCommitRepository.deleteByAnalysisId(analysisId);

        // Reset entity state to PENDING
        analysis.resetToPending();

        log.info("Hard-reset complete for analysis: {}", id);
        return repository.save(analysis);
    }

    @Transactional
    public void delete(UUID id) {
        log.info("Deleting analysis: {}", id);

        DevelopmentAnalysis analysis = Assert.requirePresent(repository.findById(id),
                GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");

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

    public void handleBottleneckOverrides(UUID analysisId, List<BottleneckOverrideCommand> overrides) {
        ruleConfigRepository.deleteByDevelopmentAnalysisId(analysisId);

        if (CollectionUtils.isEmpty(overrides)) {
            return;
        }

        boolean isAllowed = developmentSettingsUseCase.getGlobalSettings().isBottleneckRulesOverrideAllowed();
        if (!isAllowed) {
            log.warn("Bottleneck rule overrides are disabled globally. Ignoring overrides for analysis: {}", analysisId);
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

    private DevelopmentAnalysis getById(UUID id) {
        return Assert.requirePresent(repository.findById(id),
                GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");
    }
}
