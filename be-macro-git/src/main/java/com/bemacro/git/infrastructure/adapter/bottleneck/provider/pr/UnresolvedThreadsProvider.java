package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.valueobject.constants.ReviewState;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider for UNRESOLVED_THREADS bottleneck affected items.
 * Shows PRs with unresolved comment threads.
 */
@Component
public class UnresolvedThreadsProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "UNRESOLVED_THREADS";
    private static final double DEFAULT_WARNING_THRESHOLD = 1.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 3.0;

    public UnresolvedThreadsProvider(
            DevelopmentAnalysisRepository analysisRepository,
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
                    int unresolvedCount = getUnresolvedThreadCount(pr);
                    return unresolvedCount >= thresholds.warning();
                })
                .sorted((a, b) -> Integer.compare(getUnresolvedThreadCount(b), getUnresolvedThreadCount(a)))
                .limit(50)
                .map(pr -> {
                    int unresolvedCount = getUnresolvedThreadCount(pr);
                    String severity = unresolvedCount >= thresholds.critical() ? "CRITICAL" : "WARNING";

                    return buildPrAffectedItem(pr, severity, Map.of(
                            "totalThreads", getTotalThreadCount(pr),
                            "unresolvedThreads", unresolvedCount
                    ));
                })
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("totalThreads", "Total Threads"),
                buildColumnDef("unresolvedThreads", "Unresolved")
        );
    }

    private int getTotalThreadCount(PullRequest pr) {
        return pr.totalComments();
    }

    private int getUnresolvedThreadCount(PullRequest pr) {
        // Reviews with CHANGES_REQUESTED indicate unresolved issues
        return (int) pr.getReviews().stream()
                .filter(r -> StringUtils.isNotBlank(r.getBody()))
                .filter(r -> r.getState() == ReviewState.CHANGES_REQUESTED)
                .count();
    }
}
