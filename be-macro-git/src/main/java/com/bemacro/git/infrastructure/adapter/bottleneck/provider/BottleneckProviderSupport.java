package com.bemacro.git.infrastructure.adapter.bottleneck.provider;

import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Common support utilities for Bottleneck providers.
 */
public final class BottleneckProviderSupport {

    private BottleneckProviderSupport() {}

    /**
     * Represents warning and critical thresholds.
     */
    public record Thresholds(double warning, double critical) {
        public static final Thresholds NONE = new Thresholds(0, 0);
    }

    /**
     * Loads effective thresholds for a specific rule from settings.
     */
    public static Thresholds loadThresholds(
            RuleEvaluationService ruleEvaluationService,
            UUID analysisId,
            String ruleCode,
            double defaultWarning,
            double defaultCritical) {
        var ruleOpt = ruleEvaluationService
                .getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(ruleWithSelection -> ruleCode.equals(
                        ruleWithSelection.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(defaultWarning);
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(defaultCritical);

        return new Thresholds(warning, critical);
    }

    /**
     * Fetches commits for an analysis in the specified range.
     */
    public static List<Commit> fetchCommitsForAnalysis(
            CommitRepository commitRepository,
            DevelopmentAnalysis analysis,
            Instant rangeStart, Instant rangeEnd) {

        CommitFilterCriteria.CommitFilterCriteriaBuilder builder = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .authorDateFrom(rangeStart)
                .authorDateTo(rangeEnd);

        String repoFullName = analysis.getRepositoryFullName();
        String selectionMode = analysis.getSelectionMode();

        if ("SINGLE_REPO".equals(selectionMode) && StringUtils.isNotEmpty(repoFullName)) {
            builder.repositoryFullName(repoFullName);
        } else if ("FILTER_BY_ORG".equals(selectionMode) && repoFullName != null && repoFullName.endsWith("/*")) {
            String prefix = repoFullName.substring(0, repoFullName.length() - 2);
            builder.repositoryFullNamePrefix(prefix);
        }

        return commitRepository.find(builder.build(), org.springframework.data.domain.Pageable.unpaged()).getContent();
    }

    /**
     * Truncates text from the start with an ellipsis.
     */
    public static String truncateFromStart(String text, int maxLength) {
        if (StringUtils.isBlank(text)) return text;
        return text.length() > maxLength
                ? text.substring(0, maxLength - 3) + "..." : text;
    }

    /**
     * Truncates path from the end, keeping the filename/end part.
     */
    public static String truncateFromEnd(String path, int maxLength) {
        if (StringUtils.isBlank(path)) return path;
        return path.length() > maxLength
                ? "..." + path.substring(path.length() - maxLength + 3) : path;
    }

    /**
     * Creates a sortable column definition.
     */
    public static ColumnDef buildColumnDef(String key, String title) {
        return ColumnDef.builder()
                .key(key)
                .dataIndex(key)
                .title(title)
                .sorter(true)
                .build();
    }
}
