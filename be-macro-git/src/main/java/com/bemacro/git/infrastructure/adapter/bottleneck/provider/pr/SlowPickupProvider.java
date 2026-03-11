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
 * Provider for SLOW_PICKUP bottleneck affected items.
 * Shows PRs that waited too long before first review.
 */
@Component
public class SlowPickupProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "SLOW_PICKUP";
    private static final double DEFAULT_WARNING_THRESHOLD = 24.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 48.0;

    public SlowPickupProvider(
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
                    Long waitHours = pr.timeToFirstReviewHours();
                    return waitHours != null && waitHours >= thresholds.warning();
                })
                .sorted((a, b) -> {
                    Long waitA = a.timeToFirstReviewHours();
                    Long waitB = b.timeToFirstReviewHours();
                    if (waitA == null) return 1;
                    if (waitB == null) return -1;
                    return Long.compare(waitB, waitA);
                })
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("firstReviewDate", "First Review"),
                buildColumnDef("waitTimeHours", "Wait Time (h)")
        );
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        Long waitHours = pr.timeToFirstReviewHours();
        String severity = (waitHours != null && waitHours >= thresholds.critical()) ? "CRITICAL" : "WARNING";

        Instant firstReviewDate = pr.getReviews().stream()
                .map(r -> r.getSubmittedAt())
                .filter(Objects::nonNull)
                .min(Instant::compareTo)
                .orElse(null);

        Map<String, Object> ruleMetadata = new HashMap<>();
        ruleMetadata.put("firstReviewDate", firstReviewDate != null ? firstReviewDate.toString() : null);
        ruleMetadata.put("waitTimeHours", waitHours);

        return buildPrAffectedItem(pr, severity, ruleMetadata);
    }
}
