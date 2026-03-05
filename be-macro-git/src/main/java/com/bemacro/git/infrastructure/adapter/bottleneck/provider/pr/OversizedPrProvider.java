package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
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
 * Provider for OVERSIZED_PR bottleneck affected items.
 * Shows PRs with too many line changes.
 */
@Component
@RequiredArgsConstructor
public class OversizedPrProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "OVERSIZED_PR";
    private static final double DEFAULT_WARNING_THRESHOLD = 500.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 1000.0;

    private final DevelopmentAnalysisRepository analysisRepository;
    private final PullRequestRepository pullRequestRepository;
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

        Thresholds thresholds = getThresholds(analysisId);
        List<PullRequest> prs = getPullRequestsForAnalysis(analysis, rangeStart, rangeEnd);

        return prs.stream()
                .filter(pr -> {
                    var metrics = pr.getComputedMetrics();
                    if (metrics == null) return false;
                    int totalChanges = metrics.totalLinesChanged();
                    return totalChanges >= thresholds.warning;
                })
                .sorted((a, b) -> {
                    var metricsA = a.getComputedMetrics();
                    var metricsB = b.getComputedMetrics();
                    int totalA = metricsA != null ? metricsA.totalLinesChanged() : 0;
                    int totalB = metricsB != null ? metricsB.totalLinesChanged() : 0;
                    return Integer.compare(totalB, totalA);
                })
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds))
                .toList();
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                TableWidgetData.ColumnDef.builder()
                        .title("Created")
                        .dataIndex("createdAt")
                        .key("createdAt")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("PR")
                        .dataIndex("number")
                        .key("number")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Title")
                        .dataIndex("title")
                        .key("title")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Author")
                        .dataIndex("author")
                        .key("author")
                        .sorter(true)
                        .build(),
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
                        .title("Net")
                        .dataIndex("netLines")
                        .key("netLines")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Files")
                        .dataIndex("filesChanged")
                        .key("filesChanged")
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

    private record Thresholds(double warning, double critical) {}

    private Thresholds getThresholds(UUID analysisId) {
        var ruleOpt = ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> RULE_CODE.equals(r.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(DEFAULT_WARNING_THRESHOLD);
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(DEFAULT_CRITICAL_THRESHOLD);

        return new Thresholds(warning, critical);
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        var metrics = pr.getComputedMetrics();
        int additions = metrics != null ? metrics.totalAdditions() : 0;
        int deletions = metrics != null ? metrics.totalDeletions() : 0;
        int filesChanged = metrics != null ? metrics.filesChanged() : 0;
        int totalChanges = additions + deletions;
        int netLines = additions - deletions;

        String severity = totalChanges >= thresholds.critical ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle());
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        metadata.put("linesAdded", additions);
        metadata.put("linesDeleted", deletions);
        metadata.put("netLines", netLines);
        metadata.put("filesChanged", filesChanged);
        metadata.put("totalChanges", totalChanges);

        String displayName = pr.getTitle() != null
                ? (pr.getTitle().length() > 80 ? pr.getTitle().substring(0, 77) + "..." : pr.getTitle())
                : "#" + pr.getNumber();

        return AffectedItemDto.builder()
                .id(pr.getId() != null ? pr.getId().toString() : null)
                .displayName(displayName)
                .url(pr.getWebUrl())
                .subjectType("PR")
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    private List<PullRequest> getPullRequestsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(rangeStart)
                .createdAtTo(rangeEnd)
                .build();

        return pullRequestRepository.find(criteria, Pageable.unpaged()).getContent();
    }
}
