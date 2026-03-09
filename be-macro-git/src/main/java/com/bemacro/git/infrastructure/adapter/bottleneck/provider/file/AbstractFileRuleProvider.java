package com.bemacro.git.infrastructure.adapter.bottleneck.provider.file;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Abstract base class for file-based bottleneck rule providers.
 * Consolidates common patterns: threshold loading, commit fetching,
 * and affected item building for file-level bottlenecks.
 */
public abstract class AbstractFileRuleProvider implements BottleneckAffectedItemsProvider {

    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final CommitRepository commitRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    protected AbstractFileRuleProvider(
            DevelopmentAnalysisRepository analysisRepository,
            CommitRepository commitRepository,
            RuleEvaluationService ruleEvaluationService) {
        this.analysisRepository = analysisRepository;
        this.commitRepository = commitRepository;
        this.ruleEvaluationService = ruleEvaluationService;
    }

    // ==================== Template Method ====================

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(analysisId);
        List<Commit> commits = fetchCommits(analysis, rangeStart, rangeEnd);
        return evaluateAndCollect(commits, thresholds);
    }

    // ==================== Abstract Methods ====================

    protected abstract double getDefaultWarningThreshold();

    protected abstract double getDefaultCriticalThreshold();

    protected abstract List<AffectedItemDto> evaluateAndCollect(List<Commit> commits, Thresholds thresholds);

    // ==================== Shared Utilities ====================

    public record Thresholds(double warning, double critical) {}

    protected Thresholds getThresholds(UUID analysisId) {
        var ruleOpt = ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> getRuleCode().equals(r.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(getDefaultWarningThreshold());
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(getDefaultCriticalThreshold());

        return new Thresholds(warning, critical);
    }

    protected List<Commit> fetchCommits(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder builder = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .authorDateFrom(rangeStart)
                .authorDateTo(rangeEnd);

        String selectionMode = analysis.getSelectionMode();
        if ("SINGLE_REPO".equals(selectionMode) ||
                (selectionMode == null && analysis.getRepositoryFullName() != null
                        && !"*".equals(analysis.getRepositoryFullName()))) {
            builder.repositoryFullName(analysis.getRepositoryFullName());
        } else if ("FILTER_BY_ORG".equals(selectionMode) && analysis.getOrganization() != null) {
            builder.repositoryFullNamePrefix(analysis.getOrganization() + "/");
        }

        return commitRepository.find(builder.build(), Pageable.unpaged()).getContent();
    }

    /**
     * Builds an AffectedItemDto for a file-based bottleneck.
     */
    protected AffectedItemDto buildFileAffectedItem(String filePath, String severity, Map<String, Object> metadata) {
        String displayName = filePath.length() > 80
                ? "..." + filePath.substring(filePath.length() - 77)
                : filePath;

        return AffectedItemDto.builder()
                .id(filePath)
                .displayName(displayName)
                .subjectType("FILE")
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    protected TableWidgetData.ColumnDef col(String dataIndex, String title) {
        return TableWidgetData.ColumnDef.builder()
                .title(title)
                .dataIndex(dataIndex)
                .key(dataIndex)
                .sorter(true)
                .build();
    }
}
