package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Provider for OVERSIZED_PR bottleneck affected items.
 * Shows PRs with too many line changes.
 */
@Component
public class OversizedPrProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "OVERSIZED_PR";
    private static final double DEFAULT_WARNING_THRESHOLD = 500.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 1000.0;

    public OversizedPrProvider(DevelopmentAnalysisRepository analysisRepository,
                               PullRequestRepository pullRequestRepository,
                               RuleEvaluationService ruleEvaluationService) {
        super(analysisRepository, pullRequestRepository, ruleEvaluationService);
    }

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    protected double getDefaultWarningThreshold() {
        return DEFAULT_WARNING_THRESHOLD;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return DEFAULT_CRITICAL_THRESHOLD;
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(List<PullRequest> prs, Thresholds thresholds) {
        return prs.stream()
                .filter(pr -> {
                    var metrics = pr.getComputedMetrics();
                    if (metrics == null) return false;
                    int totalChanges = metrics.totalLinesChanged();
                    return totalChanges >= thresholds.warning();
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
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("linesAdded", "Added"),
                buildColumnDef("linesDeleted", "Deleted"),
                buildColumnDef("netLines", "Net"),
                buildColumnDef("filesChanged", "Files"),
                buildColumnDef("totalChanges", "Total")
        );
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        var metrics = pr.getComputedMetrics();
        int additions = metrics != null ? metrics.totalAdditions() : 0;
        int deletions = metrics != null ? metrics.totalDeletions() : 0;
        int filesChanged = metrics != null ? metrics.filesChanged() : 0;
        int totalChanges = additions + deletions;
        int netLines = additions - deletions;

        String severity = totalChanges >= thresholds.critical() ? "CRITICAL" : "WARNING";

        return buildPrAffectedItem(pr, severity, Map.of(
                "linesAdded", additions,
                "linesDeleted", deletions,
                "netLines", netLines,
                "filesChanged", filesChanged,
                "totalChanges", totalChanges
        ));
    }
}
