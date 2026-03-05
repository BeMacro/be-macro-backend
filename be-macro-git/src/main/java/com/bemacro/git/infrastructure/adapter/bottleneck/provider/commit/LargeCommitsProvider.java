package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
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
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for LARGE_COMMITS bottleneck affected items.
 * Shows commits that exceed the configured line threshold.
 */
@Component
@RequiredArgsConstructor
public class LargeCommitsProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "LARGE_COMMITS";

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
        Thresholds thresholds = getThresholds(analysisId);

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        return commits.stream()
                .filter(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    return totalLines >= thresholds.warning;
                })
                .sorted((a, b) -> {
                    var metricsA = commitMetricsCalculator.calculate(a, settings);
                    var metricsB = commitMetricsCalculator.calculate(b, settings);
                    int totalA = metricsA.linesAdded() + metricsA.linesDeleted();
                    int totalB = metricsB.linesAdded() + metricsB.linesDeleted();
                    return Integer.compare(totalB, totalA); // Descending
                })
                .limit(50)
                .map(c -> toAffectedItem(c, settings, thresholds))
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
                // LARGE_COMMITS specific columns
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
                        .title("Edited")
                        .dataIndex("linesEdited")
                        .key("linesEdited")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Net")
                        .dataIndex("netLines")
                        .key("netLines")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Total")
                        .dataIndex("totalChanges")
                        .key("totalChanges")
                        .sorter(true)
                        .build()
        );
    }

    private AffectedItemDto toAffectedItem(Commit commit, DevelopmentAnalysisSettingsSnapshot settings, Thresholds thresholds) {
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

        // Calculate total lines and determine severity
        int totalLines = metrics.linesAdded() + metrics.linesDeleted();
        String severity = totalLines >= thresholds.critical ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        // Commit template fields
        metadata.put("sha", sha);
        metadata.put("shortSha", shortSha);
        metadata.put("message", commit.getMessage());
        metadata.put("author", commit.getAuthor() != null ? commit.getAuthor().name() : null);
        metadata.put("date", commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : null);
        metadata.put("organization", organization);
        metadata.put("repository", repository);

        // LARGE_COMMITS specific fields
        metadata.put("linesAdded", metrics.linesAdded());
        metadata.put("linesDeleted", metrics.linesDeleted());
        metadata.put("linesEdited", metrics.linesEdited());
        metadata.put("netLines", metrics.linesAdded() - metrics.linesDeleted());
        metadata.put("totalChanges", metrics.linesAdded() + metrics.linesDeleted() + metrics.linesEdited());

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
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    private record Thresholds(double warning, double critical) {}

    private Thresholds getThresholds(UUID analysisId) {
        var ruleOpt = ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> RULE_CODE.equals(r.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(300.0); // default warning threshold
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(500.0); // default critical threshold

        return new Thresholds(warning, critical);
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
