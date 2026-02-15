package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for HIGH_CHURN bottleneck affected items.
 * Shows commits with high code churn rate (deleted lines / total lines).
 */
@Component
@RequiredArgsConstructor
public class HighChurnProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "HIGH_CHURN";
    private static final double DEFAULT_THRESHOLD = 0.5; // 50% churn rate

    private final DevelopmentAnalysisRepository analysisRepository;
    private final CommitRepository commitRepository;
    private final CommitMetricsCalculator commitMetricsCalculator;
    private final DevelopmentAnalysisSettingsService settingsService;
    private final RuleEvaluationService ruleEvaluationService;

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(analysisId);
        Double threshold = getThreshold(analysisId);
        if (threshold == null) {
            threshold = DEFAULT_THRESHOLD * 100; // Convert to percentage
        }
        double thresholdRatio = threshold / 100.0; // Convert back to ratio for comparison

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        return commits.stream()
                .filter(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    if (totalLines == 0) return false;
                    double churnRate = (double) metrics.linesDeleted() / totalLines;
                    return churnRate >= thresholdRatio;
                })
                .sorted((a, b) -> {
                    var metricsA = commitMetricsCalculator.calculate(a, settings);
                    var metricsB = commitMetricsCalculator.calculate(b, settings);
                    int totalA = metricsA.linesAdded() + metricsA.linesDeleted();
                    int totalB = metricsB.linesAdded() + metricsB.linesDeleted();
                    double churnA = totalA > 0 ? (double) metricsA.linesDeleted() / totalA : 0;
                    double churnB = totalB > 0 ? (double) metricsB.linesDeleted() / totalB : 0;
                    return Double.compare(churnB, churnA); // Descending by churn rate
                })
                .limit(50)
                .map(c -> toAffectedItem(c, settings))
                .toList();
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                // Commit template columns
                TableWidgetData.ColumnDef.builder()
                        .title("Date")
                        .dataIndex("date")
                        .key("date")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("SHA")
                        .dataIndex("shortSha")
                        .key("sha")
                        .sorter(false)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Message")
                        .dataIndex("message")
                        .key("message")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Author")
                        .dataIndex("author")
                        .key("author")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Organization")
                        .dataIndex("organization")
                        .key("organization")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Repository")
                        .dataIndex("repository")
                        .key("repository")
                        .sorter(true)
                        .build(),
                // HIGH_CHURN specific columns
                TableWidgetData.ColumnDef.builder()
                        .title("Added")
                        .dataIndex("linesAdded")
                        .key("linesAdded")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Deleted")
                        .dataIndex("linesDeleted")
                        .key("linesDeleted")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Churn %")
                        .dataIndex("churnRate")
                        .key("churnRate")
                        .sorter(true)
                        .build()
        );
    }

    private AffectedItemDto toAffectedItem(Commit commit, DevelopmentAnalysisSettingsSnapshot settings) {
        var metrics = commitMetricsCalculator.calculate(commit, settings);

        String sha = commit.getId() != null ? commit.getId().value() : null;
        String shortSha = commit.shortSha();

        // Parse organization and repository from repositoryFullName
        String organization = null;
        String repository = null;
        if (commit.getRepositoryFullName() != null && commit.getRepositoryFullName().contains("/")) {
            String[] parts = commit.getRepositoryFullName().split("/", 2);
            organization = parts[0];
            repository = parts[1];
        }

        // Calculate churn rate
        int totalLines = metrics.linesAdded() + metrics.linesDeleted();
        double churnRate = totalLines > 0 ? (metrics.linesDeleted() * 100.0) / totalLines : 0;

        Map<String, Object> metadata = new HashMap<>();
        // Commit template fields
        metadata.put("sha", sha);
        metadata.put("shortSha", shortSha);
        metadata.put("message", commit.getMessage());
        metadata.put("author", commit.getAuthor() != null ? commit.getAuthor().name() : null);
        metadata.put("date", commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : null);
        metadata.put("organization", organization);
        metadata.put("repository", repository);

        // HIGH_CHURN specific fields
        metadata.put("linesAdded", metrics.linesAdded());
        metadata.put("linesDeleted", metrics.linesDeleted());
        metadata.put("churnRate", Math.round(churnRate * 10) / 10.0); // Round to 1 decimal

        String displayName = commit.getMessage() != null
                ? (commit.getMessage().length() > 80
                ? commit.getMessage().substring(0, 77) + "..."
                : commit.getMessage())
                : (shortSha != null ? shortSha : "unknown");

        return AffectedItemDto.builder()
                .id(sha)
                .displayName(displayName)
                .url(commit.getWebUrl())
                .subjectType("COMMIT")
                .metadata(metadata)
                .build();
    }

    private Double getThreshold(UUID analysisId) {
        return ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> RULE_CODE.equals(r.getRule().getCode()))
                .findFirst()
                .map(RuleEvaluationService.AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(null);
    }

    private List<Commit> getCommitsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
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
}
