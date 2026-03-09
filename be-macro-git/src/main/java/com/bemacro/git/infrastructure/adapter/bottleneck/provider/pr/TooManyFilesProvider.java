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
 * Provider for TOO_MANY_FILES bottleneck affected items.
 * Shows PRs with too many file changes.
 */
@Component
public class TooManyFilesProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "TOO_MANY_FILES";
    private static final double DEFAULT_WARNING_THRESHOLD = 10.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 20.0;

    public TooManyFilesProvider(DevelopmentAnalysisRepository analysisRepository,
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
                    return metrics.filesChanged() >= thresholds.warning();
                })
                .sorted((a, b) -> {
                    var metricsA = a.getComputedMetrics();
                    var metricsB = b.getComputedMetrics();
                    int filesA = metricsA != null ? metricsA.filesChanged() : 0;
                    int filesB = metricsB != null ? metricsB.filesChanged() : 0;
                    return Integer.compare(filesB, filesA);
                })
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("filesChanged", "Files Changed")
        );
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        var metrics = pr.getComputedMetrics();
        int filesChanged = metrics != null ? metrics.filesChanged() : 0;
        String severity = filesChanged >= thresholds.critical() ? "CRITICAL" : "WARNING";

        return buildPrAffectedItem(pr, severity, Map.of(
                "filesChanged", filesChanged
        ));
    }
}
