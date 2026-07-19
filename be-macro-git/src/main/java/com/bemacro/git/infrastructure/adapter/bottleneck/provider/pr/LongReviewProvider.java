package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider for LONG_REVIEW bottleneck affected items.
 * Shows PRs that took too long from creation to merge/close.
 */
@Component
public class LongReviewProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "LONG_REVIEW";
    private static final double DEFAULT_WARNING_THRESHOLD = 72.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 168.0;

    public LongReviewProvider(DevelopmentAnalysisRepository analysisRepository,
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
                    Long durationHours = pr.timeToMergeHours();
                    return Objects.nonNull(durationHours) && durationHours >= thresholds.warning();
                })
                .sorted((a, b) -> {
                    Long durationA = a.timeToMergeHours();
                    Long durationB = b.timeToMergeHours();
                    if (Objects.isNull(durationA)) return 1;
                    if (Objects.isNull(durationB)) return -1;
                    return Long.compare(durationB, durationA);
                })
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("closedDate", "Merged/Closed"),
                buildColumnDef("reviewDurationHours", "Duration (h)")
        );
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        Long durationHours = pr.timeToMergeHours();
        String severity = (Objects.nonNull(durationHours) && durationHours >= thresholds.critical()) ? "CRITICAL" : "WARNING";

        Instant closedDate = Objects.nonNull(pr.getMergedAt()) ? pr.getMergedAt() : pr.getClosedAt();

        Map<String, Object> ruleMetadata = new HashMap<>();
        ruleMetadata.put("closedDate", Objects.nonNull(closedDate) ? closedDate.toString() : null);
        ruleMetadata.put("reviewDurationHours", durationHours);

        return buildPrAffectedItem(pr, severity, ruleMetadata);
    }
}
