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
import java.util.Objects;

/**
 * Provider for QUICK_MERGE bottleneck affected items.
 * Shows PRs that were merged very quickly after creation.
 * Uses inverted logic: filters PRs where time-to-merge <= warning threshold.
 */
@Component
public class QuickMergeProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "QUICK_MERGE";
    private static final double DEFAULT_WARNING_THRESHOLD = 1.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 0.5;

    public QuickMergeProvider(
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
                .filter(pr -> Objects.nonNull(pr.getMergedAt()))
                .filter(pr -> {
                    Long hours = pr.timeToMergeHours();
                    return Objects.nonNull(hours) && hours <= thresholds.warning();
                })
                .sorted((a, b) -> {
                    Long hoursA = a.timeToMergeHours();
                    Long hoursB = b.timeToMergeHours();
                    if (Objects.isNull(hoursA)) return 1;
                    if (Objects.isNull(hoursB)) return -1;
                    return Long.compare(hoursA, hoursB);
                })
                .limit(50)
                .map(pr -> {
                    Long timeToMerge = pr.timeToMergeHours();
                    String severity = Objects.nonNull(timeToMerge) && timeToMerge <= thresholds.critical() ? "CRITICAL" : "WARNING";

                    return buildPrAffectedItem(pr, severity, Map.of(
                            "mergedDate", Objects.nonNull(pr.getMergedAt()) ? pr.getMergedAt().toString() : "",
                            "timeToMerge", Objects.nonNull(timeToMerge) ? timeToMerge : 0
                    ));
                })
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("mergedDate", "Merged Date"),
                buildColumnDef("timeToMerge", "Time to Merge (hours)")
        );
    }
}
